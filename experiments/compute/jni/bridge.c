#include <jni.h>
#include <stdint.h>
#include <stddef.h>

extern int32_t mytv_half_box(const uint8_t *,size_t,uint32_t,uint32_t,uint8_t *,size_t);

/* Private experiment ABI: buffers owned by synchronized Java session, not arbitrary pointers. */
JNIEXPORT jint JNICALL Java_NativeHalfBox_resizeNative(JNIEnv *env,jclass unused,
        jobject input,jint width,jint height,jobject output){
    (void)unused;
    if(!input||!output||width<=0||height<=0)return 1;
    jlong in_cap=(*env)->GetDirectBufferCapacity(env,input);
    jlong out_cap=(*env)->GetDirectBufferCapacity(env,output);
    if(in_cap<=0||out_cap<=0||in_cap>33600000||out_cap>33600000)return 1;
    uint8_t *in=(uint8_t *)(*env)->GetDirectBufferAddress(env,input);
    uint8_t *out=(uint8_t *)(*env)->GetDirectBufferAddress(env,output);
    if(!in||!out)return 1;
    jclass cls=(*env)->GetObjectClass(env,output);
    if(!cls)return 1;
    jmethodID ro=(*env)->GetMethodID(env,cls,"isReadOnly","()Z");
    if(!ro){(*env)->DeleteLocalRef(env,cls);return 1;}
    jboolean readonly=(*env)->CallBooleanMethod(env,output,ro);
    (*env)->DeleteLocalRef(env,cls);
    if((*env)->ExceptionCheck(env)||readonly)return 1;
    return (jint)mytv_half_box(in,(size_t)in_cap,(uint32_t)width,(uint32_t)height,out,(size_t)out_cap);
}
