package com.eduar2tc.calculator.ui.activities;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.TextWatcher;
import android.text.style.ReplacementSpan;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.eduar2tc.calculator.R;
import com.eduar2tc.calculator.ui.controllers.AnimationController;
import com.eduar2tc.calculator.ui.controllers.HistoryUIController;
import com.eduar2tc.calculator.ui.controllers.TextSizeController;
import com.eduar2tc.calculator.ui.dialogs.CustomDialog;
import com.eduar2tc.calculator.ui.widgets.TopSheetContainer;
import com.eduar2tc.calculator.utils.DecimalTextWatcher;
import com.eduar2tc.calculator.utils.InputFormat;
import com.eduar2tc.calculator.utils.PerformOperations;
import com.eduar2tc.calculator.utils.SharePrefs;
import com.eduar2tc.calculator.viewmodel.CalculatorViewModel;
import com.eduar2tc.calculator.viewmodel.HistoryViewModel;
import com.google.android.material.appbar.MaterialToolbar;

public class MainActivity extends AppCompatActivity {

    // UI Components
    private View rootLayout;
    private MaterialToolbar toolbar;
    private TopSheetContainer topSheetContainer;
    private EditText editText;
    private TextView textViewResult;
    private HorizontalScrollView horizontalScrollView;

    // Controllers
    private AnimationController animationController;
    private TextSizeController textSizeController;
    private HistoryUIController historyUIController;

    // ViewModels
    private CalculatorViewModel calculatorViewModel;
    private HistoryViewModel historyViewModel;

    // Prevent feedback loops when updating EditText programmatically
    private boolean suppressWatcher = false;
    private boolean skipNextEvaluation = false;

    // Back button closes the history sheet first when open
    private OnBackPressedCallback closeSheetOnBackCallback;

    // Operator IDs
    private static final int OPERATOR_BACK = R.id.operator0;
    private static final int OPERATOR_CLEAR = R.id.operator1;
    private static final int OPERATOR_PERCENTAGE = R.id.operator2;
    private static final int OPERATOR_DIVISION = R.id.operator3;
    private static final int OPERATOR_MULTIPLICATION = R.id.operator4;
    private static final int OPERATOR_SUBTRACTION = R.id.operator5;
    private static final int OPERATOR_ADDITION = R.id.operator6;
    private static final int OPERATOR_EQUAL = R.id.operator7;
    private static final int OPERATOR_DECIMAL_POINT = R.id.operator8;
    private static final int OPERATOR_PAREN = R.id.operatorParen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharePrefs.getInstance(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupToolbar();
        applyWindowInsets();
        initializeControllers();
        initializeBackNavigation();
        initializeViewModels();
        configureListeners();
        preventLockScreenIfConfigured();
    }

    private void initializeViews() {
        rootLayout = findViewById(R.id.rootLayout);
        toolbar = findViewById(R.id.toolbar);
        topSheetContainer = findViewById(R.id.topSheetContainer);
        editText = findViewById(R.id.editText);
        textViewResult = findViewById(R.id.textViewResult);
        horizontalScrollView = findViewById(R.id.horizontalScrollView);

        editText.requestFocus();
        editText.setShowSoftInputOnFocus(false);
        textViewResult.setShowSoftInputOnFocus(false);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }

        Drawable historyIcon = ContextCompat.getDrawable(this, R.drawable.ic_history_24);
        if (historyIcon != null) {
            historyIcon = historyIcon.mutate();
            historyIcon.setTint(ContextCompat.getColor(this, R.color.overflow_menu_item_text_color));
            toolbar.setNavigationIcon(historyIcon);
        }

        toolbar.setNavigationOnClickListener(v -> topSheetContainer.toggle());
    }

    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );
            return insets;
        });
    }

    private void initializeControllers() {
        textSizeController = new TextSizeController(editText);
        animationController = new AnimationController(
                findViewById(R.id.textViewContainer),
                editText,
                textViewResult,
                textSizeController
        );
    }

    private void initializeBackNavigation() {
        closeSheetOnBackCallback = new OnBackPressedCallback(topSheetContainer.isOpen()) {
            @Override
            public void handleOnBackPressed() {
                topSheetContainer.close();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, closeSheetOnBackCallback);

        topSheetContainer.setOnStateChangeListener(isOpen ->
                closeSheetOnBackCallback.setEnabled(isOpen)
        );
    }

    private void initializeViewModels() {
        calculatorViewModel = new ViewModelProvider(this).get(CalculatorViewModel.class);
        historyViewModel = new ViewModelProvider(this).get(HistoryViewModel.class);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewHistory);
        TextView emptyMessage = findViewById(R.id.emptyHistoryMessage);

        historyUIController = new HistoryUIController(this, recyclerView, emptyMessage);
        historyUIController.setOnCalculationClickListener(calculation -> {
            animationController.completeImmediately();
            skipNextEvaluation = true;
            editText.setText(calculation.getResult());
            editText.setSelection(editText.getText().length());
            textViewResult.setText("");
            topSheetContainer.close();
        });

        historyViewModel.getHistory().observe(this, calculations -> {
            historyUIController.updateHistory(calculations);
            invalidateOptionsMenu();
        });

        calculatorViewModel.getUiState().observe(this, state -> {
            if (animationController.isAnimating()) {
                return;
            }
            if (state.hasError) {
                textViewResult.setText(getString(R.string.error_generic));
            } else {
                textViewResult.setText(state.resultPreview);
            }
        });
    }

    private void configureListeners() {
        editText.addTextChangedListener(new DecimalTextWatcher(editText));
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (suppressWatcher) return;
                textSizeController.adjustTextSize(s);
                applyOperatorSpans(editText);
                if (skipNextEvaluation) {
                    skipNextEvaluation = false;
                    return;
                }
                calculatorViewModel.onExpressionChanged(s.toString());
            }
        });

        initializeButtons();
    }

    private void initializeButtons() {
        int[] btnIds = {
                R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
                R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        };
        int[] operatorIds = {
                R.id.operator0, R.id.operator1, R.id.operator2, R.id.operator3,
                R.id.operator4, R.id.operator5, R.id.operator6, R.id.operator7,
                R.id.operator8, R.id.operatorParen
        };

        for (int id : btnIds) findViewById(id).setOnClickListener(this::onKeypadClick);
        for (int id : operatorIds) findViewById(id).setOnClickListener(this::onKeypadClick);
    }

    private void onKeypadClick(View view) {
        // Commit any in-flight '=' animation synchronously so rapid typing never drops a tap.
        if (animationController.isAnimating()) {
            animationController.completeImmediately();
        }

        int id = view.getId();

        if (id == OPERATOR_BACK) {
            PerformOperations.deleteCharAtCursor(editText);
        } else if (id == OPERATOR_CLEAR) {
            suppressWatcher = true;
            PerformOperations.performClearOperation(editText, textViewResult, horizontalScrollView);
            textSizeController.resetToDefault();
            suppressWatcher = false;
            calculatorViewModel.onClearPressed();
        } else if (id == OPERATOR_PAREN) {
            PerformOperations.insertSmartParenthesis(editText);
        } else if (id == OPERATOR_PERCENTAGE) {
            PerformOperations.insertTextAtCursor(editText, getString(R.string.percent));
        } else if (id == OPERATOR_DECIMAL_POINT) {
            InputFormat.insertDecimalPoint(editText);
        } else if (id == OPERATOR_DIVISION || id == OPERATOR_MULTIPLICATION
                || id == OPERATOR_ADDITION || id == OPERATOR_SUBTRACTION) {
            PerformOperations.insertTextAtCursor(editText, ((Button) view).getText().toString());
        } else if (id == OPERATOR_EQUAL) {
            handleEqualOperation();
        } else if (view instanceof Button) {
            InputFormat.insertDigitIfNumeric(editText, (Button) view);
        }
    }

    private void handleEqualOperation() {
        String expression = editText.getText().toString();
        CalculatorViewModel.EqualOutcome outcome = calculatorViewModel.onEqualPressed(expression);

        if (outcome.status == CalculatorViewModel.EqualOutcome.Status.SUCCESS) {
            skipNextEvaluation = true;
            animationController.performResultAnimation(outcome.result);
            historyViewModel.addCalculation(outcome.expression, outcome.result);
        } else if (outcome.status == CalculatorViewModel.EqualOutcome.Status.ERROR) {
            String message = outcome.errorMessage != null && outcome.errorMessage.contains("cero")
                    ? getString(R.string.error_division_by_zero)
                    : getString(R.string.error_generic);
            textViewResult.setText(message);
        }
    }

    private void showClearHistoryConfirmation() {
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(R.string.clear_history_dialog_title)
                .setMessage(R.string.clear_history_dialog_message)
                .setNegativeButton(R.string.theme_dialog_cancel, null)
                .setPositiveButton(R.string.clear_history_dialog_confirm, (dialog, which) -> {
                    historyViewModel.deleteAll();
                    topSheetContainer.close();
                })
                .show();
    }

    private void applyOperatorSpans(EditText target) {
        Editable editable = target.getText();
        if (editable == null) return;

        OperatorSpan[] oldOperatorSpans = editable.getSpans(0, editable.length(), OperatorSpan.class);
        for (OperatorSpan span : oldOperatorSpans) {
            editable.removeSpan(span);
        }

        int marginPx = getResources().getDimensionPixelSize(R.dimen.operator_span_margin);
        float operatorSizePx = getResources().getDimension(R.dimen.operator_span_text_size);

        for (int i = 0; i < editable.length(); i++) {
            char c = editable.charAt(i);
            if (c == '+' || c == '×' || c == '÷' || c == '%' || c == '(' || c == ')') {
                editable.setSpan(
                        new OperatorSpan(marginPx, operatorSizePx),
                        i,
                        i + 1,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                );
            }
        }
    }

    private void preventLockScreenIfConfigured() {
        if (SharePrefs.getInstance(this).isHibernationEnabled()) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(@NonNull Menu menu) {
        MenuItem clearItem = menu.findItem(R.id.clear_history_item);
        if (clearItem != null && historyUIController != null) {
            clearItem.setVisible(historyUIController.hasHistory());
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            topSheetContainer.toggle();
            return true;
        }
        if (id == R.id.clear_history_item) {
            showClearHistoryConfirmation();
            return true;
        }
        if (CustomDialog.handleMenuItemSelection(item, this)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        preventLockScreenIfConfigured();
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        editText.post(() -> {
            applyOperatorSpans(editText);
            textSizeController.adjustTextSize(editText.getText());
            calculatorViewModel.onExpressionChanged(editText.getText().toString());
            if (closeSheetOnBackCallback != null) {
                closeSheetOnBackCallback.setEnabled(topSheetContainer.isOpen());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (animationController != null) {
            animationController.cancelAnimations();
        }
    }

    static class OperatorSpan extends ReplacementSpan {
        private final int margin;
        private final float textSize;
        private final Paint paint = new Paint();

        OperatorSpan(int margin, float textSize) {
            this.margin = margin;
            this.textSize = textSize;
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end,
                           @Nullable Paint.FontMetricsInt fm) {
            this.paint.set(paint);
            this.paint.setTextSize(textSize);
            return (int) (this.paint.measureText(text, start, end) + margin * 2);
        }

        @Override
        public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end,
                         float x, int top, int y, int bottom, @NonNull Paint paint) {
            this.paint.set(paint);
            this.paint.setTextSize(textSize);

            Paint.FontMetrics fm = this.paint.getFontMetrics();
            float textHeight = fm.descent - fm.ascent;
            float lineHeight = bottom - top;
            float centerY = top + (lineHeight / 2f) + (textHeight / 2f) - fm.descent;

            canvas.drawText(text, start, end, x + margin, centerY, this.paint);
        }
    }
}
