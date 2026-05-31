package com.ablecredit.manualjavaclient.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.model.UserSdkConfiguration;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.ablecredit.manualjavaclient.ui.dashboard.DashboardActivity;
import com.ablecredit.manualjavaclient.ui.main.dialog.SdkConfigurationDialog;
import com.ablecredit.manualjavaclient.util.ConfigFileImporter;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.ablecredit.sdk.model.constants.AbleCreditErrorCodes;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private SdkConfigRepository sdkConfigRepository;
    private AbleCreditRepository ableCreditRepository;
    private Button loginButton;
    private View loadingOverlay;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) handleConfigFileImport(uri);
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sdkConfigRepository = new SdkConfigRepository(getApplicationContext());
        ableCreditRepository = new AbleCreditRepository(getApplication());
        loginButton = findViewById(R.id.btn_login);
        loadingOverlay = findViewById(R.id.loading_overlay);

        if (sdkConfigRepository.isSdkInitialized()) {
            restoreSdkSessionAsync();
            return;
        }

        loginButton.setOnClickListener(v -> openConfigurationDialog());
    }

    private void restoreSdkSessionAsync() {
        setLoading(true);
        ioExecutor.execute(() -> {
            boolean restored = tryRestoreSdkSession();
            runOnUiThread(() -> {
                setLoading(false);
                if (restored) {
                    openDashboardAndFinish();
                } else {
                    loginButton.setOnClickListener(v -> openConfigurationDialog());
                }
            });
        });
    }

    private boolean tryRestoreSdkSession() {
        String apiKey = sdkConfigRepository.getSavedApiKey().trim();
        String tenantId = sdkConfigRepository.getSavedTenantId().trim();
        String baseUrl = sdkConfigRepository.getSavedBaseUrl().trim();
        String branchId = sdkConfigRepository.getSavedBranchId().trim();
        String savedUserId = sdkConfigRepository.getSavedUserId().trim();
        String userId = savedUserId;
        if (userId.isEmpty()) {
            String selectionId = sdkConfigRepository.getSavedConfigTag();
            if (selectionId.startsWith("user:")) {
                UserSdkConfiguration cfg = sdkConfigRepository.findUserConfiguration(selectionId);
                userId = cfg != null ? cfg.userId.trim() : "";
            } else {
                userId = "";
            }
        }

        if (apiKey.isEmpty() || tenantId.isEmpty() || baseUrl.isEmpty() || userId.isEmpty()) {
            sdkConfigRepository.clearSavedConfiguration();
            return false;
        }

        AbleCreditResult<Boolean> result = ableCreditRepository.configure(
                apiKey, tenantId, userId, baseUrl, branchId.isEmpty() ? null : branchId);

        if (result instanceof AbleCreditResult.Success) return true;

        if (result instanceof AbleCreditResult.Failure) {
            int code = ((AbleCreditResult.Failure) result).getAbleCreditErrorCode();
            if (code == AbleCreditErrorCodes.SDK_ALREADY_INITIALIZED) return true;
            sdkConfigRepository.clearSavedConfiguration();
            String message = ((AbleCreditResult.Failure) result).getMessage();
            runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
            return false;
        }

        sdkConfigRepository.clearSavedConfiguration();
        return false;
    }

    public void openConfigFilePickerForImport() {
        filePickerLauncher.launch("application/json");
    }

    private void handleConfigFileImport(Uri uri) {
        ioExecutor.execute(() -> {
            ConfigFileImporter.ImportResult result = ConfigFileImporter.importFromUri(this, uri);
            runOnUiThread(() -> {
                if (!result.success) {
                    Toast.makeText(this, "Import failed: " + result.errorMessage, Toast.LENGTH_LONG).show();
                    return;
                }
                int successCount = 0;
                for (UserSdkConfiguration config : result.configurations) {
                    try {
                        sdkConfigRepository.addUserConfiguration(
                                config.displayName, config.apiKey, config.tenantId,
                                config.baseUrl, config.userId, config.branchId);
                        successCount++;
                    } catch (Exception e) {
                        // continue with next
                    }
                }
                int finalSuccessCount = successCount;
                Toast.makeText(this, "Imported " + finalSuccessCount + " configuration(s)", Toast.LENGTH_LONG).show();
                if (finalSuccessCount > 0) openConfigurationDialog();
            });
        });
    }

    private void openConfigurationDialog() {
        SdkConfigurationDialog.show(
                this,
                sdkConfigRepository,
                this::openConfigFilePickerForImport,
                (apiKey, tenantId, userId, baseUrl, branchId, selectionId, dismissOnSuccess) -> {
                    AlertDialog loadingDialog = createInitializingDialog();
                    loadingDialog.show();
                    ioExecutor.execute(() -> {
                        AbleCreditResult<Boolean> result = ableCreditRepository.configure(
                                apiKey, tenantId, userId, baseUrl, branchId.isEmpty() ? null : branchId);
                        runOnUiThread(() -> {
                            if (loadingDialog.isShowing()) loadingDialog.dismiss();
                            if (result instanceof AbleCreditResult.Success) {
                                sdkConfigRepository.saveSuccessfulConfiguration(
                                        apiKey, tenantId, userId, baseUrl, selectionId, branchId);
                                dismissOnSuccess.run();
                                Toast.makeText(this, "Welcome!", Toast.LENGTH_SHORT).show();
                                openDashboardAndFinish();
                            } else if (result instanceof AbleCreditResult.Failure) {
                                String message = ((AbleCreditResult.Failure) result).getMessage();
                                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                            }
                        });
                    });
                }
        );
    }

    private AlertDialog createInitializingDialog() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.sdk_initializing_loader)
                .setCancelable(false)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }

    private void setLoading(boolean loading) {
        if (loadingOverlay != null) loadingOverlay.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loginButton != null) loginButton.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        ioExecutor.shutdownNow();
        super.onDestroy();
    }

    private void openDashboardAndFinish() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
