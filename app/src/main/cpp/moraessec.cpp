#include <jni.h>
#include <unistd.h>
#include <pthread.h>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <cstdint>
#include <cctype>

namespace {

constexpr uint8_t KEY_SHA = 0x5A;
constexpr uint8_t EXPECTED_SHA_ENC[32] = {
    0x21, 0xFA, 0xE3, 0xC0, 0x08, 0x56, 0xF8, 0xB7,
    0x39, 0xD0, 0xDF, 0x3B, 0x3F, 0xC6, 0x08, 0x00,
    0xDE, 0x5E, 0x5A, 0xB3, 0x13, 0xB7, 0x32, 0x1C,
    0x8C, 0xA2, 0xD3, 0xAD, 0x09, 0x47, 0x39, 0x60
};

constexpr uint8_t KEY_URL = 0x37;
constexpr uint8_t API_URL_ENC[46] = {
    0x5F, 0x43, 0x43, 0x47, 0x44, 0x0D, 0x18, 0x18,
    0x5A, 0x58, 0x45, 0x56, 0x52, 0x44, 0x1A, 0x5C,
    0x52, 0x4E, 0x44, 0x19, 0x5B, 0x42, 0x56, 0x59,
    0x5A, 0x58, 0x45, 0x56, 0x52, 0x44, 0x05, 0x02,
    0x00, 0x07, 0x19, 0x40, 0x58, 0x45, 0x5C, 0x52,
    0x45, 0x44, 0x19, 0x53, 0x52, 0x41
};

bool watchdogStarted = false;

bool containsIgnoreCase(const char* hay, const char* needle) {
    if (!hay || !needle || !*needle) return false;
    for (const char* p = hay; *p; ++p) {
        const char* h = p;
        const char* n = needle;
        while (*h && *n && std::tolower(static_cast<unsigned char>(*h)) ==
                             std::tolower(static_cast<unsigned char>(*n))) {
            ++h;
            ++n;
        }
        if (!*n) return true;
    }
    return false;
}

bool checkTracerPid() {
    FILE* f = std::fopen("/proc/self/status", "r");
    if (!f) return false;
    char line[256];
    bool traced = false;
    while (std::fgets(line, sizeof(line), f)) {
        if (std::strncmp(line, "TracerPid:", 10) == 0) {
            if (std::atoi(line + 10) > 0) traced = true;
            break;
        }
    }
    std::fclose(f);
    return traced;
}

bool checkSuspiciousMaps() {
    FILE* f = std::fopen("/proc/self/maps", "r");
    if (!f) return false;
    char line[512];
    bool suspicious = false;
    while (std::fgets(line, sizeof(line), f)) {
        if (containsIgnoreCase(line, "frida") ||
            containsIgnoreCase(line, "gum-js") ||
            containsIgnoreCase(line, "libgadget") ||
            containsIgnoreCase(line, "sigkill") ||
            containsIgnoreCase(line, "bin.mt.plus")) {
            suspicious = true;
            break;
        }
    }
    std::fclose(f);
    return suspicious;
}

bool clearExc(JNIEnv* env) {
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        return true;
    }
    return false;
}

// Detecta quando um Signature Killer substitui o PackageManager por um Proxy Java
bool isJavaProxy(JNIEnv* env, jobject obj) {
    if (!obj) return false;
    jclass proxyCls = env->FindClass("java/lang/reflect/Proxy");
    if (!proxyCls || clearExc(env)) return false;
    jmethodID isProxyClass = env->GetStaticMethodID(proxyCls, "isProxyClass", "(Ljava/lang/Class;)Z");
    if (!isProxyClass || clearExc(env)) return false;
    jclass objCls = env->GetObjectClass(obj);
    jboolean res = env->CallStaticBooleanMethod(proxyCls, isProxyClass, objCls);
    if (clearExc(env)) return false;
    return res == JNI_TRUE;
}

bool checkApkSignature(JNIEnv* env, jobject context) {
    if (!context) return false;

    jclass ctxCls = env->GetObjectClass(context);
    jmethodID getPm = env->GetMethodID(ctxCls, "getPackageManager", "()Landroid/content/pm/PackageManager;");
    jmethodID getPkg = env->GetMethodID(ctxCls, "getPackageName", "()Ljava/lang/String;");
    if (!getPm || !getPkg) return false;

    jobject pm = env->CallObjectMethod(context, getPm);
    if (clearExc(env) || !pm) return false;

    // Bloqueia PackageManager substituído por Proxy dinâmico (Signature Killer)
    if (isJavaProxy(env, pm)) return false;

    auto pkgName = static_cast<jstring>(env->CallObjectMethod(context, getPkg));
    if (clearExc(env) || !pkgName) return false;

    jclass pmCls = env->GetObjectClass(pm);
    jmethodID getPkgInfo = env->GetMethodID(pmCls, "getPackageInfo", "(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;");
    if (!getPkgInfo) return false;

    jobject pkgInfo = env->CallObjectMethod(pm, getPkgInfo, pkgName, 0x08000000);
    if (clearExc(env) || !pkgInfo) return false;

    jclass pkgInfoCls = env->GetObjectClass(pkgInfo);
    jfieldID signingInfoFld = env->GetFieldID(pkgInfoCls, "signingInfo", "Landroid/content/pm/SigningInfo;");
    if (!signingInfoFld) return false;

    jobject signingInfo = env->GetObjectField(pkgInfo, signingInfoFld);
    if (!signingInfo) return false;

    jclass signingInfoCls = env->GetObjectClass(signingInfo);
    jmethodID getSigners = env->GetMethodID(signingInfoCls, "getApkContentsSigners", "()[Landroid/content/pm/Signature;");
    if (!getSigners) return false;

    auto sigArr = static_cast<jobjectArray>(env->CallObjectMethod(signingInfo, getSigners));
    if (clearExc(env) || !sigArr || env->GetArrayLength(sigArr) <= 0) return false;

    jobject sig0 = env->GetObjectArrayElement(sigArr, 0);
    if (!sig0) return false;

    jclass sigCls = env->GetObjectClass(sig0);
    jmethodID toByteArray = env->GetMethodID(sigCls, "toByteArray", "()[B");
    if (!toByteArray) return false;

    auto certBytes = static_cast<jbyteArray>(env->CallObjectMethod(sig0, toByteArray));
    if (clearExc(env) || !certBytes) return false;

    jclass mdCls = env->FindClass("java/security/MessageDigest");
    if (!mdCls) return false;
    jmethodID getInst = env->GetStaticMethodID(mdCls, "getInstance", "(Ljava/lang/String;)Ljava/security/MessageDigest;");
    jmethodID digestMd = env->GetMethodID(mdCls, "digest", "([B)[B");
    if (!getInst || !digestMd) return false;

    jstring algo = env->NewStringUTF("SHA-256");
    jobject md = env->CallStaticObjectMethod(mdCls, getInst, algo);
    env->DeleteLocalRef(algo);
    if (clearExc(env) || !md) return false;

    auto hashBytes = static_cast<jbyteArray>(env->CallObjectMethod(md, digestMd, certBytes));
    if (clearExc(env) || !hashBytes || env->GetArrayLength(hashBytes) != 32) return false;

    jbyte raw[32];
    env->GetByteArrayRegion(hashBytes, 0, 32, raw);

    uint8_t diff = 0;
    for (int i = 0; i < 32; ++i) {
        diff |= static_cast<uint8_t>(raw[i]) ^ static_cast<uint8_t>(EXPECTED_SHA_ENC[i] ^ KEY_SHA);
    }
    return diff == 0;
}

void* watchdogLoop(void*) {
    while (true) {
        if (checkTracerPid() || checkSuspiciousMaps()) {
            _exit(0);
        }
        sleep(45);
    }
    return nullptr;
}

void startWatchdog() {
    if (watchdogStarted) return;
    watchdogStarted = true;
    pthread_t th;
    if (pthread_create(&th, nullptr, watchdogLoop, nullptr) == 0) {
        pthread_detach(th);
    }
}

} // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM*, void*) {
    if (checkTracerPid() || checkSuspiciousMaps()) {
        _exit(0);
    }
    startWatchdog();
    return JNI_VERSION_1_6;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_moraes_mods_NativeSec_getApiBase(JNIEnv* env, jclass) {
    char buf[47];
    for (size_t i = 0; i < 46; ++i) {
        buf[i] = static_cast<char>(API_URL_ENC[i] ^ KEY_URL);
    }
    buf[46] = '\0';
    return env->NewStringUTF(buf);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_moraes_mods_NativeSec_verifySignature(JNIEnv* env, jclass, jobject context) {
    return checkApkSignature(env, context) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_moraes_mods_NativeSec_isBeingDebugged(JNIEnv*, jclass) {
    return (checkTracerPid() || checkSuspiciousMaps()) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_moraes_mods_NativeSec_enforce(JNIEnv* env, jclass, jobject context) {
    startWatchdog();
    if (checkTracerPid() || checkSuspiciousMaps() || !checkApkSignature(env, context)) {
        _exit(0);
    }
}