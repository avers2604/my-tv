package com.gathin.tvhome;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.os.Build;

/** Optional AGSL abstract scene. The rest of the launcher never depends on API 33 types. */
final class GpuAbstractEffect {
    interface Backend { boolean draw(Canvas canvas,float phase,float aspect); }
    private GpuAbstractEffect(){}
    static Backend create(boolean weak,boolean hardware){return create(weak,hardware,false);}
    static Backend create(boolean weak,boolean hardware,boolean aurora){
        if(!GpuScenePolicy.eligible(Build.VERSION.SDK_INT,weak,hardware))return null;
        if(Build.VERSION.SDK_INT>=33){
            try{return new Api33(aurora);}
            catch(RuntimeException|LinkageError failure){return null;}
        }
        return null;
    }
    @TargetApi(33)
    private static final class Api33 implements Backend {
        // Normalized Canvas coordinates, opaque output, periodic slow motion.
        // No textures, loops, noise sampling or additional offscreen surfaces.
        private static final String SOURCE=
            "uniform float phase;\n"+
            "uniform float aspect;\n"+
            "vec4 main(vec2 uv) {\n"+
            "  vec2 p = (uv - vec2(0.5)) * vec2(aspect, 1.0);\n"+
            "  float t = phase * 0.0104719755;\n"+
            "  float a = sin(p.x*3.0 + p.y*2.8 + sin(p.y*4.0 - t*3.0) + t*2.0);\n"+
            "  float b = cos(p.y*4.5 - p.x*1.6 + sin(p.x*2.2 + t*2.0) - t*3.0);\n"+
            "  float w = smoothstep(-0.9, 0.9, a);\n"+
            "  float v = smoothstep(-0.8, 0.8, b);\n"+
            "  vec3 c = mix(vec3(0.035,0.055,0.13),vec3(0.25,0.21,0.53),w);\n"+
            "  c = mix(c,vec3(0.15,0.47,0.50),v*0.72);\n"+
            "  float rim = smoothstep(0.15,1.3,length(p));\n"+
            "  return vec4(c*(1.0-rim*0.32),1.0);\n"+
            "}\n";
        // Transparent, premultiplied aurora overlay. Stars and foreground mountains stay Canvas.
        private static final String AURORA=
            "uniform float phase;\n"+
            "uniform float aspect;\n"+
            "vec4 main(vec2 uv) {\n"+
            "  float t=phase*0.0104719755;\n"+
            "  float x=uv.x*aspect;\n"+
            "  float ridge=0.33+0.075*sin(x*5.0+t*4.0)+0.04*sin(x*11.0-t*7.0);\n"+
            "  float d=uv.y-ridge;\n"+
            "  float folds=0.62+0.38*sin(x*23.0+2.0*sin(x*5.0+t*3.0)-t*5.0);\n"+
            "  float curtain=smoothstep(-0.15,0.015,d)*(1.0-smoothstep(0.02,0.30,d));\n"+
            "  float second=0.3*(1.0-smoothstep(0.0,0.11,abs(d-0.09)));\n"+
            "  float a=clamp((curtain*folds*0.65+second)*0.82,0.0,0.78);\n"+
            "  vec3 c=mix(vec3(0.18,0.95,0.68),vec3(0.53,0.32,0.92),smoothstep(0.02,0.25,d));\n"+
            "  return vec4(c*a,a);\n"+
            "}\n";
        private final RuntimeShader shader;
        private final Paint paint=new Paint();
        private boolean failed;
        Api33(boolean aurora){shader=new RuntimeShader(aurora?AURORA:SOURCE);paint.setShader(shader);}
        @Override public boolean draw(Canvas canvas,float phase,float aspect){
            if(failed||!canvas.isHardwareAccelerated())return false;
            try{
                shader.setFloatUniform("phase",phase);
                shader.setFloatUniform("aspect",Math.max(.5f,Math.min(3f,aspect)));
                canvas.drawRect(0,0,1,1,paint);
                return true;
            }catch(RuntimeException|LinkageError failure){
                failed=true;
                return false;
            }
        }
    }
}
