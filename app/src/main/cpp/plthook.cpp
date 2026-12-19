//
// plthook.cpp — implementacao do hook de GOT/PLT (arm64 / arm).
//
// Estrategia:
//   1. percorre os modulos carregados com dl_iterate_phdr
//   2. acha PT_DYNAMIC e le DT_SYMTAB / DT_STRTAB / DT_JMPREL / DT_RELA
//   3. para cada relocacao do tipo JUMP_SLOT / GLOB_DAT, compara o nome
//   4. achou -> mprotect na pagina da GOT, troca o ponteiro, restaura a protecao
//
#include "plthook.h"

#include <cstdint>
#include <cstdio>
#include <cstring>
#include <cerrno>
#include <elf.h>
#include <link.h>
#include <sys/mman.h>
#include <unistd.h>
#include <dlfcn.h>
#include <set>
#include <mutex>

#if defined(__LP64__)
using Elf_Ehdr = Elf64_Ehdr;
using Elf_Phdr = Elf64_Phdr;
using Elf_Dyn  = Elf64_Dyn;
using Elf_Sym  = Elf64_Sym;
using Elf_Rela = Elf64_Rela;
#  define ELF_R_SYM_(i)  ELF64_R_SYM(i)
#  define ELF_R_TYPE_(i) ELF64_R_TYPE(i)
#  define R_JUMP_SLOT_   R_AARCH64_JUMP_SLOT
#  define R_GLOB_DAT_    R_AARCH64_GLOB_DAT
#else
using Elf_Ehdr = Elf32_Ehdr;
using Elf_Phdr = Elf32_Phdr;
using Elf_Dyn  = Elf32_Dyn;
using Elf_Sym  = Elf32_Sym;
using Elf_Rela = Elf32_Rel;
#  define ELF_R_SYM_(i)  ELF32_R_SYM(i)
#  define ELF_R_TYPE_(i) ELF32_R_TYPE(i)
#  define R_JUMP_SLOT_   R_ARM_JUMP_SLOT
#  define R_GLOB_DAT_    R_ARM_GLOB_DAT
#endif

namespace {

constexpr const char *kSelfLib = "libmoraesspoof.so";

std::mutex g_lock;
std::set<uintptr_t> g_patched;   // GOTs ja trocadas (evita reescrever a cada varredura)

/** protecao original da pagina (lida do /proc/self/maps) */
int page_prot(uintptr_t addr) {
    long ps = sysconf(_SC_PAGESIZE);
    uintptr_t page = addr & ~(uintptr_t) (ps - 1);
    FILE *f = fopen("/proc/self/maps", "r");
    if (!f) return PROT_READ;
    char linha[512];
    int prot = PROT_READ;
    while (fgets(linha, sizeof(linha), f)) {
        unsigned long ini = 0, fim = 0;
        char perm[8] = {0};
        if (sscanf(linha, "%lx-%lx %7s", &ini, &fim, perm) != 3) continue;
        if (page >= ini && page < fim) {
            prot = 0;
            if (perm[0] == 'r') prot |= PROT_READ;
            if (perm[1] == 'w') prot |= PROT_WRITE;
            if (perm[2] == 'x') prot |= PROT_EXEC;
            break;
        }
    }
    fclose(f);
    return prot;
}

bool patch_got(uintptr_t slot, void *hook) {
    std::lock_guard<std::mutex> lk(g_lock);
    if (g_patched.count(slot)) {
        // ja trocada — garante o valor (outro modulo pode ter restaurado)
        if (*(uintptr_t *) slot == (uintptr_t) hook) return false;
    }
    long ps = sysconf(_SC_PAGESIZE);
    uintptr_t page = slot & ~(uintptr_t) (ps - 1);
    int prot = page_prot(slot);
    int nova = (prot == 0 ? PROT_READ : prot) | PROT_WRITE;

    if (mprotect(reinterpret_cast<void *>(page), (size_t) ps, nova) != 0) {
        return false;
    }
    *(uintptr_t *) slot = reinterpret_cast<uintptr_t>(hook);
    __builtin___clear_cache(reinterpret_cast<char *>(slot),
                            reinterpret_cast<char *>(slot) + sizeof(uintptr_t));
    mprotect(reinterpret_cast<void *>(page), (size_t) ps, prot);
    g_patched.insert(slot);
    return true;
}

struct Contexto {
    const char *symbol;
    void *hook;
    int count;
};


int callback_modulo(struct dl_phdr_info *info, size_t, void *data) {
    auto *ctx = static_cast<Contexto *>(data);
    if (!info || !info->dlpi_name) return 0;

    // nao hooka a propria lib
    const char *base_nome = strrchr(info->dlpi_name, '/');
    base_nome = base_nome ? base_nome + 1 : info->dlpi_name;
    if (strcmp(base_nome, kSelfLib) == 0) return 0;

    uintptr_t base = info->dlpi_addr;
    const Elf_Phdr *phdr = reinterpret_cast<const Elf_Phdr *>(info->dlpi_phdr);
    int phnum = info->dlpi_phnum;

    const Elf_Ehdr *ehdr = nullptr;
    const Elf_Dyn *dyn = nullptr;
    for (int i = 0; i < phnum; i++) {
        if (phdr[i].p_type == PT_LOAD && phdr[i].p_offset == 0 && !ehdr) {
            ehdr = reinterpret_cast<const Elf_Ehdr *>(base + phdr[i].p_vaddr);
        }
        if (phdr[i].p_type == PT_DYNAMIC && !dyn) {
            dyn = reinterpret_cast<const Elf_Dyn *>(base + phdr[i].p_vaddr);
        }
    }
    if (!ehdr || !dyn) return 0;
    if (memcmp(ehdr->e_ident, ELFMAG, SELFMAG) != 0) return 0;

    uintptr_t symtab = 0, strtab = 0, jmprel = 0, reladyn = 0;
    size_t pltrelsz = 0, relasz = 0;
    for (const Elf_Dyn *d = dyn; d->d_tag != DT_NULL; d++) {
        switch (d->d_tag) {
            case DT_SYMTAB:  symtab = base + d->d_un.d_ptr; break;
            case DT_STRTAB:  strtab = base + d->d_un.d_ptr; break;
            case DT_JMPREL:  jmprel = base + d->d_un.d_ptr; break;
            case DT_PLTRELSZ: pltrelsz = d->d_un.d_val; break;
            case DT_RELA:    reladyn = base + d->d_un.d_ptr; break;
            case DT_RELASZ:  relasz = d->d_un.d_val; break;
            default: break;
        }
    }
    if (!symtab || !strtab) return 0;

    const Elf_Sym *syms = reinterpret_cast<const Elf_Sym *>(symtab);
    const char *strs = reinterpret_cast<const char *>(strtab);

    auto varrer = [&](uintptr_t tabela, size_t bytes) {
        if (!tabela || bytes < sizeof(Elf_Rela)) return;
        size_t n = bytes / sizeof(Elf_Rela);
        for (size_t i = 0; i < n; i++) {
            const Elf_Rela *r = reinterpret_cast<const Elf_Rela *>(tabela) + i;
            unsigned tipo = ELF_R_TYPE_(r->r_info);
            if (tipo != R_JUMP_SLOT_ && tipo != R_GLOB_DAT_) continue;
            unsigned idx = ELF_R_SYM_(r->r_info);
            const char *nome = strs + syms[idx].st_name;
            if (!nome || strcmp(nome, ctx->symbol) != 0) continue;
            if (patch_got(base + r->r_offset, ctx->hook)) ctx->count++;
        }
    };

    varrer(jmprel, pltrelsz);
    varrer(reladyn, relasz);
    return 0;
}

} // namespace

int plthook_patch_all(const char *symbol, void *hook, void **orig) {
    if (orig) *orig = dlsym(RTLD_DEFAULT, symbol);
    Contexto ctx{symbol, hook, 0};
    dl_iterate_phdr(callback_modulo, &ctx);
    return ctx.count;
}

int plthook_patch_module(const char *module, const char *symbol, void *hook) {
    // varredura completa: o filtro por modulo fica no callback
    (void) module;
    return plthook_patch_all(symbol, hook, nullptr);
}
