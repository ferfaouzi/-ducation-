// Petit pont vers ONNX Runtime, déjà présent dans l'application pour la voix. Il sert à lire l'écriture de l'enfant, sans Internet.
#include <dlfcn.h>
#include <jni.h>
#include <stdlib.h>
#include "onnxruntime_c_api.h"

typedef struct { OrtEnv *env; OrtSession *session; OrtMemoryInfo *mem; char *in, *out; } Reader;
static const OrtApi *api = NULL;

static int bad(OrtStatus *s) { if (!s) return 0; api->ReleaseStatus(s); return 1; }
static void release(Reader *r) {
    if (!r) return;
    if (r->mem) api->ReleaseMemoryInfo(r->mem);
    if (r->session) api->ReleaseSession(r->session);
    if (r->env) api->ReleaseEnv(r->env);
    free(r->in); free(r->out); free(r);
}
static char *name(Reader *r, int input) {
    OrtAllocator *a; char *n = NULL, *copy = NULL;
    if (bad(api->GetAllocatorWithDefaultOptions(&a))) return NULL;
    if (bad(input ? api->SessionGetInputName(r->session, 0, a, &n) : api->SessionGetOutputName(r->session, 0, a, &n))) return NULL;
    size_t k = 0; while (n[k]) k++;
    copy = calloc(k + 1, 1); if (copy) for (size_t i = 0; i < k; i++) copy[i] = n[i];
    bad(api->AllocatorFree(a, n)); return copy;
}

JNIEXPORT jlong JNICALL Java_tn_monfrancais_intelligent_writing_Ink_open(JNIEnv *e, jobject o, jbyteArray model) {
    if (!api) {
        void *lib = dlopen("libonnxruntime.so", RTLD_NOW); if (!lib) return 0;
        const OrtApiBase *(*base)(void) = (const OrtApiBase *(*)(void)) dlsym(lib, "OrtGetApiBase"); if (!base) return 0;
        api = base()->GetApi(20); if (!api) return 0; // version 20 de l'interface : toutes les fonctions utilisées ici y existent
    }
    Reader *r = calloc(1, sizeof(Reader)); if (!r) return 0;
    OrtSessionOptions *opt = NULL; jsize n = (*e)->GetArrayLength(e, model); jbyte *b = (*e)->GetByteArrayElements(e, model, NULL); int ok = 0;
    if (b && !bad(api->CreateEnv(ORT_LOGGING_LEVEL_ERROR, "lecture", &r->env)) && !bad(api->CreateSessionOptions(&opt))) {
        bad(api->SetIntraOpNumThreads(opt, 2)); bad(api->SetSessionGraphOptimizationLevel(opt, ORT_ENABLE_ALL));
        ok = !bad(api->CreateSessionFromArray(r->env, b, (size_t) n, opt, &r->session)) && !bad(api->CreateCpuMemoryInfo(OrtArenaAllocator, OrtMemTypeDefault, &r->mem)) && (r->in = name(r, 1)) && (r->out = name(r, 0));
    }
    if (opt) api->ReleaseSessionOptions(opt);
    if (b) (*e)->ReleaseByteArrayElements(e, model, b, JNI_ABORT);
    if (!ok) { release(r); return 0; }
    return (jlong) (intptr_t) r;
}

JNIEXPORT jfloatArray JNICALL Java_tn_monfrancais_intelligent_writing_Ink_run(JNIEnv *e, jobject o, jlong h, jfloatArray input, jint width) {
    Reader *r = (Reader *) (intptr_t) h; if (!r || width < 1 || (*e)->GetArrayLength(e, input) != 3 * 48 * width) return NULL;
    jfloat *x = (*e)->GetFloatArrayElements(e, input, NULL); if (!x) return NULL;
    int64_t shape[4] = {1, 3, 48, width}; OrtValue *in = NULL, *out = NULL; OrtTensorTypeAndShapeInfo *info = NULL; jfloatArray res = NULL;
    const char *ins[] = {r->in}, *outs[] = {r->out}; float *y; size_t count;
    if (!bad(api->CreateTensorWithDataAsOrtValue(r->mem, x, sizeof(float) * 3 * 48 * (size_t) width, shape, 4, ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &in))
        && !bad(api->Run(r->session, NULL, ins, (const OrtValue *const *) &in, 1, outs, 1, &out))
        && !bad(api->GetTensorTypeAndShape(out, &info)) && !bad(api->GetTensorShapeElementCount(info, &count)) && !bad(api->GetTensorMutableData(out, (void **) &y))) {
        res = (*e)->NewFloatArray(e, (jsize) count); if (res) (*e)->SetFloatArrayRegion(e, res, 0, (jsize) count, y);
    }
    if (info) api->ReleaseTensorTypeAndShapeInfo(info);
    if (out) api->ReleaseValue(out);
    if (in) api->ReleaseValue(in);
    (*e)->ReleaseFloatArrayElements(e, input, x, JNI_ABORT);
    return res;
}

JNIEXPORT void JNICALL Java_tn_monfrancais_intelligent_writing_Ink_close(JNIEnv *e, jobject o, jlong h) { release((Reader *) (intptr_t) h); }
