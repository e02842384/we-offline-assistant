#include <jni.h>
#include <cstdlib>
#include <vector>
#include "cactus.h"

extern "C" JNIEXPORT jboolean JNICALL
Java_eg_unofficial_weassist_Needle_load(JNIEnv* env, jclass, jbyteArray model) {
    jsize n = env->GetArrayLength(model);
    auto* data = static_cast<jbyte*>(std::malloc(n));   // kept for the process lifetime
    if (!data) return JNI_FALSE;
    env->GetByteArrayRegion(model, 0, n, data);
    if (cactus_load(reinterpret_cast<const unsigned char*>(data), n) < 0) return JNI_FALSE;
    return cactus_init("", "[]", nullptr) >= 0 ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jfloatArray JNICALL
Java_eg_unofficial_weassist_Needle_embed(JNIEnv* env, jclass, jbyteArray utf8) {
    jsize n = env->GetArrayLength(utf8);
    std::vector<char> text(n + 1, 0);
    env->GetByteArrayRegion(utf8, 0, n, reinterpret_cast<jbyte*>(text.data()));
    int dim = cactus_embed(text.data(), nullptr, 0, nullptr, 0);
    if (dim <= 0) return nullptr;
    std::vector<float> out(dim);
    if (cactus_embed(text.data(), nullptr, 0, out.data(), dim) != dim) return nullptr;
    jfloatArray result = env->NewFloatArray(dim);
    env->SetFloatArrayRegion(result, 0, dim, out.data());
    return result;
}
