package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.Button;
import java.util.function.Consumer;
import remote.Remotemessage.RemoteKeyCode;

/** Button semantics for accessibility; swipes are directional, not a mouse pointer. */
final class NativeTouchpad extends Button {
    private final Consumer<RemoteKeyCode> send;
    private final float threshold;
    private final long tapLimit=ViewConfiguration.getLongPressTimeout();
    private float startX,startY;
    private long started;
    private boolean tracking;
    NativeTouchpad(Context context,Consumer<RemoteKeyCode> send){
        super(context);this.send=send;
        threshold=Math.max(ViewConfiguration.get(context).getScaledTouchSlop()*3f,
            32f*getResources().getDisplayMetrics().density);
        setText(R.string.native_touchpad);
        setAllCaps(false);
        setContentDescription(context.getString(R.string.native_touchpad));
        setOnClickListener(v->send.accept(RemoteKeyCode.KEYCODE_DPAD_CENTER));
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!isEnabled()){reset();return false;}
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                tracking=true;startX=e.getX();startY=e.getY();started=e.getEventTime();
                setPressed(true);
                if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                reset();return true;
            case MotionEvent.ACTION_UP:
                if(tracking&&e.getPointerCount()==1){
                    RemoteKeyCode key=NativeSwipe.key(e.getX()-startX,e.getY()-startY,threshold,e.getEventTime()-started<tapLimit);
                    reset();
                    if(key==RemoteKeyCode.KEYCODE_DPAD_CENTER)performClick();
                    else if(key!=null)send.accept(key);
                }else reset();
                return true;
            default:return true;
        }
    }
    private void reset(){
        tracking=false;setPressed(false);
        if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    }
    @Override public boolean performClick(){return super.performClick();}
    @Override protected void onDetachedFromWindow(){reset();super.onDetachedFromWindow();}
}
