package com.ablecredit.manualjavaclient.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.data.repository.LoanCaseRepository;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.ablecredit.manualjavaclient.data.repository.WrapperSettingsRepository;
import com.ablecredit.manualjavaclient.ui.flowconfig.FlowConfigActivity;
import com.ablecredit.manualjavaclient.ui.main.MainActivity;
import com.ablecredit.sdk.manager.AbleCredit;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ProfileFragment extends Fragment {

    private SdkConfigRepository sdkConfigRepository;
    private AbleCreditRepository ableCreditRepository;
    private LoanCaseRepository loanCaseRepository;
    private WrapperSettingsRepository wrapperSettingsRepository;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sdkConfigRepository = new SdkConfigRepository(requireContext());
        ableCreditRepository = new AbleCreditRepository(requireActivity().getApplication());
        loanCaseRepository = new LoanCaseRepository(requireContext());
        wrapperSettingsRepository = new WrapperSettingsRepository(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.<TextView>findViewById(R.id.tv_user_id).setText(sdkConfigRepository.getSavedUserId());
        view.<TextView>findViewById(R.id.tv_base_url).setText(sdkConfigRepository.getSavedBaseUrl());
        view.<TextView>findViewById(R.id.tv_tenant_id).setText(sdkConfigRepository.getSavedTenantId());

        view.findViewById(R.id.btn_flow_config).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FlowConfigActivity.class)));
        setupToastSettings(view);
        view.findViewById(R.id.btn_logout).setOnClickListener(v -> performLogout());
    }

    private void setupToastSettings(@NonNull View root) {
        SwitchMaterial sdkSwitch = root.findViewById(R.id.switch_sdk_toasts);
        sdkSwitch.setChecked(AbleCredit.INSTANCE.getSdkToastsEnabled());
        sdkSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AbleCredit.setSdkToastsEnabled(isChecked);
            wrapperSettingsRepository.setSdkToastsEnabled(isChecked);
        });

        SwitchMaterial headerSwitch = root.findViewById(R.id.switch_sdk_header);
        headerSwitch.setChecked(wrapperSettingsRepository.isSdkHeaderEnabled());
        headerSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AbleCredit.setShowSdkHeader(isChecked);
            wrapperSettingsRepository.setSdkHeaderEnabled(isChecked);
        });

        SwitchMaterial wrapperSwitch = root.findViewById(R.id.switch_wrapper_toasts);
        wrapperSwitch.setChecked(wrapperSettingsRepository.isWrapperToastsEnabled());
        wrapperSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                wrapperSettingsRepository.setWrapperToastsEnabled(isChecked));
    }

    private void performLogout() {
        ableCreditRepository.clearSdkData();
        sdkConfigRepository.clearSavedConfiguration();
        loanCaseRepository.clear();
        Toast.makeText(requireContext(), "Logged out", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(requireContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
