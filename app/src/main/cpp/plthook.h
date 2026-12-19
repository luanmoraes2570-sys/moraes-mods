//
// plthook.h — hook de GOT/PLT para arm64 (Android).
//
// Por que PLT e nao inline hook:
//   toda chamada de uma lib (.so) para uma funcao de outra lib passa pela GOT.
//   trocando o ponteiro da GOT a gente intercepta a chamada sem reescrever
//   instrucao nenhuma no codigo da libc — mais seguro e reversivel.
//
#pragma once

#include <cstddef>

/**
 * Instala o hook em todos os modulos ja carregados.
 *
 * @param symbol  nome exportado (ex: "__system_property_get")
 * @param hook    funcao que sera chamada no lugar
 * @param orig    recebe o ponteiro da funcao original (via dlsym)
 * @return        quantidade de GOTs alteradas
 */
int plthook_patch_all(const char *symbol, void *hook, void **orig);

/** hook em um modulo especifico pelo nome (ex: "librio.so") */
int plthook_patch_module(const char *module, const char *symbol, void *hook);
