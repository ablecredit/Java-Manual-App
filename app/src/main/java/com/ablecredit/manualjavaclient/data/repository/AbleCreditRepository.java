package com.ablecredit.manualjavaclient.data.repository;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ablecredit.manualjavaclient.data.repository.WrapperSettingsRepository;
import com.ablecredit.sdk.manager.AbleCredit;
import com.ablecredit.sdk.model.AbleCreditFileStatus;
import com.ablecredit.sdk.model.AbleCreditFileUploadListener;
import com.ablecredit.sdk.model.AbleCreditFlowConfig;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;

import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;

public class AbleCreditRepository {

    private final Application application;
    private final WrapperSettingsRepository wrapperSettings;

    public AbleCreditRepository(@NonNull Application application) {
        this.application = application;
        this.wrapperSettings = new WrapperSettingsRepository(application);
    }

    private void wrapperUploadToast(Context context, String message) {
        if (message == null) return;
        if (!wrapperSettings.isWrapperToastsEnabled()) return;
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show();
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

    public void getLoanById(
            @NonNull String applicationId,
            @NonNull Function1<AbleCreditResult<AbleCreditLoanResponse>, Unit> onResult
    ) {
        AbleCredit.getLoanById(application, applicationId, onResult);
    }

    public void getLoanByReference(
            @NonNull String loanReference,
            @NonNull Function1<AbleCreditResult<AbleCreditLoanResponse>, Unit> onResult
    ) {
        AbleCredit.getLoanByReference(application, loanReference, onResult);
    }

    public void fetchLoanDetails(
            @NonNull String loanReference,
            @NonNull Function1<AbleCreditResult<AbleCreditLoanResponse>, Unit> onResult
    ) {
        AbleCredit.getLoanByReference(application, loanReference, onResult);
    }

    public void recordAudio(@NonNull Context context, @NonNull String loanApplicationId) {
        AbleCredit.recordAudio(context, loanApplicationId, new AbleCreditFileUploadListener() {
            @Override
            public void onStatusChanged(@NonNull String uniqueId, @NonNull AbleCreditFileStatus status, String message) {
                if (status == AbleCreditFileStatus.FAILED) {
                    wrapperUploadToast(context, message);
                }
            }
        });
    }

    public void captureBusinessPhotos(@NonNull Context context, @NonNull String loanApplicationId) {
        AbleCredit.captureBusinessPhotos(context, loanApplicationId, photoUploadListener(context));
    }

    public void captureCollateralPhotos(@NonNull Context context, @NonNull String loanApplicationId) {
        AbleCredit.captureCollateralPhotos(context, loanApplicationId, photoUploadListener(context));
    }

    public void captureFamilyPhotos(@NonNull Context context, @NonNull String loanApplicationId) {
        AbleCredit.captureFamilyPhotos(context, loanApplicationId, photoUploadListener(context));
    }

    private AbleCreditFileUploadListener photoUploadListener(Context context) {
        return (uniqueId, status, message) -> {
            if (status == AbleCreditFileStatus.FAILED) {
                wrapperUploadToast(context, message);
            }
        };
    }

    public void startLoanFlow(@NonNull Context context, @NonNull AbleCreditFlowConfig config) {
        AbleCredit.startLoanFlow(context, config);
    }

    public void requestReportGeneration(
            @NonNull String loanApplicationId,
            @NonNull Function1<AbleCreditResult<Unit>, Unit> onResult
    ) {
        AbleCredit.requestReportGeneration(application, loanApplicationId, onResult);
    }
}
