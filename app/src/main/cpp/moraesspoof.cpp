//
// moraesspoof.cpp — nucleo nativo do Multi-Profile Spoofer.
//
// O que ele faz, no processo do jogo:
//   * intercepta __system_property_get
//   * intercepta __system_property_read_callback
//   * responde com os valores do perfil falso, sem tocar no sistema
//
// Isso pega QUALQUER leitura de propriedade feita em C++ — inclusive as que
// nao passam pelo Java: engine do jogo (librio.so), Flutter/Dart (libapp.so),
// anti-root e anti-VM. E o que o Java nao alcanca.
//
// O perfil vem do Java (SpAwn) via nativeSetProfile, no formato
//   chave=valor\nchave=valor\n...
// com as linhas "#gaid=..." como metadados.
//
#include <jni.h>
#include <android/log.h>

#include <cstring>
#include <cstdlib>
#include <cstdio>
#include <string>
#include <unordered_map>
#include <mutex>
#include <thread>
#include <chrono>
#include <atomic>
#include <dlfcn.h>

#include "plthook.h"

#define TAG "MoraesSpoof"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#define PROP_VALUE_MAX_ 92
#define PROP_NAME_MAX_  32

// ---------------------------------------------------------------- tipos

typedef int  (*prop_get_t)(const char *name, char *value);
typedef void (*prop_cb_t)(void *cookie, const char *name, const char *value, uint32_t serial);
typedef void (*prop_read_cb_t)(const void *pi, prop_cb_t cb, void *cookie);

// ---------------------------------------------------------------- estado

static prop_get_t     g_orig_get     = nullptr;
static prop_read_cb_t g_orig_read_cb = nullptr;

static std::unordered_map<std::string, std::string> g_props;
static std::mutex g_mutex;

static std::atomic<bool> g_ativo{false};
static std::atomic<int>  g_interceptados{0};
static std::atomic<int>  g_gots{0};
static std::thread       g_vigia;

// ---------------------------------------------------------------- hooks

static int hooked_get(const char *name, char *value) {
    if (name && value && g_ativo.load()) {
        std::lock_guard<std::mutex> lk(g_mutex);
        auto it = g_props.find(name);
        if (it != g_props.end()) {
            size_t n = it->second.size();
            if (n > PROP_VALUE_MAX_ - 1) n = PROP_VALUE_MAX_ - 1;
            memcpy(value, it->second.data(), n);
            value[n] = '\0';
            g_interceptados.fetch_add(1);
            return (int) n;
        }
    }
    return g_orig_get ? g_orig_get(name, value) : 0;
}

struct Captura {
    char name[PROP_NAME_MAX_];
    char value[PROP_VALUE_MAX_];
    uint32_t serial;
    bool ok;
};

static void captura_cb(void *cookie, const char *name, const char *value, uint32_t serial) {
    auto *c = static_cast<Captura *>(cookie);
    if (!c) return;
    if (name) {
        strncpy(c->name, name, PROP_NAME_MAX_ - 1);
        c->name[PROP_NAME_MAX_ - 1] = '\0';
    } else {
        c->name[0] = '\0';
    }
    if (value) {
        strncpy(c->value, value, PROP_VALUE_MAX_ - 1);
        c->value[PROP_VALUE_MAX_ - 1] = '\0';
    } else {
        c->value[0] = '\0';
    }
    c->serial = serial;
    c->ok = true;
}

static void hooked_read_cb(const void *pi, prop_cb_t cb, void *cookie) {
    if (!g_orig_read_cb || !cb) return;
    if (!g_ativo.load()) {
        g_orig_read_cb(pi, cb, cookie);
        return;
    }

    Captura cap{};
    cap.ok = false;
    g_orig_read_cb(pi, captura_cb, &cap);

    if (!cap.ok) {
        g_orig_read_cb(pi, cb, cookie);
        return;
    }

    std::string valor;
    bool achou = false;
    {
        std::lock_guard<std::mutex> lk(g_mutex);
        auto it = g_props.find(cap.name);
        if (it != g_props.end()) {
            valor = it->second;
            achou = true;
        }
    }
    if (achou) {
        g_interceptados.fetch_add(1);
        cb(cookie, cap.name, valor.c_str(), cap.serial);
    } else {
        cb(cookie, cap.name, cap.value, cap.serial);
    }
}

// ---------------------------------------------------------------- instalacao

static void instalar() {
    if (!g_orig_get) {
        g_orig_get = reinterpret_cast<prop_get_t>(
                dlsym(RTLD_DEFAULT, "__system_property_get"));
    }
    if (!g_orig_read_cb) {
        g_orig_read_cb = reinterpret_cast<prop_read_cb_t>(
                dlsym(RTLD_DEFAULT, "__system_property_read_callback"));
    }

    int a = 0, b = 0;
    if (g_orig_get) {
        a = plthook_patch_all("__system_property_get",
                              reinterpret_cast<void *>(hooked_get), nullptr);
    }
    if (g_orig_read_cb) {
        b = plthook_patch_all("__system_property_read_callback",
                              reinterpret_cast<void *>(hooked_read_cb), nullptr);
    }
    g_gots.store(a + b);
}

static void vigia() {
    // as libs do jogo (librio.so, libapp.so, libflutter.so) carregam depois
    // do nosso init — varre de novo por 2 minutos
    for (int i = 0; i < 240; i++) {
        std::this_thread::sleep_for(std::chrono::milliseconds(500));
        if (!g_orig_get && !g_orig_read_cb) {
            g_orig_get = reinterpret_cast<prop_get_t>(
                    dlsym(RTLD_DEFAULT, "__system_property_get"));
            g_orig_read_cb = reinterpret_cast<prop_read_cb_t>(
                    dlsym(RTLD_DEFAULT, "__system_property_read_callback"));
        }
        instalar();
    }
}

// ---------------------------------------------------------------- JNI

extern "C" JNIEXPORT void JNICALL
Java_com_moraes_mods_Nativo_nativoInit(JNIEnv *, jclass) {
    static bool feito = false;
    if (feito) return;
    feito = true;
    instalar();
    g_vigia = std::thread(vigia);
    g_vigia.detach();
    LOGI("init: %d GOTs, get=%p read_cb=%p", g_gots.load(),
         (void *) g_orig_get, (void *) g_orig_read_cb);
}

extern "C" JNIEXPORT void JNICALL
Java_com_moraes_mods_Nativo_nativoSetProfile(JNIEnv *env, jclass, jstring perfil) {
    if (!perfil) return;
    const char *utf = env->GetStringUTFChars(perfil, nullptr);
    if (!utf) return;

    std::unordered_map<std::string, std::string> novo;
    std::string texto(utf);
    env->ReleaseStringUTFChars(perfil, utf);

    size_t pos = 0;
    while (pos < texto.size()) {
        size_t fim = texto.find('\n', pos);
        if (fim == std::string::npos) fim = texto.size();
        std::string linha = texto.substr(pos, fim - pos);
        pos = fim + 1;
        if (linha.empty() || linha[0] == '#') continue;
        size_t eq = linha.find('=');
        if (eq == std::string::npos || eq == 0) continue;
        novo[linha.substr(0, eq)] = linha.substr(eq + 1);
    }

    {
        std::lock_guard<std::mutex> lk(g_mutex);
        g_props.swap(novo);
    }
    g_ativo.store(!g_props.empty());
    LOGI("perfil carregado: %zu chaves", g_props.size());
}

extern "C" JNIEXPORT void JNICALL
Java_com_moraes_mods_Nativo_nativoAtivar(JNIEnv *, jclass, jboolean ativo) {
    g_ativo.store(ativo);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moraes_mods_Nativo_nativoStatus(JNIEnv *env, jclass) {
    char buf[256];
    snprintf(buf, sizeof(buf),
             "ativo=%s  chaves=%zu  gots=%d  interceptados=%d",
             g_ativo.load() ? "sim" : "nao",
             g_props.size(), g_gots.load(), g_interceptados.load());
    return env->NewStringUTF(buf);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_moraes_mods_Nativo_nativoInterceptados(JNIEnv *, jclass) {
    return g_interceptados.load();
}
