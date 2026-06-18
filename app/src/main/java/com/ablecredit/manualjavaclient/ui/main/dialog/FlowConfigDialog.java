package com.ablecredit.manualjavaclient.ui.main.dialog;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.SampleLoanCaseData;
import com.ablecredit.manualjavaclient.data.model.LoanCaseItem;
import com.ablecredit.manualjavaclient.data.repository.FlowStepsRepository;
import com.ablecredit.manualjavaclient.data.repository.DropdownItemsRepository;
import com.ablecredit.manualjavaclient.data.repository.LoanCaseRepository;
import com.ablecredit.manualjavaclient.data.repository.WrapperSettingsRepository;
import com.ablecredit.sdk.model.AbleCreditFileStatus;
import com.ablecredit.sdk.model.AbleCreditFlowConfig;
import com.ablecredit.sdk.model.AbleCreditFlowListener;
import com.ablecredit.sdk.model.AbleCreditFlowStep;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class FlowConfigDialog {

    private static final String TAG = "AbleCreditWrapperFlow";

    public interface OnFlowConfigReady {
        void onConfig(@NonNull AbleCreditFlowConfig config);
    }

    private interface OnItemAdded {
        void onItemAdded(@NonNull String item);
    }

    private FlowConfigDialog() {
    }

    public static void show(
            @NonNull AppCompatActivity activity,
            @NonNull OnFlowConfigReady onConfig
    ) {
        show(activity, null, onConfig);
    }

    public static void show(
            @NonNull AppCompatActivity activity,
            @Nullable String existingLoanReference,
            @NonNull OnFlowConfigReady onConfig
    ) {
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_flow_config, null);

        MaterialButtonToggleGroup toggleStartMode = dialogView.findViewById(R.id.toggle_start_mode);
        LinearLayout sectionNewLoan = dialogView.findViewById(R.id.section_new_loan);
        LinearLayout sectionExistingLoan = dialogView.findViewById(R.id.section_existing_loan);
        TextInputEditText etLoanReference = dialogView.findViewById(R.id.et_loan_reference);
        TextInputEditText etExistingLoanRef = dialogView.findViewById(R.id.et_existing_loan_reference);
        MaterialAutoCompleteTextView actProduct = dialogView.findViewById(R.id.act_product);
        MaterialAutoCompleteTextView actBusinessModel = dialogView.findViewById(R.id.act_business_model);
        MaterialButton btnAddProduct = dialogView.findViewById(R.id.btn_add_product);
        MaterialButton btnAddBusinessModel = dialogView.findViewById(R.id.btn_add_business_model);
        TextInputEditText etUserName = dialogView.findViewById(R.id.et_user_name);
        TextInputEditText etBranchName = dialogView.findViewById(R.id.et_branch_name);

        DropdownItemsRepository dropdownRepo = new DropdownItemsRepository(activity);
        List<String> productList = new ArrayList<>(dropdownRepo.getProducts());
        List<String> businessModelList = new ArrayList<>(dropdownRepo.getBusinessModels());

        ArrayAdapter<String> productAdapter = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, productList);
        actProduct.setAdapter(productAdapter);
        if (!productList.isEmpty()) actProduct.setText(productList.get(0), false);

        ArrayAdapter<String> businessAdapter = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, businessModelList);
        actBusinessModel.setAdapter(businessAdapter);
        if (!businessModelList.isEmpty()) actBusinessModel.setText(businessModelList.get(0), false);

        btnAddProduct.setOnClickListener(v ->
                showAddItemDialog(activity, "Add product", "e.g. Home Loan", newItem -> {
                    dropdownRepo.addProduct(newItem);
                    productAdapter.add(newItem);
                    productAdapter.notifyDataSetChanged();
                    actProduct.setText(newItem, false);
                })
        );

        btnAddBusinessModel.setOnClickListener(v ->
                showAddItemDialog(activity, "Add business model", "e.g. Retail", newItem -> {
                    dropdownRepo.addBusinessModel(newItem);
                    businessAdapter.add(newItem);
                    businessAdapter.notifyDataSetChanged();
                    actBusinessModel.setText(newItem, false);
                })
        );

        List<AbleCreditFlowStep> steps = new FlowStepsRepository(activity).getSteps();

        // Pre-fill loan reference with generated value
        String datePart = new SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(new Date());
        String suffix = String.format(Locale.US, "%04d", (int) (System.currentTimeMillis() % 10000));
        etLoanReference.setText("LN-REF-" + datePart + "-" + suffix);

        if (existingLoanReference != null && !existingLoanReference.isEmpty()) {
            etExistingLoanRef.setText(existingLoanReference);
            toggleStartMode.check(R.id.btn_mode_existing_loan);
            sectionNewLoan.setVisibility(View.GONE);
            sectionExistingLoan.setVisibility(View.VISIBLE);
        } else {
            toggleStartMode.check(R.id.btn_mode_new_loan);
        }

        toggleStartMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btn_mode_new_loan) {
                sectionNewLoan.setVisibility(View.VISIBLE);
                sectionExistingLoan.setVisibility(View.GONE);
            } else if (checkedId == R.id.btn_mode_existing_loan) {
                sectionNewLoan.setVisibility(View.GONE);
                sectionExistingLoan.setVisibility(View.VISIBLE);
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setView(dialogView)
                .create();

        MaterialButton btnCancel = dialogView.findViewById(R.id.btn_flow_cancel);
        MaterialButton btnStart = dialogView.findViewById(R.id.btn_flow_start);

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnStart.setOnClickListener(v -> {
            if (steps.isEmpty()) {
                Toast.makeText(activity, "No flow steps configured. Set them in Profile.", Toast.LENGTH_LONG).show();
                return;
            }

            boolean isNewLoan = toggleStartMode.getCheckedButtonId() == R.id.btn_mode_new_loan;

            String loanReferenceForPersist = isNewLoan
                    ? (etLoanReference.getText() != null ? etLoanReference.getText().toString().trim() : "")
                    : "";

            boolean hasCreateLoanCase = steps.contains(AbleCreditFlowStep.CREATE_LOAN_CASE);

            if (isNewLoan && !hasCreateLoanCase) {
                Toast.makeText(activity,
                        "\"Create loan case\" step is disabled in Profile settings. Enable it to run a new-loan flow.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            List<AbleCreditFlowStep> normalizedSteps = normalizeSteps(steps, isNewLoan);

            if (normalizedSteps.isEmpty()) {
                Toast.makeText(activity,
                        "No steps configured for existing-loan flow. Enable at least one step (other than \"Create loan case\") in Profile settings.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            try {
                AbleCreditFlowConfig.Builder builder = new AbleCreditFlowConfig.Builder()
                        .steps(normalizedSteps.toArray(new AbleCreditFlowStep[0]))
                        .listener(buildFlowListener(activity, loanReferenceForPersist));

                AbleCreditFlowConfig config;
                if (isNewLoan) {
                    if (loanReferenceForPersist.isEmpty()) {
                        Toast.makeText(activity, "Enter a loan reference", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String product = actProduct.getText() != null ? actProduct.getText().toString().trim() : "";
                    String businessModel = actBusinessModel.getText() != null ? actBusinessModel.getText().toString().trim() : "";
                    if (product.isEmpty() || businessModel.isEmpty()) {
                        Toast.makeText(activity, "Select product and business model", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String userName = etUserName.getText() != null ? etUserName.getText().toString().trim() : "";
                    String branchName = etBranchName.getText() != null ? etBranchName.getText().toString().trim() : "";
                    java.util.Map<String, Object> payload = SampleLoanCaseData.buildCreateLoanPayload(
                            loanReferenceForPersist, userName, branchName, product, businessModel);
                    config = builder.withNewLoan(payload);
                } else {
                    String existingRef = etExistingLoanRef.getText() != null ? etExistingLoanRef.getText().toString().trim() : "";
                    if (existingRef.isEmpty()) {
                        Toast.makeText(activity, "Enter a loan reference", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    config = builder.withExistingLoan(existingRef);
                }

                dialog.dismiss();
                onConfig.onConfig(config);
            } catch (IllegalArgumentException e) {
                Toast.makeText(activity, e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    private static List<AbleCreditFlowStep> normalizeSteps(
            List<AbleCreditFlowStep> steps, boolean isNewLoan
    ) {
        List<AbleCreditFlowStep> base;
        if (isNewLoan) {
            base = new ArrayList<>();
            base.add(AbleCreditFlowStep.CREATE_LOAN_CASE);
            for (AbleCreditFlowStep s : steps) {
                if (s != AbleCreditFlowStep.CREATE_LOAN_CASE) base.add(s);
            }
        } else {
            base = new ArrayList<>();
            for (AbleCreditFlowStep s : steps) {
                if (s != AbleCreditFlowStep.CREATE_LOAN_CASE) base.add(s);
            }
        }
        // GENERATE_REPORT must always be last when present
        List<AbleCreditFlowStep> withoutReport = new ArrayList<>();
        boolean hasReport = false;
        for (AbleCreditFlowStep s : base) {
            if (s == AbleCreditFlowStep.GENERATE_REPORT) hasReport = true;
            else withoutReport.add(s);
        }
        if (hasReport) withoutReport.add(AbleCreditFlowStep.GENERATE_REPORT);
        return withoutReport;
    }

    @NonNull
    private static AbleCreditFlowListener buildFlowListener(
            @NonNull AppCompatActivity activity,
            @NonNull String loanReference
    ) {
        LoanCaseRepository loanCaseRepository = new LoanCaseRepository(activity.getApplicationContext());
        WrapperSettingsRepository wrapperSettings = new WrapperSettingsRepository(activity.getApplicationContext());

        return new AbleCreditFlowListener() {
            @Override
            public void onLoanCreated(@NonNull String applicationId, @NonNull AbleCreditLoanResponse response) {
                String ref = response.getData() != null
                        && response.getData().getApplication() != null
                        && response.getData().getApplication().getLoan_reference() != null
                        && !response.getData().getApplication().getLoan_reference().isEmpty()
                        ? response.getData().getApplication().getLoan_reference()
                        : loanReference;
                Log.d(TAG, "Loan created SUCCESS | applicationId=" + applicationId + ", loanReference=" + ref);
                loanCaseRepository.saveOrUpdate(new LoanCaseItem(applicationId, ref, System.currentTimeMillis()));
                if (wrapperSettings.isWrapperToastsEnabled()) {
                    flowSnackbar(activity, "Loan case created");
                }
            }

            @Override
            public void onFileStatusChanged(
                    @NonNull AbleCreditFlowStep step,
                    @NonNull String uniqueId,
                    @NonNull AbleCreditFileStatus status,
                    @Nullable String message
            ) {
                logFileStatus(step, uniqueId, status, message);
            }

            @Override
            public void onFlowCompleted(@NonNull String applicationId) {
                Log.d(TAG, "Flow completed | applicationId=" + applicationId);
                loanCaseRepository.saveOrUpdate(new LoanCaseItem(applicationId, loanReference, System.currentTimeMillis()));
                if (wrapperSettings.isWrapperToastsEnabled()) {
                    flowSnackbar(activity, "Flow completed");
                }
            }

            @Override
            public void onFlowFailed(@NonNull AbleCreditFlowStep step, @NonNull AbleCreditResult.Failure error) {
                Log.e(TAG, "Flow FAILED at step=" + step + " | code=" + error.getAbleCreditErrorCode() + ", message=" + error.getMessage());
                if (wrapperSettings.isWrapperToastsEnabled()) {
                    flowSnackbar(activity, error.getMessage());
                }
            }

            @Override
            public void onStepCompleted(@NonNull AbleCreditFlowStep step) {
                Log.d(TAG, "Step completed | step=" + step);
            }
        };
    }

    private static void flowSnackbar(@NonNull AppCompatActivity activity, @Nullable String message) {
        if (message == null) return;
        activity.runOnUiThread(() -> {
            View anchor = activity.findViewById(android.R.id.content);
            if (anchor != null) {
                Snackbar.make(anchor, message, Snackbar.LENGTH_LONG).setTextMaxLines(6).show();
            } else {
                Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void logFileStatus(
            AbleCreditFlowStep step, String uniqueId, AbleCreditFileStatus status, String message
    ) {
        boolean isAudio = step == AbleCreditFlowStep.RECORD_AUDIO;
        String kind = isAudio ? "Audio" : "Photo";
        switch (status) {
            case IN_PROGRESS:
                Log.d(TAG, kind + " " + (isAudio ? "recording started" : "capturing") + " | step=" + step + ", id=" + uniqueId);
                break;
            case UPLOAD_PENDING:
                Log.d(TAG, kind + " " + (isAudio ? "recording completed" : "captured") + " SUCCESS | step=" + step + ", id=" + uniqueId);
                break;
            case UPLOADING:
                Log.d(TAG, kind + " uploading | step=" + step + ", id=" + uniqueId);
                break;
            case UPLOADED:
                Log.d(TAG, kind + " uploaded SUCCESS | step=" + step + ", id=" + uniqueId);
                break;
            case FAILED:
                Log.e(TAG, kind + " FAILED | step=" + step + ", id=" + uniqueId + ", message=" + message);
                break;
            case CANCELLED:
                Log.w(TAG, kind + " cancelled | step=" + step + ", id=" + uniqueId);
                break;
            case CREATED:
                Log.d(TAG, kind + " created | step=" + step + ", id=" + uniqueId);
                break;
        }
    }

    private static void showAddItemDialog(
            @NonNull AppCompatActivity activity,
            @NonNull String title,
            @NonNull String hint,
            @NonNull OnItemAdded callback
    ) {
        View addView = LayoutInflater.from(activity).inflate(R.layout.dialog_add_item, null);
        TextInputLayout tilNewItem = addView.findViewById(R.id.til_new_item);
        TextInputEditText etNewItem = addView.findViewById(R.id.et_new_item);
        tilNewItem.setHint(hint);

        AlertDialog addDialog = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setTitle(title)
                .setView(addView)
                .setPositiveButton("Add", null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        addDialog.setOnShowListener(d -> {
            android.widget.Button positive = addDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String value = etNewItem.getText() != null ? etNewItem.getText().toString().trim() : "";
                if (value.isEmpty()) {
                    tilNewItem.setError("Enter a value");
                    return;
                }
                tilNewItem.setError(null);
                callback.onItemAdded(value);
                addDialog.dismiss();
            });
        });

        addDialog.show();
        if (etNewItem.requestFocus()) {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etNewItem, InputMethodManager.SHOW_IMPLICIT);
        }
    }
}
