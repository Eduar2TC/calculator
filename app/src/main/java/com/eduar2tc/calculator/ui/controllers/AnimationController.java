package com.eduar2tc.calculator.ui.controllers;
import android.animation.ValueAnimator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.TextView;

public class AnimationController {
    private final EditText editText;
    private final TextView textViewResult;
    private boolean isAnimating = false;
    private Runnable onAnimationComplete;

    public AnimationController(EditText editText, TextView textViewResult) {
        this.editText = editText;
        this.textViewResult = textViewResult;
    }

    public boolean isAnimating() { return isAnimating; }

    public void setOnAnimationComplete(Runnable callback) {
        this.onAnimationComplete = callback;
    }

    public void performResultAnimation() {
        if (isAnimating) return;

        editText.animate().cancel();
        textViewResult.animate().cancel();

        editText.setAlpha(1f);
        editText.setTranslationY(0f);
        textViewResult.setAlpha(0f);
        textViewResult.setTranslationY(0f);
        // Resetear tamaño por si quedó de una animación anterior
        textViewResult.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 40f);

        isAnimating = true;

        float distance = editText.getY() - textViewResult.getY();
        long duration = 260;

        // 1. Fade-out + slide del editText (sin cambios)
        editText.animate()
                .alpha(0f)
                .translationYBy(50f)
                .setDuration(200)
                .setInterpolator(new AccelerateInterpolator(1.5f))
                .start();

        // 2. Traslación + fade-in del resultado
        textViewResult.animate()
                .translationY(distance)
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator(1.2f))
                .start();

        // 3. Crecimiento de fuente: 40sp → 64sp sincronizado con la traslación
        ValueAnimator fontAnimator = ValueAnimator.ofFloat(40f, 64f);
        fontAnimator.setDuration(duration);
        fontAnimator.setInterpolator(new DecelerateInterpolator(1.2f));
        fontAnimator.addUpdateListener(anim -> {
            float sp = (float) anim.getAnimatedValue();
            textViewResult.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, sp);
        });
        fontAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                resetAfterAnimation();
            }
        });
        fontAnimator.start();
    }

    private void resetAfterAnimation() {
        editText.post(() -> {
            editText.animate().cancel();
            textViewResult.animate().cancel();

            editText.setText(textViewResult.getText());
            editText.setAlpha(1f);
            editText.setTranslationY(0f);
            editText.setSelection(editText.getText().length());

            // Restaurar textViewResult a su estado original
            textViewResult.setText("");
            textViewResult.setAlpha(1f);
            textViewResult.setTranslationY(0f);
            textViewResult.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 40f);

            isAnimating = false;
            if (onAnimationComplete != null) {
                onAnimationComplete.run();
            }
        });
    }

    public void cancelAnimations() {
        editText.animate().cancel();
        textViewResult.animate().cancel();
        isAnimating = false;
    }
}