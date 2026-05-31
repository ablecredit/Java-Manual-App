package com.ablecredit.manualjavaclient.ui.main.dialog;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.model.UserSdkConfiguration;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public final class SdkConfigurationDialog {

    public interface OnInitializeRequested {
        void onInitialize(
                @NonNull String apiKey,
                @NonNull String tenantId,
                @NonNull String userId,
                @NonNull String baseUrl,
                @NonNull String branchId,
                @NonNull String selectionId,
                @NonNull Runnable dismissOnSuccess
        );
    }

    private SdkConfigurationDialog() {
    }

    public static void show(
            @NonNull AppCompatActivity activity,
            @NonNull SdkConfigRepository sdkConfigRepository,
            @NonNull OnInitializeRequested listener
    ) {
        show(activity, sdkConfigRepository, null, listener);
    }

    public static void show(
            @NonNull AppCompatActivity activity,
            @NonNull SdkConfigRepository sdkConfigRepository,
            Runnable onImportRequested,
            @NonNull OnInitializeRequested listener
    ) {
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_sdk_configuration, null);

        MaterialButton createNewButton = dialogView.findViewById(R.id.btn_create_new_configuration);
        MaterialButton importButton = dialogView.findViewById(R.id.btn_import_configuration);
        MaterialAutoCompleteTextView actEnv = dialogView.findViewById(R.id.act_environment_preset);
        TextInputEditText etApiKey = dialogView.findViewById(R.id.et_api_key);
        TextInputEditText etTenantId = dialogView.findViewById(R.id.et_tenant_id);
        TextInputEditText etUserId = dialogView.findViewById(R.id.et_user_id);
        TextInputEditText etBaseUrl = dialogView.findViewById(R.id.et_base_url);
        TextInputEditText etBranchId = dialogView.findViewById(R.id.et_branch_id);

        etUserId.setText(SdkConfigRepository.DEFAULT_USER_ID);

        final List<String> selectionIds = new ArrayList<>();
        final List<String> selectionLabels = new ArrayList<>();

        Runnable rebuildOptions = () -> {
            selectionIds.clear();
            selectionLabels.clear();
            for (UserSdkConfiguration u : sdkConfigRepository.loadUserConfigurations()) {
                selectionIds.add(u.id);
                selectionLabels.add(u.displayName);
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    activity, android.R.layout.simple_list_item_1, selectionLabels);
            actEnv.setAdapter(adapter);
        };

        rebuildOptions.run();

        final String[] currentSelectionId = {normalizeSavedSelectionId(sdkConfigRepository)};

        final String[] baselineApi = new String[1];
        final String[] baselineTenant = new String[1];
        final String[] baselineUserId = new String[1];
        final String[] baselineBaseUrl = new String[1];
        final String[] baselineBranchId = new String[1];

        final boolean[] suppressFieldWatchers = {true};

        Runnable captureBaseline = () -> {
            baselineApi[0] = textOf(etApiKey);
            baselineTenant[0] = textOf(etTenantId);
            baselineUserId[0] = textOf(etUserId);
            baselineBaseUrl[0] = textOf(etBaseUrl);
            baselineBranchId[0] = textOf(etBranchId);
        };

        Runnable loadFieldsForSelection = () -> {
            suppressFieldWatchers[0] = true;
            if (currentSelectionId[0].startsWith("user:")) {
                UserSdkConfiguration cfg = sdkConfigRepository.findUserConfiguration(currentSelectionId[0]);
                etApiKey.setText(cfg != null ? cfg.apiKey : "");
                etTenantId.setText(cfg != null ? cfg.tenantId : "");
                etBaseUrl.setText(cfg != null ? cfg.baseUrl : "");
                etUserId.setText(cfg != null ? cfg.userId : SdkConfigRepository.DEFAULT_USER_ID);
                etBranchId.setText(cfg != null ? cfg.branchId : "");
            } else {
                etApiKey.setText("");
                etTenantId.setText("");
                etBaseUrl.setText("");
                etUserId.setText(SdkConfigRepository.DEFAULT_USER_ID);
                etBranchId.setText("");
            }
            suppressFieldWatchers[0] = false;
            captureBaseline.run();
        };

        int initialIndex = selectionIds.indexOf(currentSelectionId[0]);
        if (initialIndex >= 0 && initialIndex < selectionLabels.size()) {
            actEnv.setText(selectionLabels.get(initialIndex), false);
        }
        loadFieldsForSelection.run();

        actEnv.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= selectionIds.size()) return;
            currentSelectionId[0] = selectionIds.get(position);
            loadFieldsForSelection.run();
        });

        TextWatcher fieldWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {}
        };
        etApiKey.addTextChangedListener(fieldWatcher);
        etTenantId.addTextChangedListener(fieldWatcher);
        etUserId.addTextChangedListener(fieldWatcher);
        etBaseUrl.addTextChangedListener(fieldWatcher);
        etBranchId.addTextChangedListener(fieldWatcher);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setView(dialogView)
                .setPositiveButton(R.string.sdk_config_initialize, null)
                .setNegativeButton(android.R.string.cancel, (d, which) -> d.dismiss());

        AlertDialog dialog = builder.create();
        dialog.setCanceledOnTouchOutside(true);

        createNewButton.setOnClickListener(v -> promptNewConfigurationName(activity, name -> {
            if (name.trim().isEmpty()) {
                Toast.makeText(activity, "Enter a name", Toast.LENGTH_SHORT).show();
                return;
            }
            UserSdkConfiguration created = sdkConfigRepository.addUserConfiguration(
                    name.trim(), "", "", "", textOf(etUserId).trim());
            rebuildOptions.run();
            currentSelectionId[0] = created.id;
            int idx = selectionIds.indexOf(created.id);
            if (idx >= 0) actEnv.setText(selectionLabels.get(idx), false);
            loadFieldsForSelection.run();
        }));

        if (importButton != null && onImportRequested != null) {
            importButton.setOnClickListener(v -> {
                dialog.dismiss();
                onImportRequested.run();
            });
        }

        dialog.setOnShowListener(d -> {
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setText(R.string.sdk_config_initialize);
            positive.setOnClickListener(v -> {
                String apiKey = textOf(etApiKey).trim();
                String tenantId = textOf(etTenantId).trim();
                String userId = textOf(etUserId).trim();
                String baseUrl = textOf(etBaseUrl).trim();
                String branchId = textOf(etBranchId).trim();

                if (apiKey.isEmpty() || tenantId.isEmpty() || userId.isEmpty() || baseUrl.isEmpty()) {
                    Toast.makeText(activity, "API key, tenant ID, user ID, and base URL are required", Toast.LENGTH_LONG).show();
                    return;
                }
                if (!currentSelectionId[0].startsWith("user:")) {
                    Toast.makeText(activity, "Create/select a configuration first", Toast.LENGTH_LONG).show();
                    return;
                }

                boolean dirty = !apiKey.equals(baselineApi[0])
                        || !tenantId.equals(baselineTenant[0])
                        || !userId.equals(baselineUserId[0])
                        || !baseUrl.equals(baselineBaseUrl[0])
                        || !branchId.equals(baselineBranchId[0]);

                if (!dirty) {
                    listener.onInitialize(apiKey, tenantId, userId, baseUrl, branchId, currentSelectionId[0], () -> {
                        sdkConfigRepository.setLastSelectionId(currentSelectionId[0]);
                        dialog.dismiss();
                    });
                    return;
                }

                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                        .setTitle(R.string.sdk_config_unsaved_title)
                        .setMessage(R.string.sdk_config_unsaved_message)
                        .setPositiveButton(R.string.sdk_config_save_and_initialize, (d2, w) -> {
                            persistCurrentSelection(sdkConfigRepository, currentSelectionId[0], apiKey, tenantId, userId, baseUrl, branchId);
                            listener.onInitialize(apiKey, tenantId, userId, baseUrl, branchId, currentSelectionId[0], () -> {
                                sdkConfigRepository.setLastSelectionId(currentSelectionId[0]);
                                dialog.dismiss();
                            });
                        })
                        .setNeutralButton(R.string.sdk_config_initialize_without_save, (d2, w) ->
                                listener.onInitialize(apiKey, tenantId, userId, baseUrl, branchId, currentSelectionId[0], () -> {
                                    sdkConfigRepository.setLastSelectionId(currentSelectionId[0]);
                                    dialog.dismiss();
                                }))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            });
        });

        dialog.show();
    }

    @NonNull
    private static String normalizeSavedSelectionId(@NonNull SdkConfigRepository repo) {
        String saved = repo.getSavedConfigTag();
        if (saved.startsWith("user:") && repo.findUserConfiguration(saved) != null) return saved;
        List<UserSdkConfiguration> users = repo.loadUserConfigurations();
        return users.isEmpty() ? "" : users.get(0).id;
    }

    private static void persistCurrentSelection(
            @NonNull SdkConfigRepository repo,
            @NonNull String selectionId,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String userId,
            @NonNull String baseUrl,
            @NonNull String branchId
    ) {
        if (selectionId.startsWith("user:")) {
            UserSdkConfiguration existing = repo.findUserConfiguration(selectionId);
            String name = existing != null ? existing.displayName : "Custom";
            repo.updateUserConfiguration(new UserSdkConfiguration(selectionId, name, apiKey, tenantId, baseUrl, userId, branchId));
        }
    }

    @NonNull
    private static String textOf(TextInputEditText et) {
        Editable e = et.getText();
        return e != null ? e.toString() : "";
    }

    private static void promptNewConfigurationName(
            @NonNull AppCompatActivity activity,
            @NonNull OnNameChosen onNameChosen
    ) {
        View nameView = LayoutInflater.from(activity).inflate(R.layout.dialog_new_config_name, null);
        TextInputEditText et = nameView.findViewById(R.id.et_new_config_name);

        new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setTitle(R.string.sdk_config_new_config_title)
                .setView(nameView)
                .setPositiveButton(android.R.string.ok, (d, w) ->
                        onNameChosen.onName(et != null && et.getText() != null ? et.getText().toString() : ""))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface OnNameChosen {
        void onName(@NonNull String name);
    }
}
