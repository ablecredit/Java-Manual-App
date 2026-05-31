package com.ablecredit.manualjavaclient.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.data.repository.LoanCaseRepository;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.ablecredit.manualjavaclient.ui.main.MainActivity;

public class ProfileFragment extends Fragment {

    private SdkConfigRepository sdkConfigRepository;
    private AbleCreditRepository ableCreditRepository;
    private LoanCaseRepository loanCaseRepository;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sdkConfigRepository = new SdkConfigRepository(requireContext());
        ableCreditRepository = new AbleCreditRepository(requireActivity().getApplication());
        loanCaseRepository = new LoanCaseRepository(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvUserId = view.findViewById(R.id.tv_user_id);
        TextView tvBaseUrl = view.findViewById(R.id.tv_base_url);
        TextView tvTenantId = view.findViewById(R.id.tv_tenant_id);
        Button btnLogout = view.findViewById(R.id.btn_logout);

        tvUserId.setText(sdkConfigRepository.getSavedUserId());
        tvBaseUrl.setText(sdkConfigRepository.getSavedBaseUrl());
        tvTenantId.setText(sdkConfigRepository.getSavedTenantId());

        btnLogout.setOnClickListener(v -> performLogout());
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
