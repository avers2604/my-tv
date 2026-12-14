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


extern int32_t mytv_season_band(uint32_t *,const uint32_t *,size_t,
        uint32_t,uint32_t,uint32_t,uint32_t,uint32_t,uint32_t);
JNIEXPORT jint JNICALL Java_com_gathin_tvhome_SeasonNative_gradeNative(JNIEnv *env,jclass unused,
        jobject pixels,jobject mask,jint profile,jint season,jint width,jint height,jint start,jint rows){
    (void)unused;
    if(!pixels||!mask||profile<0||profile>3||season<1||season>4||width<1||width>1600||
       height<1||height>900||start<0||rows<1||rows>8||start>height-rows)return 1;
    jlong pc=(*env)->GetDirectBufferCapacity(env,pixels),mc=(*env)->GetDirectBufferCapacity(env,mask);
    size_t count=(size_t)width*(size_t)rows;
    if(pc<(jlong)(count*4)||mc!=pc||pc>(jlong)(width*8*4))return 1;
    uint32_t *p=(uint32_t *)(*env)->GetDirectBufferAddress(env,pixels);
    const uint32_t *m=(const uint32_t *)(*env)->GetDirectBufferAddress(env,mask);
    if(!p||!m)return 1;
    jclass cls=(*env)->GetObjectClass(env,pixels);
    if(!cls)return 1;
    jmethodID ro=(*env)->GetMethodID(env,cls,"isReadOnly","()Z");
    if(!ro){(*env)->DeleteLocalRef(env,cls);return 1;}
    jboolean readonly=(*env)->CallBooleanMethod(env,pixels,ro);
    (*env)->DeleteLocalRef(env,cls);
    if((*env)->ExceptionCheck(env)||readonly)return 1;
    return (jint)mytv_season_band(p,m,count,(uint32_t)profile,(uint32_t)season,
        (uint32_t)width,(uint32_t)height,(uint32_t)start,(uint32_t)rows);
}


extern int32_t mytv_sky_frame(const uint32_t *,uint32_t *,size_t,uint32_t,uint32_t,int32_t);
JNIEXPORT jint JNICALL Java_com_gathin_tvhome_SkyNative_fillNative(JNIEnv *env,jclass unused,
        jobject mask,jobject out,jint width,jint height,jint frame){
    (void)unused;
    if(!mask||!out||width<1||width>320||height<1||height>180||frame<0||frame>=8)return 1;
    size_t count=(size_t)width*(size_t)height;
    if((*env)->GetDirectBufferCapacity(env,mask)!=(jlong)(count*4)||
       (*env)->GetDirectBufferCapacity(env,out)!=(jlong)(count*4))return 1;
    const uint32_t *m=(const uint32_t *)(*env)->GetDirectBufferAddress(env,mask);
    uint32_t *p=(uint32_t *)(*env)->GetDirectBufferAddress(env,out);
    if(!m||!p)return 1;
    jclass cls=(*env)->GetObjectClass(env,out);
    if(!cls)return 1;
    jmethodID ro=(*env)->GetMethodID(env,cls,"isReadOnly","()Z");
    if(!ro){(*env)->DeleteLocalRef(env,cls);return 1;}
    jboolean readonly=(*env)->CallBooleanMethod(env,out,ro);
    (*env)->DeleteLocalRef(env,cls);
    if((*env)->ExceptionCheck(env)||readonly)return 1;
    return (jint)mytv_sky_frame(m,p,count,(uint32_t)width,(uint32_t)height,(int32_t)frame);
}
