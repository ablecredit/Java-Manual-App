package com.ablecredit.manualjavaclient.ui.flow;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.ui.main.dialog.FlowConfigDialog;

public class FlowFragment extends Fragment {

    private AbleCreditRepository ableCreditRepository;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ableCreditRepository = new AbleCreditRepository(requireActivity().getApplication());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_flow, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btn_start_loan_flow).setOnClickListener(v -> showFlowConfigDialog());
    }

    private void showFlowConfigDialog() {
        FlowConfigDialog.show((AppCompatActivity) requireActivity(), config ->
                ableCreditRepository.startLoanFlow(requireContext(), config));
    }
}
