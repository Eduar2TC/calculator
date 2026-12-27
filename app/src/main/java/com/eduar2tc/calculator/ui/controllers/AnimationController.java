package com.eduar2tc.calculator.ui.controllers;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;

/**
 * Google-Calculator-style result commit transition using a temporary ghost {@link TextView}
 * mounted in the display container's {@link android.view.ViewOverlay}.
 *
 * <p>Key properties:
 * <ul>
 *   <li>Renders the ghost at the <b>final</b> text size of {@code committedResult} and scales
 *       from preview scale up to {@code 1.0f} (sharp downscale, zero texture blur).</li>
 *   <li>Cross-fades color smoothly from muted preview to primary display text color.</li>
 *   <li>Aligns by vertical center so there is no snap when swapping into {@code editText}.</li>
 *   <li>Lifts the old expression upward and fades it out so both lines never cross.</li>
 *   <li>Leaves {@code textViewResult} untouched and supports {@link #completeImmediately()}.</li>
 * </ul>
 */
public class AnimationController {
    private static final long OLD_EXPRESSION_DURATION_MS = 110L;
    private static final long GHOST_DURATION_MS = 220L;
    private static final float OLD_EXPRESSION_LIFT_DP = 24f;
    private static final float MIN_START_SCALE = 0.25f;

    private final ViewGroup overlayHost;
    private final EditText editText;
    private final TextView textViewResult;
    private final TextSizeController textSizeController;

    private boolean isAnimating = false;
    private String pendingResult = null;
    private TextView ghostView = null;
    private AnimatorSet activeAnimatorSet = null;
    private Runnable onAnimationComplete;

    public AnimationController(ViewGroup overlayHost,
                               EditText editText,
                               TextView textViewResult,
                               TextSizeController textSizeController) {
        this.overlayHost = overlayHost;
        this.editText = editText;
        this.textViewResult = textViewResult;
        this.textSizeController = textSizeController;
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

        if (overlayHost.getWidth() <= 0 || editText.getHeight() <= 0 || textViewResult.getHeight() <= 0) {
            finishAnimation(committedResult);
            return;
        }

        isAnimating = true;
        pendingResult = committedResult;

        int[] hostLoc = new int[2];
        int[] editLoc = new int[2];
        int[] resultLoc = new int[2];
        overlayHost.getLocationInWindow(hostLoc);
        editText.getLocationInWindow(editLoc);
        textViewResult.getLocationInWindow(resultLoc);

        float startSizePx = Math.max(1f, textViewResult.getTextSize());
        float targetSizePx = Math.max(1f, textSizeController.measureTargetTextSizePx(committedResult));
        float startScale = Math.max(MIN_START_SCALE, Math.min(1f, startSizePx / targetSizePx));

        int startColor = textViewResult.getCurrentTextColor();
        int endColor = editText.getCurrentTextColor();

        int ghostWidth = Math.max(1, overlayHost.getWidth() - editText.getPaddingRight());
        int ghostHeight = Math.max(editText.getHeight(), (int) Math.ceil(targetSizePx * 1.35f));

        float startRightX = (resultLoc[0] + textViewResult.getWidth() - textViewResult.getPaddingRight()) - hostLoc[0];
        float endRightX = ghostWidth;

        float startCenterY = (resultLoc[1] + textViewResult.getHeight() * 0.5f) - hostLoc[1];
        float endCenterY = (editLoc[1] + editText.getHeight() * 0.5f) - hostLoc[1];

        float ghostHalfHeight = ghostHeight * 0.5f;
        float startTransX = startRightX - endRightX;
        float startTransY = startCenterY - ghostHalfHeight;
        float endTransY = endCenterY - ghostHalfHeight;

        TextView ghost = createGhostView(committedResult, targetSizePx, startColor, ghostWidth, ghostHeight);
        ghost.setPivotX(ghostWidth);
        ghost.setPivotY(ghostHalfHeight);
        ghost.setTranslationX(startTransX);
        ghost.setTranslationY(startTransY);
        ghost.setScaleX(startScale);
        ghost.setScaleY(startScale);

        // Seamlessly hand off preview pixels to the ghost before starting motion.
        overlayHost.getOverlay().add(ghost);
        ghostView = ghost;
        textViewResult.setText("");
        editText.setCursorVisible(false);

        float liftPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                OLD_EXPRESSION_LIFT_DP,
                overlayHost.getResources().getDisplayMetrics()
        );

        AnimatorSet oldExprAnim = new AnimatorSet();
        oldExprAnim.playTogether(
                ObjectAnimator.ofFloat(editText, View.ALPHA, editText.getAlpha(), 0f),
                ObjectAnimator.ofFloat(editText, View.TRANSLATION_Y, editText.getTranslationY(), -liftPx)
        );
        oldExprAnim.setDuration(OLD_EXPRESSION_DURATION_MS);
        oldExprAnim.setInterpolator(new AccelerateInterpolator(1.2f));

        ValueAnimator colorAnim = ValueAnimator.ofObject(new ArgbEvaluator(), startColor, endColor);
        colorAnim.addUpdateListener(anim -> {
            if (ghostView != null) {
                ghostView.setTextColor((Integer) anim.getAnimatedValue());
            }
        });

        AnimatorSet ghostAnim = new AnimatorSet();
        ghostAnim.playTogether(
                ObjectAnimator.ofFloat(ghost, View.TRANSLATION_X, startTransX, 0f),
                ObjectAnimator.ofFloat(ghost, View.TRANSLATION_Y, startTransY, endTransY),
                ObjectAnimator.ofFloat(ghost, View.SCALE_X, startScale, 1f),
                ObjectAnimator.ofFloat(ghost, View.SCALE_Y, startScale, 1f),
                colorAnim
        );
        ghostAnim.setDuration(GHOST_DURATION_MS);
        ghostAnim.setInterpolator(new FastOutSlowInInterpolator());

        activeAnimatorSet = new AnimatorSet();
        activeAnimatorSet.playTogether(oldExprAnim, ghostAnim);
        activeAnimatorSet.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled) {
                    finishAnimation(committedResult);
                }
            }
        });
        activeAnimatorSet.start();
    }

    private TextView createGhostView(String text, float targetSizePx, int startColor, int width, int height) {
        TextView ghost = new TextView(overlayHost.getContext());
        ghost.setText(text);
        ghost.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetSizePx);
        ghost.setTextColor(startColor);
        ghost.setTypeface(editText.getTypeface());
        ghost.setLetterSpacing(editText.getLetterSpacing());
        ghost.setIncludeFontPadding(editText.getIncludeFontPadding());
        ghost.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        ghost.setSingleLine(true);
        ghost.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        );
        ghost.layout(0, 0, width, height);
        return ghost;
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
        removeGhostView();
        activeAnimatorSet = null;
        pendingResult = null;
        isAnimating = false;

        editText.setAlpha(1f);
        editText.setTranslationY(0f);
        editText.setText(committedResult);
        editText.setSelection(editText.getText().length());
        editText.setCursorVisible(true);

        textViewResult.setText("");

        if (onAnimationComplete != null) {
            onAnimationComplete.run();
        }
    }

    public void cancelAnimations() {
        if (activeAnimatorSet != null) {
            activeAnimatorSet.cancel();
            activeAnimatorSet = null;
        }
        removeGhostView();
        editText.setAlpha(1f);
        editText.setTranslationY(0f);
        editText.setCursorVisible(true);
        isAnimating = false;
        pendingResult = null;
    }

    private void removeGhostView() {
        if (ghostView != null) {
            overlayHost.getOverlay().remove(ghostView);
            ghostView = null;
        }
    }
}
