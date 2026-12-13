package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Lightweight shared phone remote styling: native views, no animation, bitmap or rendering engine. */
final class RemoteUi {
    static final int BACKGROUND=0xff111720, SURFACE=0xff202c39, TEXT=0xfff0f3f8, MUTED=0xffb5c3d4;
    private static final int NORMAL=0xff304154, PRIMARY=0xff416686, POWER=0xff653b46, DISABLED=0xff1a2531;
    private RemoteUi(){}
    static int dp(Context context,float value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
    private static GradientDrawable shape(Context c,int fill,int radius,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(c,radius));
        if(border!=0)d.setStroke(dp(c,2),border);return d;
    }
    static void button(Button button,boolean primary,boolean power){
        Context c=button.getContext();
        int fill=power?POWER:primary?PRIMARY:NORMAL;
        android.graphics.drawable.StateListDrawable bg=new android.graphics.drawable.StateListDrawable();
        bg.addState(new int[]{-android.R.attr.state_enabled},shape(c,DISABLED,14,0));
        bg.addState(new int[]{android.R.attr.state_focused},shape(c,fill,14,0xffb5d7ff));
        bg.addState(new int[]{},shape(c,fill,14,0));
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),bg,shape(c,Color.WHITE,14,0)));
        button.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff91a2b6,TEXT}));
        button.setAllCaps(false);button.setTextSize(14);button.setMinWidth(0);button.setMinimumWidth(0);
        button.setMinHeight(dp(c,48));button.setMinimumHeight(dp(c,48));
        button.setPadding(dp(c,8),dp(c,10),dp(c,8),dp(c,10));
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
    }
    static void section(LinearLayout parent,int label){
        Context c=parent.getContext();TextView heading=new TextView(c);
        heading.setText(label);heading.setTextColor(MUTED);heading.setTextSize(13);
        heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        heading.setPadding(dp(c,2),dp(c,16),dp(c,2),dp(c,6));
        if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        parent.addView(heading);
    }
    static void card(LinearLayout layout){
        Context c=layout.getContext();layout.setBackground(shape(c,SURFACE,20,0));
        layout.setPadding(dp(c,8),dp(c,8),dp(c,8),dp(c,8));
    }
    static LinearLayout.LayoutParams weighted(Context c){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1);
        p.setMargins(dp(c,3),dp(c,3),dp(c,3),dp(c,3));return p;
    }
    static void text(TextView text,boolean prominent){
        text.setTextColor(prominent?TEXT:MUTED);text.setTextSize(prominent?22:14);
        if(prominent)text.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
    }
    static void toggle(Button button,View panel){
        boolean expanded=panel.getVisibility()==View.VISIBLE;
        panel.setVisibility(expanded?View.GONE:View.VISIBLE);
        button.setSelected(!expanded);
        if(android.os.Build.VERSION.SDK_INT>=30)
            button.setStateDescription(button.getContext().getString(expanded?R.string.remote_collapsed:R.string.remote_expanded));
    }
}
