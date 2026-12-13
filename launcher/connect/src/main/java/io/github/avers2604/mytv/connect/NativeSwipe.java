package io.github.avers2604.mytv.connect;

import remote.Remotemessage.RemoteKeyCode;

/** A completed single-finger gesture maps to at most one navigation key. */
final class NativeSwipe {
    private NativeSwipe(){}
    static RemoteKeyCode key(float dx,float dy,float threshold,boolean tap){
        if(!Float.isFinite(dx)||!Float.isFinite(dy)||!Float.isFinite(threshold)||threshold<=0)return null;
        float x=Math.abs(dx),y=Math.abs(dy);
        if(Math.max(x,y)<threshold)return tap?RemoteKeyCode.KEYCODE_DPAD_CENTER:null;
        if(x>=y*1.25f)return dx>0?RemoteKeyCode.KEYCODE_DPAD_RIGHT:RemoteKeyCode.KEYCODE_DPAD_LEFT;
        if(y>=x*1.25f)return dy>0?RemoteKeyCode.KEYCODE_DPAD_DOWN:RemoteKeyCode.KEYCODE_DPAD_UP;
        return null;
    }
}
