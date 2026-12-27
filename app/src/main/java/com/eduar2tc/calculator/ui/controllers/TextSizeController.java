package com.eduar2tc.calculator.ui.controllers;

import android.content.res.Resources;
import android.graphics.Paint;
import android.text.Editable;
import android.util.TypedValue;
import android.widget.EditText;

public class TextSizeController {
    private static final float MAX_TEXT_SIZE_SP = 64f;
    private static final float MIN_TEXT_SIZE_SP = 40f;

    private final EditText editText;
    private final Resources resources;
    private final Paint measurePaint = new Paint();

    public TextSizeController(EditText editText) {
        this.editText = editText;
        this.resources = editText.getResources();
    }

    /**
     * Computes the exact pixel text size that {@link #adjustTextSize} will assign to {@code text}.
     */
    public float measureTargetTextSizePx(CharSequence text) {
        float maxSizePx = spToPx(MAX_TEXT_SIZE_SP);
        int maxWidth = editText.getWidth() - editText.getPaddingLeft() - editText.getPaddingRight();
        if (maxWidth <= 0 || text == null || text.length() == 0) {
            return maxSizePx;
        }

        float minSizePx = spToPx(MIN_TEXT_SIZE_SP);
        measurePaint.set(editText.getPaint());
        measurePaint.setTextSize(maxSizePx);

        float textWidth = measurePaint.measureText(text.toString());
        return (textWidth > maxWidth && textWidth > 0f)
                ? Math.max(minSizePx, maxSizePx * (maxWidth / textWidth))
                : maxSizePx;
    }

    public void adjustTextSize(Editable editable) {
        if (editText.getWidth() <= 0 || editable == null) return;

        float targetSize = measureTargetTextSizePx(editable);
        if (Math.abs(editText.getTextSize() - targetSize) > 0.5f) {
            editText.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetSize);
        }
    }

    public void resetToDefault() {
        editText.setTextSize(TypedValue.COMPLEX_UNIT_SP, MAX_TEXT_SIZE_SP);
    }

    private float spToPx(float sp) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                sp,
                resources.getDisplayMetrics()
        );
    }
}
