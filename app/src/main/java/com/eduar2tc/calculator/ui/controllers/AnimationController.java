package com.eduar2tc.calculator.ui.controllers;

import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;

/**
 * Runs GPU-only result commit animations (translation, alpha and scale) without calling
 * {@code setTextSize()} per frame, and supports immediate completion when the user types rapidly.
 */
public class AnimationController {
    private static final float MAX_SCALE = 1.6f;
    private static final long EDIT_TEXT_DURATION_MS = 130L;
    private static final long RESULT_DURATION_MS = 170L;

    private final EditText editText;
    private final TextView textViewResult;
    private boolean isAnimating = false;
    private String pendingResult = null;
    private Runnable onAnimationComplete;

    public AnimationController(EditText editText, TextView textViewResult) {
        this.editText = editText;
        this.textViewResult = textViewResult;
    }

    public boolean isAnimating() {
        return isAnimating;
    }

    public void setOnAnimationComplete(Runnable callback) {
        this.onAnimationComplete = callback;
    }

    public void performResultAnimation(String committedResult) {
        if (isAnimating) {
            completeImmediately();
        }

        isAnimating = true;
        pendingResult = committedResult;

        textViewResult.setText(committedResult);
        textViewResult.setAlpha(1f);
        textViewResult.setTranslationY(0f);
        textViewResult.setScaleX(1f);
        textViewResult.setScaleY(1f);
        textViewResult.setPivotX(Math.max(0f, textViewResult.getWidth() - textViewResult.getPaddingRight()));
        textViewResult.setPivotY(textViewResult.getHeight() * 0.5f);

        editText.setAlpha(1f);
        editText.setTranslationY(0f);

        int[] editLoc = new int[2];
        int[] resultLoc = new int[2];
        editText.getLocationInWindow(editLoc);
        textViewResult.getLocationInWindow(resultLoc);
        float resultTextSize = Math.max(1f, textViewResult.getTextSize());
        float targetScale = Math.min(MAX_SCALE, Math.max(1f, editText.getTextSize() / resultTextSize));
        float distance = editLoc[1] - resultLoc[1];

        editText.animate()
                .alpha(0f)
                .translationYBy(40f)
                .setDuration(EDIT_TEXT_DURATION_MS)
                .setInterpolator(new AccelerateInterpolator(1.3f))
                .withLayer()
                .start();

        textViewResult.animate()
                .translationY(distance)
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(RESULT_DURATION_MS)
                .setInterpolator(new DecelerateInterpolator(1.4f))
                .withLayer()
                .withEndAction(() -> finishAnimation(committedResult))
                .start();
    }

    /**
     * Commits any in-flight animation synchronously so fast subsequent keypad taps never feel dropped.
     */
    public void completeImmediately() {
        if (!isAnimating) return;
        String resultToCommit = pendingResult;
        cancelAnimations();
        if (resultToCommit != null) {
            finishAnimation(resultToCommit);
        }
    }

    private void finishAnimation(String committedResult) {
        pendingResult = null;
        isAnimating = false;

        editText.setAlpha(1f);
        editText.setTranslationY(0f);
        editText.setText(committedResult);
        editText.setSelection(editText.getText().length());

        textViewResult.setText("");
        textViewResult.setAlpha(1f);
        textViewResult.setTranslationY(0f);
        textViewResult.setScaleX(1f);
        textViewResult.setScaleY(1f);

        if (onAnimationComplete != null) {
            onAnimationComplete.run();
        }
    }

    public void cancelAnimations() {
        editText.animate().cancel();
        textViewResult.animate().cancel();
        isAnimating = false;
        pendingResult = null;
    }
}
