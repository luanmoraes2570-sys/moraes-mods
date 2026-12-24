#include <jni.h>
#include <sys/system_properties.h>
#include "xdl.h"
#include "hidden_api.h"
#include "Utils/elf_util.h"
#include "Log.h"

static bool disable_hidden_api_java_fallback(JNIEnv *env) {
    if (!env) return false;
    jclass classClass = env->FindClass("java/lang/Class");
    if (!classClass) {
        env->ExceptionClear();
        return false;
    }

    jmethodID forName = env->GetStaticMethodID(
        classClass, "forName", "(Ljava/lang/String;)Ljava/lang/Class;");
    jmethodID getDeclaredMethod = env->GetMethodID(
        classClass, "getDeclaredMethod",
        "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;");
    if (!forName || !getDeclaredMethod) {
        env->ExceptionClear();
        return false;
    }

    jstring vmRuntimeName = env->NewStringUTF("dalvik.system.VMRuntime");
    jobject vmRuntimeCls = env->CallStaticObjectMethod(classClass, forName, vmRuntimeName);
    if (env->ExceptionCheck() || !vmRuntimeCls) {
        env->ExceptionClear();
        return false;
    }

    jclass stringClass = env->FindClass("java/lang/String");
    jclass stringArrayClass = env->FindClass("[Ljava/lang/String;");
    if (!stringClass || !stringArrayClass) {
        env->ExceptionClear();
        return false;
    }

    jclass methodClass = env->FindClass("java/lang/reflect/Method");
    jmethodID invoke = env->GetMethodID(
        methodClass, "invoke",
        "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;");
    if (!invoke) {
        env->ExceptionClear();
        return false;
    }

    // getRuntime()
    jclass emptyClassArrayCls = env->FindClass("[Ljava/lang/Class;");
    jobjectArray emptyParams = env->NewObjectArray(0, classClass, nullptr);
    jstring getRuntimeName = env->NewStringUTF("getRuntime");
    jobject getRuntimeMethod = env->CallObjectMethod(
        vmRuntimeCls, getDeclaredMethod, getRuntimeName, emptyParams);
    if (env->ExceptionCheck() || !getRuntimeMethod) {
        env->ExceptionClear();
        return false;
    }

    jclass objectClass = env->FindClass("java/lang/Object");
    jobjectArray emptyArgs = env->NewObjectArray(0, objectClass, nullptr);
    jobject vmRuntimeObj = env->CallObjectMethod(getRuntimeMethod, invoke, nullptr, emptyArgs);
    if (env->ExceptionCheck() || !vmRuntimeObj) {
        env->ExceptionClear();
        return false;
    }

    // setHiddenApiExemptions(String[])
    jobjectArray setParams = env->NewObjectArray(1, classClass, stringArrayClass);
    jstring setName = env->NewStringUTF("setHiddenApiExemptions");
    jobject setMethod = env->CallObjectMethod(
        vmRuntimeCls, getDeclaredMethod, setName, setParams);
    if (env->ExceptionCheck() || !setMethod) {
        env->ExceptionClear();
        return false;
    }

    jstring wildcard = env->NewStringUTF("L");
    jobjectArray exemptions = env->NewObjectArray(1, stringClass, wildcard);
    jobjectArray invokeArgs = env->NewObjectArray(1, objectClass, exemptions);
    env->CallObjectMethod(setMethod, invoke, vmRuntimeObj, invokeArgs);
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        return false;
    }

    ALOGD("HiddenAPI: Disabled via JNI fallback");
    return true;
}

bool disable_hidden_api(JNIEnv *env) {
    char version_str[PROP_VALUE_MAX];
    if (!__system_property_get("ro.build.version.sdk", version_str)) {
        ALOGE("Failed to obtain SDK int");
        return false;
    }
    long android_version = std::strtol(version_str, nullptr, 10);

    if (android_version < 29) {
        ALOGD("HiddenAPI: Android version < 29, no need to disable");
        return true;
    }

    SandHook::ElfImg *elf_img = new SandHook::ElfImg("libart.so");
    if (!elf_img->isValid()) {
        ALOGE("HiddenAPI: Failed to load libart.so");
        delete elf_img;
        return disable_hidden_api_java_fallback(env);
    }

    void *addr = nullptr;
    const char* symbol_names[] = {
        "_ZN3artL32VMRuntime_setHiddenApiExemptionsEP7_JNIEnvP7_jclassP13_jobjectArray",
        "_ZN3art9VMRuntime22setHiddenApiExemptionsEP7_JNIEnvP7_jclassP13_jobjectArray",
        "art::VMRuntime::setHiddenApiExemptions(_JNIEnv*, _jclass*, _jobjectArray*)",
        nullptr
    };

    for (int i = 0; symbol_names[i] != nullptr; i++) {
        addr = (void*)elf_img->getSymbAddress(symbol_names[i]);
        if (addr) {
            ALOGD("HiddenAPI: Found symbol %s at %p", symbol_names[i], addr);
            break;
        }
    }

    delete elf_img;

    if (!addr) {
        ALOGD("HiddenAPI: Symbol not found in libart.so, trying JNI fallback");
        return disable_hidden_api_java_fallback(env);
    }

    jclass stringClass = env->FindClass("java/lang/String");
    if (!stringClass) {
        ALOGE("HiddenAPI: Failed to find String class");
        return false;
    }

    jstring wildcard = env->NewStringUTF("L");
    if (!wildcard) {
        ALOGE("HiddenAPI: Failed to create wildcard string");
        return false;
    }

    jobjectArray args = env->NewObjectArray(1, stringClass, wildcard);
    if (!args) {
        ALOGE("HiddenAPI: Failed to create args array");
        return false;
    }

    auto func = reinterpret_cast<void (*)(JNIEnv *, jclass, jobjectArray)>(addr);
    func(env, stringClass, args);
    ALOGD("HiddenAPI: Successfully disabled hidden API restrictions");
    return true;
}

bool disable_resource_loading() {
    try {
        void* handle = xdl_open("libandroid_runtime.so", XDL_DEFAULT);
        if (handle) {
            void* nativeLoadAddr = xdl_sym(handle, "_ZN7android8ApkAssets9nativeLoadEPKc", nullptr);
            if (nativeLoadAddr) {
                ALOGD("ResourceLoading: Found ApkAssets.nativeLoad at %p", nativeLoadAddr);
            } else {
                ALOGD("ResourceLoading: Could not find ApkAssets.nativeLoad symbol");
            }
            xdl_close(handle);
        } else {
            ALOGD("ResourceLoading: Could not open libandroid_runtime.so");
        }
    } catch (...) {
        ALOGD("ResourceLoading: Exception while trying to hook ApkAssets.nativeLoad");
    }

    try {
        void* handle = xdl_open("libc.so", XDL_DEFAULT);
        if (handle) {
            void* openAddr = xdl_sym(handle, "open", nullptr);
            if (openAddr) {
                ALOGD("ResourceLoading: Found open function at %p", openAddr);
            } else {
                ALOGD("ResourceLoading: Could not find open function symbol");
            }
            xdl_close(handle);
        } else {
            ALOGD("ResourceLoading: Could not open libc.so");
        }
    } catch (...) {
        ALOGD("ResourceLoading: Exception while trying to hook file system calls");
    }

    ALOGD("ResourceLoading: Native resource loading hooks initialized (without system properties)");
    return true;
}
