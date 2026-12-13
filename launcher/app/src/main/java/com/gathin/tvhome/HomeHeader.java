package com.gathin.tvhome;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;

/** Gives the labels their natural width where possible, and shares any shortage between them. */
public final class HomeHeader extends LinearLayout {
    private boolean fitLabels;

    public HomeHeader(Context context, AttributeSet attributes) {
        super(context, attributes);
    }

    void fitLabels() {
        fitLabels = true;
        requestLayout();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (!fitLabels || MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED) {
            super.onMeasure(widthSpec, heightSpec);
            return;
        }

        super.onMeasure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), heightSpec);
        int shortage = getMeasuredWidth() - MeasureSpec.getSize(widthSpec);
        if (shortage <= 0) {
            super.onMeasure(widthSpec, heightSpec);
            return;
        }

        int minimum = Math.round(40 * getResources().getDisplayMetrics().density);
        int shrinkable = 0;
        for (int i = 0; i < getChildCount(); i++) shrinkable += labelAllowance(getChildAt(i), minimum);

        // Temporarily supply narrower widths for this measure pass. Layout uses the measured widths.
        int[] adjusted = new int[getChildCount()];
        for (int i = 0; i < getChildCount(); i++) {
            View button = getChildAt(i);
            int allowance = labelAllowance(button, minimum);
            if (allowance == 0) continue;
            int reduction = Math.min(allowance, Math.round(shortage * (allowance / (float) shrinkable)));
            adjusted[i] = button.getMeasuredWidth() - reduction;
            button.getLayoutParams().width = adjusted[i];
            shortage -= reduction;
            shrinkable -= allowance;
        }
        try {
            super.onMeasure(widthSpec, heightSpec);
        } finally {
            for (int i = 0; i < adjusted.length; i++) {
                if (adjusted[i] > 0) getChildAt(i).getLayoutParams().width = LayoutParams.WRAP_CONTENT;
            }
        }
    }

    private static int labelAllowance(View button, int minimum) {
        if (button.getVisibility() == GONE || button.getId() == R.id.btnWeather
                || button.getLayoutParams().width != LayoutParams.WRAP_CONTENT) return 0;
        return Math.max(0, button.getMeasuredWidth() - minimum);
    }
}
