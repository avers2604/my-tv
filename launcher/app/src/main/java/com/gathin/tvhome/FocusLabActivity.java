package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.rubensousa.dpadrecyclerview.DpadRecyclerView;

/** Manual, isolated comparison of grid engines using identical synthetic tiles.
 * No app launches, packages queried, settings persisted or background work.
 */
public final class FocusLabActivity extends Activity {
    private static final int COLS=5, COUNT=60;
    private LinearLayout root;
    private TextView status;
    private RecyclerView grid;
    private boolean dpad;
    private int selected=0, moves=0, confirmed=0;
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(LauncherLocale.wrap(base));}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){
            dpad=state.getBoolean("dpad");
            selected=Math.max(0,Math.min(COUNT-1,state.getInt("selected")));
        }
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(36),dp(24),dp(36),dp(24));
        root.setBackgroundColor(0xff151923);
        status=new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(20);
        root.addView(status,new LinearLayout.LayoutParams(-1,dp(54)));
        TextView hint=new TextView(this);
        hint.setText(R.string.focus_lab_hint);
        hint.setTextColor(0xffd0d5df);
        hint.setTextSize(16);
        root.addView(hint,new LinearLayout.LayoutParams(-1,dp(52)));
        TextView toggle=new TextView(this);
        toggle.setText(R.string.focus_lab_switch);
        toggle.setTextColor(Color.WHITE);
        toggle.setTextSize(18);
        toggle.setGravity(Gravity.CENTER);
        toggle.setFocusable(true);
        toggle.setClickable(true);
        toggle.setBackground(tileBackground());
        root.addView(toggle,new LinearLayout.LayoutParams(dp(320),dp(56)));
        toggle.setOnClickListener(v->{dpad=!dpad;rebuild();});
        setContentView(root);
        rebuild();
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private void updateStatus(){
        status.setText(getString(R.string.focus_lab_status,
            dpad?"DpadRecyclerView 1.4.3":"RecyclerView 1.4.0",selected+1,moves,confirmed));
    }
    private void rebuild(){
        if(grid!=null){
            RecyclerView old=grid;
            grid=null;
            old.setAdapter(null);
            root.removeView(old);
        }
        moves=0;confirmed=0;
        if(dpad){
            DpadRecyclerView view=new DpadRecyclerView(this);
            view.setSpanCount(COLS);
            view.setOrientation(RecyclerView.VERTICAL);
            grid=view;
        }else{
            grid=new RecyclerView(this);
            grid.setLayoutManager(new GridLayoutManager(this,COLS));
        }
        final RecyclerView engine=grid;
        engine.setItemAnimator(null);
        engine.setClipToPadding(false);
        engine.setPadding(0,dp(12),0,0);
        engine.setAdapter(new Tiles(engine));
        root.addView(engine,new LinearLayout.LayoutParams(-1,0,1));
        final int restore=selected;
        updateStatus();
        if(engine instanceof DpadRecyclerView){
            ((DpadRecyclerView)engine).setSelectedPosition(restore);
            engine.requestFocus();
        }else{
            engine.scrollToPosition(restore);
            engine.post(()->{
                if(grid!=engine||isFinishing())return;
                RecyclerView.ViewHolder holder=engine.findViewHolderForAdapterPosition(restore);
                if(holder!=null)holder.itemView.requestFocus();
                else engine.requestFocus();
            });
        }
    }
    private StateListDrawable tileBackground(){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused},shape(0xff285b91,0xffdcecff));
        states.addState(new int[]{},shape(0xff293240,0xff495364));
        return states;
    }
    private GradientDrawable shape(int color,int stroke){
        GradientDrawable out=new GradientDrawable();
        out.setColor(color);out.setCornerRadius(dp(10));out.setStroke(dp(2),stroke);
        return out;
    }
    private final class Tiles extends RecyclerView.Adapter<RecyclerView.ViewHolder>{
        private final RecyclerView owner;
        Tiles(RecyclerView owner){this.owner=owner;setHasStableIds(true);}
        @Override public long getItemId(int position){return position+1L;}
        @Override public int getItemCount(){return COUNT;}
        @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent,int type){
            TextView tile=new TextView(FocusLabActivity.this);
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,dp(82));
            params.setMargins(dp(6),dp(6),dp(6),dp(6));
            tile.setLayoutParams(params);tile.setTextColor(Color.WHITE);
            tile.setGravity(Gravity.CENTER);tile.setTextSize(20);tile.setTypeface(null,Typeface.BOLD);
            tile.setBackground(tileBackground());tile.setFocusable(true);tile.setClickable(true);
            return new RecyclerView.ViewHolder(tile){};
        }
        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder,int position){
            TextView tile=(TextView)holder.itemView;
            tile.setText(getString(R.string.focus_lab_tile,position+1));
            tile.setOnFocusChangeListener((v,focus)->{
                int current=holder.getBindingAdapterPosition();
                if(focus&&grid==owner&&current!=RecyclerView.NO_POSITION){
                    if(selected!=current)moves++;
                    selected=current;updateStatus();
                }
            });
            tile.setOnClickListener(v->{
                int current=holder.getBindingAdapterPosition();
                if(grid==owner&&current!=RecyclerView.NO_POSITION){confirmed++;updateStatus();}
            });
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        // MENU/INFO are optional shortcuts; the visible toggle also works with D-pad.
        int code=event.getKeyCode();
        if(code==KeyEvent.KEYCODE_MENU||code==KeyEvent.KEYCODE_INFO){
            if(event.getAction()==KeyEvent.ACTION_UP&&!event.isCanceled()){dpad=!dpad;rebuild();}
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);state.putBoolean("dpad",dpad);state.putInt("selected",selected);
    }
    @Override protected void onDestroy(){
        if(grid!=null){RecyclerView old=grid;grid=null;old.setAdapter(null);}
        super.onDestroy();
    }
}
