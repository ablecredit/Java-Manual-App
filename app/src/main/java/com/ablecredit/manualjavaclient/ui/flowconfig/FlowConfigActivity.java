package com.ablecredit.manualjavaclient.ui.flowconfig;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.repository.FlowStepsRepository;
import com.ablecredit.manualjavaclient.ui.main.dialog.FlowStepAdapter;
import com.ablecredit.sdk.model.AbleCreditFlowStep;

import java.util.List;

public class FlowConfigActivity extends AppCompatActivity {

    private FlowStepsRepository flowStepsRepository;
    private FlowStepAdapter flowStepAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flow_config);

        flowStepsRepository = new FlowStepsRepository(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        setupFlowSteps();

        findViewById(R.id.btn_save_flow_steps).setOnClickListener(v -> saveFlowSteps());
    }

    private void setupFlowSteps() {
        RecyclerView recycler = findViewById(R.id.rv_flow_steps);
        final ItemTouchHelper[] touchHelperRef = new ItemTouchHelper[1];

        flowStepAdapter = new FlowStepAdapter(
                FlowStepAdapter.rowsFor(flowStepsRepository.getSteps()),
                holder -> { if (touchHelperRef[0] != null) touchHelperRef[0].startDrag(holder); }
        );

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(flowStepAdapter);
        touchHelperRef[0] = flowStepAdapter.buildTouchHelper();
        touchHelperRef[0].attachToRecyclerView(recycler);
    }

    private void saveFlowSteps() {
        List<AbleCreditFlowStep> steps = flowStepAdapter.selectedStepsInOrder();
        if (steps.isEmpty()) {
            Toast.makeText(this, "Select at least one step", Toast.LENGTH_SHORT).show();
            return;
        }
        flowStepsRepository.saveSteps(steps);
        Toast.makeText(this, "Flow steps saved", Toast.LENGTH_SHORT).show();
        finish();
    }
}
