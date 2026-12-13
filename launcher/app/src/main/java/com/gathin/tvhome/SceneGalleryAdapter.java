package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** TV-native selectable list with real still frames from the live renderer.
 * Lazy bounded 192x108 previews. No timer, animation, asset downloads or separate renderer per row.
 */
final class SceneGalleryAdapter extends ArrayAdapter<CharSequence> {
    private static final int W=192,H=108;
    private final String[] ids;
    private final Bitmap[] images;
    private final boolean[] attempted;
    private final int selected;
    private LiveWeatherView preview;
    SceneGalleryAdapter(Context context,CharSequence[] labels,String[] ids,int selected){
        super(context,android.R.layout.simple_list_item_1,labels);
        this.ids=ids.clone();images=new Bitmap[ids.length];attempted=new boolean[ids.length];this.selected=selected;
    }
    private Bitmap thumbnail(int i){
        if(ids[i]==null||attempted[i])return images[i];
        attempted[i]=true;
        try{
            if(preview==null)preview=new LiveWeatherView(getContext());
            preview.prepareThumbnail(ids[i]);
            preview.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
            preview.layout(0,0,W,H);
            Bitmap bmp=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
            preview.draw(new Canvas(bmp));
            images[i]=bmp;
        }catch(RuntimeException|OutOfMemoryError ignored){
            // A missing thumbnail must never make the scene unselectable.
        }
        return images[i];
    }
    private int dp(int value){return Math.round(value*getContext().getResources().getDisplayMetrics().density);}
    @Override public View getView(int position,View convertView,ViewGroup parent){
        LinearLayout row;
        if(convertView instanceof LinearLayout)row=(LinearLayout)convertView;
        else{
            row=new LinearLayout(getContext());row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(16),dp(6),dp(16),dp(6));
            row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            ImageView image=new ImageView(getContext());
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            row.addView(image,new LinearLayout.LayoutParams(dp(112),dp(63)));
            TextView label=new TextView(getContext());label.setTextSize(16);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMarginStart(dp(14));row.addView(label,lp);
        }
        ImageView image=(ImageView)row.getChildAt(0);
        TextView label=(TextView)row.getChildAt(1);
        Bitmap bmp=thumbnail(position);
        image.setImageBitmap(bmp);image.setVisibility(bmp==null?View.GONE:View.VISIBLE);
        label.setText(position==selected?"✓ "+getItem(position):getItem(position));
        return row;
    }
}
