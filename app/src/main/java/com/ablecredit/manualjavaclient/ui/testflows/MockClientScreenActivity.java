package com.ablecredit.manualjavaclient.ui.testflows;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.sdk.manager.AbleCredit;
import com.ablecredit.sdk.model.AbleCreditDockedButton;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.button.MaterialButton;

public class MockClientScreenActivity extends AppCompatActivity {

    static final String STEP_BUSINESS_PHOTOS = "business_photos";
    static final String STEP_COLLATERAL_PHOTOS = "collateral_photos";
    static final String STEP_FAMILY_PHOTOS = "family_photos";
    static final String STEP_AUDIO = "audio";
    static final String STEP_GENERATE_REPORT = "generate_report";
    static final String STEP_DONE = "done";

    private static final String EXTRA_LOAN_REFERENCE = "extra_loan_reference";
    private static final String EXTRA_DESCRIPTION = "extra_description";
    private static final String EXTRA_NEXT_SDK_STEP = "extra_next_sdk_step";

    @Nullable
    private static AbleCreditDockedButton pendingNextDockedButton = null;

    static Intent createIntent(
            @NonNull Context context,
            @NonNull String loanReference,
            @NonNull String description,
            @NonNull String nextSdkStep,
            @Nullable AbleCreditDockedButton nextStepDockedButton
    ) {
        pendingNextDockedButton = nextStepDockedButton;
        Intent intent = new Intent(context, MockClientScreenActivity.class);
        intent.putExtra(EXTRA_LOAN_REFERENCE, loanReference);
        intent.putExtra(EXTRA_DESCRIPTION, description);
        intent.putExtra(EXTRA_NEXT_SDK_STEP, nextSdkStep);
        return intent;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mock_client_screen);

        String loanReference = getIntent().getStringExtra(EXTRA_LOAN_REFERENCE);
        if (loanReference == null) loanReference = "";
        String description = getIntent().getStringExtra(EXTRA_DESCRIPTION);
        if (description == null) description = "";
        String nextStep = getIntent().getStringExtra(EXTRA_NEXT_SDK_STEP);
        if (nextStep == null) nextStep = STEP_DONE;

        AbleCreditDockedButton nextDockedButton = pendingNextDockedButton;
        pendingNextDockedButton = null;

        ((TextView) findViewById(R.id.tv_loan_reference)).setText(
                loanReference.isEmpty() ? "(no loan reference)" : loanReference);
        ((TextView) findViewById(R.id.tv_description)).setText(
                description.isEmpty()
                        ? "The client app is doing its own work here before handing back to the SDK."
                        : description);

        MaterialButton continueBtn = findViewById(R.id.btn_continue_to_sdk);
        final String finalLoanRef = loanReference;
        final String finalNextStep = nextStep;
        final AbleCreditDockedButton finalDockedButton = nextDockedButton;

        switch (nextStep) {
            case STEP_DONE:
                continueBtn.setText("Finish");
                continueBtn.setOnClickListener(v -> finish());
                break;
            case STEP_GENERATE_REPORT:
                continueBtn.setText("Generate report");
                continueBtn.setOnClickListener(v -> generateReport(finalLoanRef));
                break;
            default:
                continueBtn.setText("Continue to SDK step →");
                continueBtn.setOnClickListener(v ->
                        launchNextSdkStep(finalLoanRef, finalNextStep, finalDockedButton));
                break;
        }

        findViewById(R.id.btn_back).setOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());
    }

    private void launchNextSdkStep(String loanReference, String step, AbleCreditDockedButton dockedButton) {
        switch (step) {
            case STEP_BUSINESS_PHOTOS:
                AbleCredit.captureBusinessPhotos(this, loanReference, null, dockedButton);
                break;
            case STEP_COLLATERAL_PHOTOS:
                AbleCredit.captureCollateralPhotos(this, loanReference, null, dockedButton);
                break;
            case STEP_FAMILY_PHOTOS:
                AbleCredit.captureFamilyPhotos(this, loanReference, null, dockedButton);
                break;
            case STEP_AUDIO:
                AbleCredit.recordAudio(this, loanReference, null, dockedButton);
                break;
        }
    }

    private void generateReport(String loanReference) {
        if (loanReference.isEmpty()) {
            Toast.makeText(this, "No loan reference — cannot generate report", Toast.LENGTH_SHORT).show();
            return;
        }
        AbleCredit.requestReportGeneration(this, loanReference, result -> {
            if (result instanceof AbleCreditResult.Success) {
                Toast.makeText(this, "Report requested successfully", Toast.LENGTH_SHORT).show();
            } else if (result instanceof AbleCreditResult.Failure) {
                Toast.makeText(this, "Report failed: " + ((AbleCreditResult.Failure) result).getMessage(), Toast.LENGTH_LONG).show();
            }
            return kotlin.Unit.INSTANCE;
        });
    }
}
