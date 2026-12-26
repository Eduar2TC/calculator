package com.eduar2tc.calculator.ui.dialogs;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDialog;
import androidx.core.content.ContextCompat;
import androidx.core.text.HtmlCompat;

import com.eduar2tc.calculator.R;
import com.eduar2tc.calculator.ui.activities.SettingsActivity;
import com.eduar2tc.calculator.utils.SharePrefs;

import java.util.List;

public final class CustomDialog {

    private CustomDialog() {}

    public static boolean handleMenuItemSelection(MenuItem item, Context context) {
        int id = item.getItemId();
        if (id == R.id.theme_item) {
            showThemeDialog(context);
            return true;
        } else if (id == R.id.about_item) {
            showPrivacyPolicyDialog(context);
            return true;
        } else if (id == R.id.settings) {
            context.startActivity(new Intent(context, SettingsActivity.class));
            return true;
        }
        return false;
    }

    private static void showThemeDialog(Context context) {
        Dialog dialog = new AppCompatDialog(context, R.style.DialogTheme);
        dialog.setTitle(R.string.theme_dialog_title);

        SharePrefs sharePrefs = SharePrefs.getInstance(context);
        int marginTopPx = dpToPx(context, 12);
        int paddingStartPx = dpToPx(context, 12);
        int containerPaddingPx = dpToPx(context, 16);
        int tintColor = ContextCompat.getColor(context, R.color.edit_text_color);

        RadioGroup radioGroup = new RadioGroup(context);
        RadioButton lightRb = createThemeRadioButton(context, R.string.theme_dialog_light, tintColor, marginTopPx, paddingStartPx);
        RadioButton darkRb = createThemeRadioButton(context, R.string.theme_dialog_dark, tintColor, marginTopPx, paddingStartPx);
        RadioButton defaultRb = createThemeRadioButton(context, R.string.theme_dialog_default, tintColor, marginTopPx, paddingStartPx);

        radioGroup.addView(lightRb);
        radioGroup.addView(darkRb);
        radioGroup.addView(defaultRb);

        String savedTheme = sharePrefs.getTheme();
        if (SharePrefs.THEME_DARK.equals(savedTheme)) {
            darkRb.setChecked(true);
        } else if (SharePrefs.THEME_LIGHT.equals(savedTheme)) {
            lightRb.setChecked(true);
        } else {
            defaultRb.setChecked(true);
        }

        LinearLayout buttonsRow = new LinearLayout(context);
        buttonsRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonsRow.setGravity(Gravity.END);
        buttonsRow.setPadding(0, marginTopPx, 0, 0);

        Button cancelButton = createDialogButton(context, R.string.theme_dialog_cancel, v -> dialog.dismiss());
        Button acceptButton = createDialogButton(context, R.string.about_dialog_accept, v -> {
            int selectedId = radioGroup.getCheckedRadioButtonId();
            String selectedTheme = SharePrefs.THEME_SYSTEM;
            if (selectedId == lightRb.getId()) {
                selectedTheme = SharePrefs.THEME_LIGHT;
            } else if (selectedId == darkRb.getId()) {
                selectedTheme = SharePrefs.THEME_DARK;
            }

            if (!selectedTheme.equals(savedTheme)) {
                sharePrefs.setTheme(selectedTheme);
                sharePrefs.applySavedTheme();
            }
            dialog.dismiss();
        });

        buttonsRow.addView(cancelButton);
        buttonsRow.addView(acceptButton);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(containerPaddingPx, containerPaddingPx, containerPaddingPx, containerPaddingPx / 2);
        root.addView(radioGroup);
        root.addView(buttonsRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        dialog.setContentView(root);
        applyDialogWindowBackground(context, dialog);
        dialog.show();
    }

    private static void showPrivacyPolicyDialog(Context context) {
        Dialog dialog = new AppCompatDialog(context, R.style.DialogTheme);
        dialog.setTitle(R.string.privacy_policy_dialog_title);

        int paddingPx = dpToPx(context, 16);
        int verticalGapPx = dpToPx(context, 8);

        TextView content = new TextView(context);
        content.setText(HtmlCompat.fromHtml(
                context.getString(R.string.privacy_policy_html),
                HtmlCompat.FROM_HTML_MODE_COMPACT
        ));
        content.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        content.setTextColor(ContextCompat.getColor(context, R.color.edit_text_color));
        content.setPadding(0, verticalGapPx, 0, verticalGapPx);

        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(content);

        LinearLayout bottomSection = new LinearLayout(context);
        bottomSection.setOrientation(LinearLayout.HORIZONTAL);
        bottomSection.setGravity(Gravity.END);
        bottomSection.setPadding(0, verticalGapPx, 0, 0);

        Button contactButton = createDialogButton(context, R.string.privacy_policy_dialog_contact,
                v -> launchSupportEmail(context));
        Button acceptButton = createDialogButton(context, R.string.privacy_policy_dialog_accept,
                v -> dialog.dismiss());

        bottomSection.addView(contactButton);
        bottomSection.addView(acceptButton);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(paddingPx, paddingPx / 2, paddingPx, paddingPx / 2);
        container.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ));
        container.addView(bottomSection, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        dialog.setContentView(container);
        applyDialogWindowBackground(context, dialog);
        dialog.show();
    }

    private static void launchSupportEmail(Context context) {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:eduar2tc@gmail.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.privacy_policy_dialog_email_subject));
        emailIntent.putExtra(Intent.EXTRA_TEXT, context.getString(R.string.privacy_policy_dialog_email_body));

        PackageManager packageManager = context.getPackageManager();
        List<ResolveInfo> activities = packageManager.queryIntentActivities(emailIntent, 0);
        if (!activities.isEmpty()) {
            try {
                context.startActivity(emailIntent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(context, R.string.privacy_policy_app_not_found, Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(context, R.string.privacy_policy_app_not_found, Toast.LENGTH_SHORT).show();
        }
    }

    private static RadioButton createThemeRadioButton(Context context, int textResId, int tintColor,
                                                      int marginTopPx, int paddingStartPx) {
        RadioButton rb = new RadioButton(context);
        rb.setId(View.generateViewId());
        rb.setText(textResId);
        rb.setTextColor(tintColor);
        rb.setButtonTintList(ColorStateList.valueOf(tintColor));
        rb.setPadding(paddingStartPx, 0, 0, 0);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, marginTopPx, 0, 0);
        rb.setLayoutParams(params);
        return rb;
    }

    private static Button createDialogButton(Context context, int textResId, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setBackgroundColor(Color.TRANSPARENT);
        button.setTextColor(ContextCompat.getColor(context, R.color.settings_accent_color));
        button.setText(textResId);
        button.setOnClickListener(listener);
        return button;
    }

    private static void applyDialogWindowBackground(Context context, Dialog dialog) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(ContextCompat.getDrawable(context, R.drawable.bg_dialog));
        }
    }

    private static int dpToPx(Context context, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                context.getResources().getDisplayMetrics()
        );
    }
}
