package com.ablecredit.manualjavaclient.data.repository;

import android.app.Application;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ablecredit.sdk.manager.AbleCredit;
import com.ablecredit.sdk.model.AbleCreditFileStatus;
import com.ablecredit.sdk.model.AbleCreditFileUploadListener;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;

import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;

public class AbleCreditRepository {

    private final Application application;

    public AbleCreditRepository(@NonNull Application application) {
        this.application = application;
    }

    @NonNull
    public AbleCreditResult<Boolean> configure(
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String userId,
            @NonNull String baseUrl
    ) {
        return AbleCredit.configure(application, apiKey, tenantId, userId, baseUrl);
    }

    @NonNull
    public AbleCreditResult<Boolean> configure(
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String userId,
            @NonNull String baseUrl,
            @Nullable String branchId
    ) {
        return AbleCredit.configure(application, apiKey, tenantId, userId, baseUrl, branchId);
    }

    public void clearSdkData() {
        AbleCredit.clearSdkData(result -> Unit.INSTANCE);
    }

    public void createNewLoanCase(
            @NonNull Map<String, Object> payload,
            @NonNull Function1<AbleCreditResult<AbleCreditLoanResponse>, Unit> onResult
    ) {
        AbleCredit.createNewLoanCase(application, payload, onResult);
    }

    public void fetchLoanDetails(
            @NonNull String loanReference,
            @NonNull Function1<AbleCreditResult<AbleCreditLoanResponse>, Unit> onResult
    ) {
        AbleCredit.fetchLoanDetails(application, loanReference, onResult);
    }

    public void viewLoanApplications() {
        AbleCredit.viewLoanApplications(application);
    }

    public void recordAudio(@NonNull String loanApplicationId) {
        AbleCredit.recordAudio(application, loanApplicationId, new AbleCreditFileUploadListener() {
            @Override
            public void onStatusChanged(@NonNull String uniqueId, @NonNull AbleCreditFileStatus status, String message) {
                if (status == AbleCreditFileStatus.FAILED && message != null) {
                    Toast.makeText(application, message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    public void captureBusinessPhotos(@NonNull String loanApplicationId) {
        AbleCredit.captureBusinessPhotos(application, loanApplicationId, photoUploadListener());
    }

    public void captureCollateralPhotos(@NonNull String loanApplicationId) {
        AbleCredit.captureCollateralPhotos(application, loanApplicationId, photoUploadListener());
    }

    public void captureFamilyPhotos(@NonNull String loanApplicationId) {
        AbleCredit.captureFamilyPhotos(application, loanApplicationId, photoUploadListener());
    }

    private AbleCreditFileUploadListener photoUploadListener() {
        return (uniqueId, status, message) -> {
            if (status == AbleCreditFileStatus.FAILED && message != null) {
                Toast.makeText(application, message, Toast.LENGTH_SHORT).show();
            }
        };
    }

    public void requestReportGeneration(
            @NonNull String loanApplicationId,
            @NonNull Function1<AbleCreditResult<Unit>, Unit> onResult
    ) {
        AbleCredit.requestReportGeneration(application, loanApplicationId, onResult);
    }
}
