package com.ablecredit.manualjavaclient.ui.main.dialog;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.sdk.model.AbleCreditFlowStep;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FlowStepAdapter extends RecyclerView.Adapter<FlowStepAdapter.StepViewHolder> {

    public interface DragStartListener {
        void onStartDrag(RecyclerView.ViewHolder holder);
    }

    public interface OnStepsChangedListener {
        void onStepsChanged();
    }

    private static class Row {
        AbleCreditFlowStep step;
        boolean checked;

        Row(AbleCreditFlowStep step, boolean checked) {
            this.step = step;
            this.checked = checked;
        }
    }

    private final List<Row> rows;
    private final DragStartListener dragStartListener;
    private OnStepsChangedListener onStepsChangedListener;

    public FlowStepAdapter(
            @NonNull List<android.util.Pair<AbleCreditFlowStep, Boolean>> initial,
            @NonNull DragStartListener dragStartListener
    ) {
        this.rows = new ArrayList<>();
        for (android.util.Pair<AbleCreditFlowStep, Boolean> pair : initial) {
            rows.add(new Row(pair.first, Boolean.TRUE.equals(pair.second)));
        }
        this.dragStartListener = dragStartListener;
    }

    public void setOnStepsChangedListener(OnStepsChangedListener listener) {
        this.onStepsChangedListener = listener;
    }

    @NonNull
    public List<AbleCreditFlowStep> selectedStepsInOrder() {
        List<AbleCreditFlowStep> result = new ArrayList<>();
        for (Row row : rows) {
            if (row.checked) result.add(row.step);
        }
        return result;
    }

    @NonNull
    public List<android.util.Pair<AbleCreditFlowStep, Boolean>> allRowsInOrder() {
        List<android.util.Pair<AbleCreditFlowStep, Boolean>> result = new ArrayList<>();
        for (Row row : rows) {
            result.add(new android.util.Pair<>(row.step, row.checked));
        }
        return result;
    }

    public void moveItem(int from, int to) {
        if (from < to) {
            for (int i = from; i < to; i++) Collections.swap(rows, i, i + 1);
        } else {
            for (int i = from; i > to; i--) Collections.swap(rows, i, i - 1);
        }
        notifyItemMoved(from, to);
        if (onStepsChangedListener != null) onStepsChangedListener.onStepsChanged();
    }

    @NonNull
    @Override
    public StepViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_flow_step, parent, false);
        return new StepViewHolder(view);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onBindViewHolder(@NonNull StepViewHolder holder, int position) {
        Row row = rows.get(holder.getAdapterPosition() != RecyclerView.NO_POSITION
                ? holder.getAdapterPosition() : position);
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setText(labelForStep(row.step));
        holder.checkBox.setChecked(row.checked);
        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                rows.get(pos).checked = isChecked;
                if (onStepsChangedListener != null) onStepsChangedListener.onStepsChanged();
            }
        });
        holder.dragHandle.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                dragStartListener.onStartDrag(holder);
            }
            return false;
        });
    }

    public static class StepViewHolder extends RecyclerView.ViewHolder {
        final MaterialCheckBox checkBox;
        final ImageView dragHandle;

        StepViewHolder(View view) {
            super(view);
            checkBox = view.findViewById(R.id.cb_step);
            dragHandle = view.findViewById(R.id.iv_drag_handle);
        }
    }

    public static String labelForStep(@NonNull AbleCreditFlowStep step) {
        switch (step) {
            case CREATE_LOAN_CASE: return "Create loan case";
            case RECORD_AUDIO: return "Record audio";
            case CAPTURE_BUSINESS_PHOTOS: return "Capture business photos";
            case CAPTURE_FAMILY_PHOTOS: return "Capture family photos";
            case CAPTURE_COLLATERAL_PHOTOS: return "Capture collateral photos";
            case GENERATE_REPORT: return "Generate report";
            default: return step.name();
        }
    }

    @NonNull
    public static List<android.util.Pair<AbleCreditFlowStep, Boolean>> rowsFor(
            @NonNull List<AbleCreditFlowStep> enabled
    ) {
        List<android.util.Pair<AbleCreditFlowStep, Boolean>> result = new ArrayList<>();
        Set<AbleCreditFlowStep> enabledSet = new HashSet<>(enabled);
        for (AbleCreditFlowStep step : enabled) {
            result.add(new android.util.Pair<>(step, true));
        }
        for (AbleCreditFlowStep step : AbleCreditFlowStep.values()) {
            if (!enabledSet.contains(step)) {
                result.add(new android.util.Pair<>(step, false));
            }
        }
        return result;
    }

    @NonNull
    public ItemTouchHelper buildTouchHelper() {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0
        ) {
            @Override
            public boolean isLongPressDragEnabled() {
                return false;
            }

            @Override
            public boolean onMove(
                    @NonNull RecyclerView recyclerView,
                    @NonNull RecyclerView.ViewHolder viewHolder,
                    @NonNull RecyclerView.ViewHolder target
            ) {
                moveItem(viewHolder.getAdapterPosition(), target.getAdapterPosition());
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }
        };
        return new ItemTouchHelper(callback);
    }
}
