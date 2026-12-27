package com.eduar2tc.calculator.ui.activities;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.eduar2tc.calculator.R;
import com.eduar2tc.calculator.utils.SharePrefs;

public class SettingsActivity extends AppCompatActivity {
    private CardView cardViewHibernation;
    private SwitchCompat switchHibernation;
    private SharePrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = SharePrefs.getInstance(this);
        prefs.applySavedTheme();
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);

        initToolbar();
        applyWindowInsets();
        bindViews();
        setupHibernationToggle();
    }

    private void applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    private void bindViews() {
        cardViewHibernation = findViewById(R.id.section_general_card);
        switchHibernation = findViewById(R.id.hibernation_switch);
    }

    private void setupHibernationToggle() {
        if (switchHibernation == null) return;

        switchHibernation.setChecked(prefs.isHibernationEnabled());
        switchHibernation.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.setHibernation(isChecked)
        );

        if (cardViewHibernation != null) {
            cardViewHibernation.setOnClickListener(v -> switchHibernation.toggle());
        }
    }

    private void initToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.settings);
            getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_arrow_back_24);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
