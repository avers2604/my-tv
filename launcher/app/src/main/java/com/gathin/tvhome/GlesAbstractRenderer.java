package com.gathin.tvhome;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** One original GLSL ES 1.00 pass; no textures, native library, video, or per-frame allocation. */
final class GlesAbstractRenderer implements GLSurfaceView.Renderer {
    interface Listener {
        void ready(String driver,int width,int height);
        void failed();
    }
    private static final String VERTEX=
        "attribute vec2 position;\n"+
        "varying vec2 uv;\n"+
        "void main(){uv=vec2(position.x*0.5+0.5,0.5-position.y*0.5);gl_Position=vec4(position,0.0,1.0);}";
    private static final String FRAGMENT=
        "precision mediump float;\n"+
        "varying vec2 uv;\n"+
        "uniform float angle;\n"+
        "uniform float aspect;\n"+
        "void main(){\n"+
        " vec2 p=(uv-vec2(0.5))*vec2(aspect,1.0);\n"+
        " float a=sin(p.x*3.0+p.y*2.8+sin(p.y*4.0-angle*3.0)+angle*2.0);\n"+
        " float b=cos(p.y*4.5-p.x*1.6+sin(p.x*2.2+angle*2.0)-angle*3.0);\n"+
        " vec3 c=mix(vec3(0.035,0.055,0.13),vec3(0.25,0.21,0.53),smoothstep(-0.9,0.9,a));\n"+
        " c=mix(c,vec3(0.15,0.47,0.50),smoothstep(-0.8,0.8,b)*0.72);\n"+
        " float rim=smoothstep(0.15,1.3,length(p));\n"+
        " gl_FragColor=vec4(c*(1.0-rim*0.32),1.0);\n"+
        "}";
    private final Listener listener;
    private final FloatBuffer quad=ByteBuffer.allocateDirect(8*Float.BYTES)
        .order(ByteOrder.nativeOrder()).asFloatBuffer();
    private volatile float phase;
    private int program,position,angle,aspect;
    private float ratio=16f/9f;
    private boolean failed;
    private String driver="";
    GlesAbstractRenderer(Listener listener){
        this.listener=listener;
        quad.put(new float[]{-1,-1,1,-1,-1,1,1,1}).position(0);
    }
    void phase(float value){phase=value;}
    @Override public void onSurfaceCreated(GL10 unused,EGLConfig config){
        program=0;failed=false;
        try{
            GLES20.glClearColor(.035f,.055f,.13f,1f);
            program=link();
            position=GLES20.glGetAttribLocation(program,"position");
            angle=GLES20.glGetUniformLocation(program,"angle");
            aspect=GLES20.glGetUniformLocation(program,"aspect");
            if(position<0||angle<0||aspect<0)throw new IllegalStateException("GLSL locations");
            driver=String.valueOf(GLES20.glGetString(GLES20.GL_RENDERER))+" · "+
                String.valueOf(GLES20.glGetString(GLES20.GL_VERSION));
            GLES20.glDisable(GLES20.GL_DEPTH_TEST);
            if(GLES20.glGetError()!=GLES20.GL_NO_ERROR)throw new IllegalStateException("GL initialization");
        }catch(RuntimeException|LinkageError failure){fail();}
    }
    @Override public void onSurfaceChanged(GL10 unused,int width,int height){
        if(failed)return;
        try{
            GLES20.glViewport(0,0,width,height);
            ratio=Math.max(.5f,Math.min(3f,width/(float)Math.max(1,height)));
            if(GLES20.glGetError()!=GLES20.GL_NO_ERROR)throw new IllegalStateException("GL viewport");
            listener.ready(driver,width,height);
        }catch(RuntimeException|LinkageError failure){fail();}
    }
    @Override public void onDrawFrame(GL10 unused){
        if(failed||program==0)return;
        try{
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            GLES20.glUseProgram(program);
            GLES20.glUniform1f(angle,phase*(float)(2*Math.PI/600.0));
            GLES20.glUniform1f(aspect,ratio);
            quad.position(0);
            GLES20.glEnableVertexAttribArray(position);
            GLES20.glVertexAttribPointer(position,2,GLES20.GL_FLOAT,false,0,quad);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);
            GLES20.glDisableVertexAttribArray(position);
            if(GLES20.glGetError()!=GLES20.GL_NO_ERROR)fail();
        }catch(RuntimeException|LinkageError failure){fail();}
    }
    private void fail(){
        if(failed)return;
        failed=true;
        listener.failed();
    }
    private static int compile(int type,String source){
        int shader=GLES20.glCreateShader(type);
        if(shader==0)throw new IllegalStateException("GL create shader");
        GLES20.glShaderSource(shader,source);
        GLES20.glCompileShader(shader);
        int[] ok=new int[1];
        GLES20.glGetShaderiv(shader,GLES20.GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0){GLES20.glDeleteShader(shader);throw new IllegalStateException("GL compile");}
        return shader;
    }
    private static int link(){
        int v=0,f=0,p=0;
        boolean linked=false;
        try{
            v=compile(GLES20.GL_VERTEX_SHADER,VERTEX);
            f=compile(GLES20.GL_FRAGMENT_SHADER,FRAGMENT);
            p=GLES20.glCreateProgram();
            if(p==0)throw new IllegalStateException("GL create program");
            GLES20.glAttachShader(p,v);GLES20.glAttachShader(p,f);GLES20.glLinkProgram(p);
            int[] ok=new int[1];
            GLES20.glGetProgramiv(p,GLES20.GL_LINK_STATUS,ok,0);
            if(ok[0]==0)throw new IllegalStateException("GL link");
            linked=true;
            return p;
        }finally{
            if(v!=0)GLES20.glDeleteShader(v);
            if(f!=0)GLES20.glDeleteShader(f);
            if(!linked&&p!=0)GLES20.glDeleteProgram(p);
        }
    }
}
