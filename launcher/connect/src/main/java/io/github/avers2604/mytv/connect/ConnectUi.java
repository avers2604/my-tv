package io.github.avers2604.mytv.connect;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

/** Native lightweight Connect cards, with visible touch and remote focus states. */
final class ConnectUi {
    private ConnectUi() {}
    static int dp(Context context,int value) {
        return Math.round(value*context.getResources().getDisplayMetrics().density);
    }
    static GradientDrawable background(Context c,int start,int end,int border,int stroke,int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
        d.setCornerRadius(dp(c,radius));
        if(stroke>0)d.setStroke(dp(c,stroke),border);
        return d;
    }
    static GradientDrawable page(Context c) {
        return background(c,0xff142e49,0xff0a1424,0,0,0);
    }
    static GradientDrawable panel(Context c) {
        return background(c,0xff21374b,0xff17283b,0xff415d73,1,16);
    }
    private static StateListDrawable cardBackground(Context c,boolean primary) {
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},background(c,0xff29384a,0xff1a2532,0xff425367,1,16));
        states.addState(new int[]{android.R.attr.state_pressed},background(c,0xff28668c,0xff174266,0xffb3e8ff,2,16));
        states.addState(new int[]{android.R.attr.state_focused},background(c,0xff225c82,0xff183c63,0xff99ddff,2,16));
        states.addState(new int[]{},primary?background(c,0xff1f5278,0xff123552,0xff639dc1,1,16):
                background(c,0xff263c53,0xff1b2c41,0xff476075,1,16));
        return states;
    }
    static void card(Button button,int icon,boolean primary) {
        Context c=button.getContext();
        button.setAllCaps(false);
        button.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        button.setTextSize(primary?22:17);
        button.setLetterSpacing(0);
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
                new int[]{0xffa4b0bf,0xfff4f8ff}));
        button.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        button.setSingleLine(false);
        button.setHorizontallyScrolling(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(c,primary?82:78));
        button.setMinimumHeight(dp(c,primary?82:78));
        button.setStateListAnimator(null);
        button.setBackgroundTintList(null);
        button.setBackground(cardBackground(c,primary));
        button.setPaddingRelative(dp(c,18),dp(c,12),dp(c,18),dp(c,12));
        button.setFocusable(true);
        if(icon!=0) {
            Drawable d=c.getDrawable(icon);
            if(d!=null) {
                d=d.mutate();d.setTint(0xffa6d9fc);
                int size=dp(c,primary?38:29);
                d.setBounds(0,0,size,size);
                button.setCompoundDrawablesRelative(d,null,null,null);
                button.setCompoundDrawablePadding(dp(c,14));
            }
        }
        // Wrapping rather than clipping long localized titles at large font scale.
    }
    static void text(Button button,int title,int description) {
        Context c=button.getContext();
        String heading=c.getString(title);
        if(description==0){button.setText(heading);return;}
        String detail=c.getString(description);
        SpannableString value=new SpannableString(heading+"\n"+detail);
        value.setSpan(new StyleSpan(Typeface.BOLD),0,heading.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        value.setSpan(new RelativeSizeSpan(.78f),heading.length()+1,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        value.setSpan(new ForegroundColorSpan(0xffc7d9ec),heading.length()+1,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(value);
    }
    static void full(LinearLayout parent,View view) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(parent.getContext(),10);
        parent.addView(view,lp);
    }
    static void grid(LinearLayout parent,int columns,Button... cards) {
        if(columns!=2) {
            for(Button b:cards)full(parent,b);
            return;
        }
        Context c=parent.getContext();
        for(int i=0;i<cards.length;i+=2){
            if(i+1==cards.length){full(parent,cards[i]);break;}
            LinearLayout row=new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);row.setBaselineAligned(false);
            // Horizontal LinearLayout remeasures MATCH_PARENT children to the row's measured height.
            LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-1,1);
            LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-1,1);
            right.setMarginStart(dp(c,10));
            row.addView(cards[i],left);row.addView(cards[i+1],right);
            full(parent,row);
        }
    }
}
