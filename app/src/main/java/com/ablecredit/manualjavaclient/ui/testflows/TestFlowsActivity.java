package com.ablecredit.manualjavaclient.ui.testflows;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.sdk.manager.AbleCredit;
import com.ablecredit.sdk.model.AbleCreditDockedButton;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class TestFlowsActivity extends AppCompatActivity {

    private TextInputEditText loanReferenceInput;

    public static Intent createIntent(@NonNull Context context) {
        return new Intent(context, TestFlowsActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test_flows);

        loanReferenceInput = findViewById(R.id.et_loan_reference);
        findViewById(R.id.btn_back).setOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());

        wireDirect();
        wireVisibilityTest();
        new FlowBuilderController(
                this,
                findViewById(R.id.flow_builder_container),
                findViewById(R.id.btn_flow_builder_add_step),
                findViewById(R.id.btn_flow_builder_run),
                this::loanRef,
                this::generateReport
        ).init();
    }

    private void wireDirect() {
        btn(R.id.btn_direct_audio, () -> AbleCredit.recordAudio(this, loanRef()));
        btn(R.id.btn_direct_business, () -> AbleCredit.captureBusinessPhotos(this, loanRef()));
        btn(R.id.btn_direct_collateral, () -> AbleCredit.captureCollateralPhotos(this, loanRef()));
        btn(R.id.btn_direct_family, () -> AbleCredit.captureFamilyPhotos(this, loanRef()));
    }

    private void wireVisibilityTest() {
        btn(R.id.btn_hidden_docked_button, () ->
                AbleCredit.recordAudio(this, loanRef(), null,
                        new AbleCreditDockedButton(
                                "This button should not be visible",
                                false,
                                ctx -> {
                                    Toast.makeText(ctx, "Should never happen", Toast.LENGTH_SHORT).show();
                                    return kotlin.Unit.INSTANCE;
                                })));
    }

    private String loanRef() {
        CharSequence text = loanReferenceInput.getText();
        return text != null ? text.toString().trim() : "";
    }

    private void btn(int id, Runnable action) {
        findViewById(id).setOnClickListener(v -> action.run());
    }

    void generateReport(Context ctx, String loanReference) {
        if (loanReference.isEmpty()) {
            Toast.makeText(ctx, "Enter a loan reference first", Toast.LENGTH_SHORT).show();
            return;
        }
        AbleCredit.requestReportGeneration(ctx, loanReference, result -> {
            if (result instanceof AbleCreditResult.Success) {
                Toast.makeText(ctx, "Report requested successfully", Toast.LENGTH_SHORT).show();
            } else if (result instanceof AbleCreditResult.Failure) {
                Toast.makeText(ctx, "Report failed: " + ((AbleCreditResult.Failure) result).getMessage(), Toast.LENGTH_LONG).show();
            }
            return kotlin.Unit.INSTANCE;
        });
    }

    // ─── FlowStep enum ───────────────────────────────────────────────────────

    enum FlowStep {
        AUDIO("Record audio", MockClientScreenActivity.STEP_AUDIO),
        BUSINESS("Business photos", MockClientScreenActivity.STEP_BUSINESS_PHOTOS),
        COLLATERAL("Collateral photos", MockClientScreenActivity.STEP_COLLATERAL_PHOTOS),
        FAMILY("Family photos", MockClientScreenActivity.STEP_FAMILY_PHOTOS),
        GENERATE_REPORT("Generate report", MockClientScreenActivity.STEP_GENERATE_REPORT);

        final String label;
        final String sdkKey;

        FlowStep(String label, String sdkKey) {
            this.label = label;
            this.sdkKey = sdkKey;
        }
    }

    // ─── TransitionType enum ─────────────────────────────────────────────────

    enum TransitionType {
        DIRECT("Direct to SDK step", "Docked button opens the next SDK screen immediately"),
        CLIENT_SCREEN("Via client screen", "Docked button opens a mock client screen first, then continues to the next SDK step");

        final String label;
        final String description;

        TransitionType(String label, String description) {
            this.label = label;
            this.description = description;
        }
    }

    // ─── StepNode ────────────────────────────────────────────────────────────

    static class StepNode {
        FlowStep step;
        TransitionType transition = TransitionType.DIRECT;

        StepNode(FlowStep step) { this.step = step; }
    }

    // ─── FlowBuilderController ───────────────────────────────────────────────

    interface GenerateReportFn {
        void generate(Context ctx, String loanRef);
    }

    interface LoanRefFn {
        String get();
    }

    interface OnPickStep { void pick(FlowStep step); }
    interface OnPickTransition { void pick(TransitionType type); }

    class FlowBuilderController {
        private final AppCompatActivity activity;
        private final LinearLayout container;
        private final MaterialButton addStepBtn;
        private final MaterialButton runBtn;
        private final LoanRefFn loanRefFn;
        private final GenerateReportFn generateReportFn;
        private final List<StepNode> nodes = new ArrayList<>();

        FlowBuilderController(
                AppCompatActivity activity,
                LinearLayout container,
                MaterialButton addStepBtn,
                MaterialButton runBtn,
                LoanRefFn loanRefFn,
                GenerateReportFn generateReportFn
        ) {
            this.activity = activity;
            this.container = container;
            this.addStepBtn = addStepBtn;
            this.runBtn = runBtn;
            this.loanRefFn = loanRefFn;
            this.generateReportFn = generateReportFn;
            nodes.add(new StepNode(FlowStep.AUDIO));
            nodes.add(new StepNode(FlowStep.BUSINESS));
        }

        void init() {
            addStepBtn.setOnClickListener(v ->
                    showStepPicker(null, step -> { nodes.add(new StepNode(step)); render(); }));
            runBtn.setOnClickListener(v -> runFlow());
            render();
        }

        private void render() {
            container.removeAllViews();
            for (int i = 0; i < nodes.size(); i++) {
                container.addView(buildStepRow(nodes.get(i), i));
                if (i < nodes.size() - 1) {
                    container.addView(buildConnector(nodes.get(i)));
                }
            }
        }

        private LinearLayout buildStepRow(StepNode node, int index) {
            float dp = activity.getResources().getDisplayMetrics().density;
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int vpad = (int) (6 * dp);
            row.setPadding(0, vpad, 0, vpad);

            MaterialButton stepBtn = new MaterialButton(activity, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            stepBtn.setText(node.step.label);
            stepBtn.setTextColor(ContextCompat.getColor(activity, R.color.black));
            stepBtn.setStrokeColor(ContextCompat.getColorStateList(activity, R.color.black));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, (int) (40 * dp), 1f);
            stepBtn.setLayoutParams(params);
            stepBtn.setInsetTop(0);
            stepBtn.setInsetBottom(0);
            stepBtn.setOnClickListener(v ->
                    showStepPicker(node.step, picked -> { node.step = picked; render(); }));
            row.addView(stepBtn);

            TextView removeBtn = new TextView(activity);
            removeBtn.setText("✕");
            removeBtn.setTextSize(16f);
            removeBtn.setTextColor(ContextCompat.getColor(activity, R.color.gray_400));
            removeBtn.setGravity(Gravity.CENTER);
            int hpad = (int) (12 * dp);
            removeBtn.setPadding(hpad, 0, hpad / 2, 0);
            removeBtn.setOnClickListener(v -> {
                if (nodes.size() > 1) {
                    nodes.remove(index);
                    render();
                } else {
                    Toast.makeText(activity, "At least one step required", Toast.LENGTH_SHORT).show();
                }
            });
            row.addView(removeBtn);
            return row;
        }

        private TextView buildConnector(StepNode node) {
            float dp = activity.getResources().getDisplayMetrics().density;
            TextView tv = new TextView(activity);
            applyConnectorStyle(tv, node.transition, dp);
            tv.setOnClickListener(v ->
                    showTransitionPicker(node.transition, picked -> {
                        node.transition = picked;
                        applyConnectorStyle(tv, node.transition, dp);
                    }));
            return tv;
        }

        private void applyConnectorStyle(TextView tv, TransitionType type, float dp) {
            int hpad = (int) (8 * dp);
            int vpad = (int) (6 * dp);
            tv.setPadding(hpad, vpad, hpad, vpad);
            if (type == TransitionType.DIRECT) {
                tv.setText("↓  Direct  ↓  (tap to change)");
                tv.setTextColor(ContextCompat.getColor(activity, R.color.gray_600));
                tv.setTypeface(null, Typeface.NORMAL);
                tv.setTextSize(12f);
                tv.setBackground(null);
            } else {
                tv.setText("↓  [Client screen]  ↓  (tap to change)");
                tv.setTextColor(ContextCompat.getColor(activity, R.color.black));
                tv.setTypeface(null, Typeface.BOLD);
                tv.setTextSize(12f);
                tv.setBackground(ContextCompat.getDrawable(activity, R.drawable.bg_client_screen_badge));
            }
        }

        private void showStepPicker(@Nullable FlowStep current, OnPickStep onPick) {
            BottomSheetDialog sheet = new BottomSheetDialog(activity);
            float dp = activity.getResources().getDisplayMetrics().density;
            LinearLayout content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            int hpad = 0; int vpad = (int) (8 * dp);
            content.setPadding(hpad, vpad, hpad, (int) (24 * dp));

            TextView title = new TextView(activity);
            title.setText("Choose SDK step");
            title.setTextSize(16f);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(ContextCompat.getColor(activity, R.color.black));
            int th = (int) (20 * dp); int tv2 = (int) (12 * dp);
            title.setPadding(th, tv2, th, tv2);
            content.addView(title);

            for (FlowStep step : FlowStep.values()) {
                content.addView(buildSheetRow(step.label, null, step == current, dp,
                        () -> { sheet.dismiss(); onPick.pick(step); }));
            }
            sheet.setContentView(content);
            sheet.show();
        }

        private void showTransitionPicker(TransitionType current, OnPickTransition onPick) {
            BottomSheetDialog sheet = new BottomSheetDialog(activity);
            float dp = activity.getResources().getDisplayMetrics().density;
            LinearLayout content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(0, (int) (8 * dp), 0, (int) (24 * dp));

            TextView title = new TextView(activity);
            title.setText("Choose transition type");
            title.setTextSize(16f);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(ContextCompat.getColor(activity, R.color.black));
            int th = (int) (20 * dp); int tv2 = (int) (12 * dp);
            title.setPadding(th, tv2, th, tv2);
            content.addView(title);

            for (TransitionType type : TransitionType.values()) {
                content.addView(buildSheetRow(type.label, type.description, type == current, dp,
                        () -> { sheet.dismiss(); onPick.pick(type); }));
            }
            sheet.setContentView(content);
            sheet.show();
        }

        private LinearLayout buildSheetRow(String label, @Nullable String sublabel,
                boolean selected, float dp, Runnable onClick) {
            int hpad = (int) (20 * dp);
            int vpad = (int) (14 * dp);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(hpad, vpad, hpad, vpad);
            row.setClickable(true);
            row.setFocusable(true);
            android.util.TypedValue tv = new android.util.TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
            row.setBackground(ContextCompat.getDrawable(activity, tv.resourceId));
            row.setOnClickListener(v -> onClick.run());

            LinearLayout textCol = new LinearLayout(activity);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            textCol.setLayoutParams(colParams);

            TextView labelView = new TextView(activity);
            labelView.setText(label);
            labelView.setTextSize(14f);
            labelView.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            labelView.setTextColor(ContextCompat.getColor(activity, R.color.black));
            textCol.addView(labelView);

            if (sublabel != null) {
                TextView subView = new TextView(activity);
                subView.setText(sublabel);
                subView.setTextSize(12f);
                subView.setTextColor(ContextCompat.getColor(activity, R.color.gray_600));
                textCol.addView(subView);
            }
            row.addView(textCol);

            if (selected) {
                TextView check = new TextView(activity);
                check.setText("✓");
                check.setTextSize(16f);
                check.setTypeface(null, Typeface.BOLD);
                check.setTextColor(ContextCompat.getColor(activity, R.color.black));
                check.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(check);
            }
            return row;
        }

        private void runFlow() {
            if (nodes.isEmpty()) {
                Toast.makeText(activity, "Add at least one step", Toast.LENGTH_SHORT).show();
                return;
            }
            String ref = loanRefFn.get();
            AbleCreditDockedButton[] chainedDockedButton = {null};

            for (int i = nodes.size() - 1; i >= 0; i--) {
                StepNode node = nodes.get(i);
                AbleCreditDockedButton nextDockedButton = chainedDockedButton[0];

                if (i < nodes.size() - 1) {
                    StepNode nextNode = nodes.get(i + 1);
                    if (node.transition == TransitionType.DIRECT) {
                        chainedDockedButton[0] = new AbleCreditDockedButton(
                                nextNode.step.label + " →",
                                true,
                                ctx -> { launchStep(ctx, nextNode, ref, nextDockedButton); return kotlin.Unit.INSTANCE; }
                        );
                    } else {
                        chainedDockedButton[0] = new AbleCreditDockedButton(
                                "Next: client review →",
                                true,
                                ctx -> {
                                    ctx.startActivity(MockClientScreenActivity.createIntent(
                                            ctx,
                                            ref,
                                            "Client screen between \"" + node.step.label + "\" and \"" + nextNode.step.label + "\".",
                                            nextNode.step.sdkKey,
                                            nextDockedButton
                                    ));
                                    return kotlin.Unit.INSTANCE;
                                }
                        );
                    }
                } else {
                    chainedDockedButton[0] = null;
                }
            }

            launchStep(activity, nodes.get(0), ref, chainedDockedButton[0]);
        }

        private void launchStep(Context ctx, StepNode node, String ref,
                @Nullable AbleCreditDockedButton dockedButton) {
            switch (node.step) {
                case AUDIO:
                    AbleCredit.recordAudio(ctx, ref, null, dockedButton);
                    break;
                case BUSINESS:
                    AbleCredit.captureBusinessPhotos(ctx, ref, null, dockedButton);
                    break;
                case COLLATERAL:
                    AbleCredit.captureCollateralPhotos(ctx, ref, null, dockedButton);
                    break;
                case FAMILY:
                    AbleCredit.captureFamilyPhotos(ctx, ref, null, dockedButton);
                    break;
                case GENERATE_REPORT:
                    generateReportFn.generate(ctx, ref);
                    break;
            }
        }
    }
}
