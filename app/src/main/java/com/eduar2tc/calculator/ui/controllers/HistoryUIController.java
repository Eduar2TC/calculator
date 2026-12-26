package com.eduar2tc.calculator.ui.controllers;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.eduar2tc.calculator.R;
import com.eduar2tc.calculator.adapters.HistoryAdapter;
import com.eduar2tc.calculator.models.Calculation;
import com.eduar2tc.calculator.models.HistoryUiItem;
import com.eduar2tc.calculator.utils.HistoryUtils;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Binds calculation history items into the top sheet RecyclerView using asynchronous diffing.
 */
public class HistoryUIController {
    private final Context context;
    private final RecyclerView recyclerView;
    private final TextView emptyMessage;
    private final HistoryAdapter adapter;
    private boolean hasHistory = false;

    public HistoryUIController(Context context, RecyclerView recyclerView, TextView emptyMessage) {
        this.context = context;
        this.recyclerView = recyclerView;
        this.emptyMessage = emptyMessage;
        this.adapter = new HistoryAdapter();

        setupRecyclerView();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
        recyclerView.setHasFixedSize(false);
        recyclerView.setNestedScrollingEnabled(true);
        recyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        recyclerView.setItemAnimator(null);
    }

    public void setOnCalculationClickListener(@Nullable HistoryAdapter.OnCalculationClickListener listener) {
        adapter.setOnCalculationClickListener(listener);
    }

    public boolean hasHistory() {
        return hasHistory;
    }

    public void updateHistory(List<Calculation> calculations) {
        if (HistoryUtils.isHistoryEmpty(calculations)) {
            hasHistory = false;
            emptyMessage.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            adapter.submitList(Collections.emptyList());
        } else {
            hasHistory = true;
            emptyMessage.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);

            List<HistoryUiItem> uiItems = HistoryUtils.flattenFromCalculations(
                    calculations,
                    Locale.getDefault(),
                    context.getString(R.string.history_today),
                    context.getString(R.string.history_yesterday)
            );
            adapter.submitList(uiItems);
        }
    }
}
