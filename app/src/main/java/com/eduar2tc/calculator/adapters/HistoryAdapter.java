package com.eduar2tc.calculator.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.eduar2tc.calculator.R;
import com.eduar2tc.calculator.models.Calculation;
import com.eduar2tc.calculator.models.HistoryUiItem;

import java.util.Objects;

/**
 * Asynchronous {@link ListAdapter} for calculation history, offloading diff computation from
 * the main thread and notifying listeners when a user taps a past calculation.
 */
public class HistoryAdapter extends ListAdapter<HistoryUiItem, RecyclerView.ViewHolder> {
    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_ROW = 1;

    public interface OnCalculationClickListener {
        void onCalculationClick(@NonNull Calculation calculation);
    }

    private static final DiffUtil.ItemCallback<HistoryUiItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<HistoryUiItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull HistoryUiItem oldItem, @NonNull HistoryUiItem newItem) {
                    if (oldItem.isHeader() != newItem.isHeader()) return false;
                    if (oldItem.isHeader()) {
                        return Objects.equals(oldItem.getHeaderTitle(), newItem.getHeaderTitle());
                    }
                    Calculation oc = oldItem.getCalculation();
                    Calculation nc = newItem.getCalculation();
                    return oc.getTimestamp() == nc.getTimestamp()
                            && Objects.equals(oc.getExpression(), nc.getExpression());
                }

                @Override
                public boolean areContentsTheSame(@NonNull HistoryUiItem oldItem, @NonNull HistoryUiItem newItem) {
                    if (oldItem.isHeader()) {
                        return Objects.equals(oldItem.getHeaderTitle(), newItem.getHeaderTitle());
                    }
                    Calculation oc = oldItem.getCalculation();
                    Calculation nc = newItem.getCalculation();
                    return oc.getTimestamp() == nc.getTimestamp()
                            && Objects.equals(oc.getExpression(), nc.getExpression())
                            && Objects.equals(oc.getResult(), nc.getResult());
                }
            };

    @Nullable
    private OnCalculationClickListener clickListener;

    public HistoryAdapter() {
        super(DIFF_CALLBACK);
    }

    public void setOnCalculationClickListener(@Nullable OnCalculationClickListener listener) {
        this.clickListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).isHeader() ? VIEW_TYPE_HEADER : VIEW_TYPE_ROW;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_HEADER) {
            View view = inflater.inflate(R.layout.item_section_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.history_item, parent, false);
            return new RowViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        HistoryUiItem uiItem = getItem(position);
        if (uiItem.isHeader()) {
            ((HeaderViewHolder) holder).title.setText(uiItem.getHeaderTitle());
        } else {
            Calculation calculation = uiItem.getCalculation();
            RowViewHolder vh = (RowViewHolder) holder;
            vh.expression.setText(calculation.getExpression());
            vh.result.setText(calculation.getResult());
            vh.itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onCalculationClick(calculation);
                }
            });
        }
    }

    public static class RowViewHolder extends RecyclerView.ViewHolder {
        final TextView expression;
        final TextView result;

        public RowViewHolder(@NonNull View itemView) {
            super(itemView);
            expression = itemView.findViewById(R.id.expression);
            result = itemView.findViewById(R.id.result);
        }
    }

    public static class HeaderViewHolder extends RecyclerView.ViewHolder {
        final TextView title;

        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.sectionHeaderText);
        }
    }
}
