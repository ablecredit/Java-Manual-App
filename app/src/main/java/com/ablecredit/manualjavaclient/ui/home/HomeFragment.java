package com.ablecredit.manualjavaclient.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.SampleLoanCaseData;
import com.ablecredit.manualjavaclient.data.model.LoanCaseItem;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.data.repository.LoanCaseRepository;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.ablecredit.manualjavaclient.ui.main.dialog.CreateLoanDialog;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import kotlin.Unit;

public class HomeFragment extends Fragment {

    private static final String ACTION_AUDIO = "audio";
    private static final String ACTION_BUSINESS_PHOTO = "business_photo";
    private static final String ACTION_COLLATERAL_PHOTO = "collateral_photo";
    private static final String ACTION_FAMILY_PHOTO = "family_photo";
    private static final String ACTION_REPORT = "report";

    private AbleCreditRepository ableCreditRepository;
    private LoanCaseRepository loanCaseRepository;
    private SdkConfigRepository sdkConfigRepository;

    private TextInputEditText fetchLoanReferenceInput;
    private LinearLayout loanCardsContainer;
    private Button createLoanButton;
    private final Set<String> visibleActions = new HashSet<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ableCreditRepository = new AbleCreditRepository(requireActivity().getApplication());
        loanCaseRepository = new LoanCaseRepository(requireContext());
        sdkConfigRepository = new SdkConfigRepository(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fetchLoanReferenceInput = view.findViewById(R.id.et_fetch_loan_reference);
        loanCardsContainer = view.findViewById(R.id.layout_loan_cards);
        createLoanButton = view.findViewById(R.id.btn_create_loan);
        Button fetchButton = view.findViewById(R.id.btn_fetch_loan);

        fetchButton.setOnClickListener(v -> fetchLoanCase());
        createLoanButton.setOnClickListener(v -> showCreateLoanDialog());

        initFilters(view);
        renderLoanCards();
    }

    @Override
    public void onResume() {
        super.onResume();
        renderLoanCards();
    }

    private void initFilters(@NonNull View root) {
        SwitchMaterial switchView = root.findViewById(R.id.switch_filters);
        boolean enabled = sdkConfigRepository.isFiltersEnabled();
        switchView.setChecked(enabled);
        applyFilter(enabled);
        switchView.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sdkConfigRepository.setFiltersEnabled(isChecked);
            applyFilter(isChecked);
            renderLoanCards();
        });
    }

    private void applyFilter(boolean enabled) {
        visibleActions.clear();
        if (enabled) {
            visibleActions.addAll(Arrays.asList(
                    ACTION_AUDIO, ACTION_BUSINESS_PHOTO, ACTION_COLLATERAL_PHOTO,
                    ACTION_FAMILY_PHOTO, ACTION_REPORT
            ));
        }
    }

    private void showCreateLoanDialog() {
        CreateLoanDialog.show(
                (AppCompatActivity) requireActivity(),
                (loanRef, userName, branch, product, businessModel) -> {
                    setCreateLoading(true);
                    ableCreditRepository.createNewLoanCase(
                            SampleLoanCaseData.buildCreateLoanPayload(loanRef, userName, branch, product, businessModel),
                            result -> {
                                requireActivity().runOnUiThread(() -> handleCreateLoanResult(result, loanRef));
                                return Unit.INSTANCE;
                            }
                    );
                }
        );
    }

    private void handleCreateLoanResult(
            @NonNull AbleCreditResult<AbleCreditLoanResponse> result,
            @NonNull String fallbackLoanReference
    ) {
        setCreateLoading(false);
        if (result instanceof AbleCreditResult.Success) {
            AbleCreditLoanResponse response = ((AbleCreditResult.Success<AbleCreditLoanResponse>) result).getData();
            String applicationId = extractApplicationId(response);
            if (applicationId == null || applicationId.isEmpty()) {
                Toast.makeText(requireContext(), "Loan created but application id is unavailable", Toast.LENGTH_LONG).show();
                renderLoanCards();
                return;
            }
            loanCaseRepository.saveOrUpdate(new LoanCaseItem(applicationId, fallbackLoanReference, System.currentTimeMillis()));
            Toast.makeText(requireContext(), "Loan case created", Toast.LENGTH_SHORT).show();
            renderLoanCards();
            return;
        }
        if (result instanceof AbleCreditResult.Failure) {
            String message = ((AbleCreditResult.Failure) result).getMessage();
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }

    private void setCreateLoading(boolean loading) {
        if (createLoanButton != null) {
            createLoanButton.setEnabled(!loading);
            createLoanButton.setText(loading ? "Creating..." : "+ New loan");
        }
    }

    private void renderLoanCards() {
        if (loanCardsContainer == null) return;
        loanCardsContainer.removeAllViews();
        List<LoanCaseItem> loans = loanCaseRepository.getAll();
        if (loans.isEmpty()) {
            TextView emptyState = new TextView(requireContext());
            emptyState.setText("No loan cases yet. Tap \"+ New loan\" to create one.");
            emptyState.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_600));
            emptyState.setTextSize(14f);
            loanCardsContainer.addView(emptyState);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (LoanCaseItem loan : loans) {
            View cardView = inflater.inflate(R.layout.item_loan_case_card, loanCardsContainer, false);
            bindCard(cardView, loan);
            loanCardsContainer.addView(cardView);
        }
    }

    private void bindCard(@NonNull View cardView, @NonNull LoanCaseItem loanCaseItem) {
        TextView title = cardView.findViewById(R.id.tv_loan_reference);
        TextView subTitle = cardView.findViewById(R.id.tv_loan_meta);
        ChipGroup actionChipGroup = cardView.findViewById(R.id.chip_group_card_actions);
        ImageButton moreButton = cardView.findViewById(R.id.btn_more_actions);
        ProgressBar reportProgress = cardView.findViewById(R.id.progress_report);

        title.setText(loanCaseItem.loanReference.isEmpty()
                ? "Loan Reference: not available"
                : loanCaseItem.loanReference);
        String createdTime = DateFormat.getDateTimeInstance().format(loanCaseItem.createdAt);
        subTitle.setText(loanCaseItem.applicationId + "  ·  " + createdTime);

        actionChipGroup.removeAllViews();
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_AUDIO, "Audio", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_BUSINESS_PHOTO, "Business", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_COLLATERAL_PHOTO, "Collateral", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_FAMILY_PHOTO, "Family", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_REPORT, "Report", reportProgress);

        moreButton.setOnClickListener(v -> showActionMenu(v, loanCaseItem, reportProgress));
    }

    private void maybeAddActionChip(
            @NonNull ChipGroup group,
            @NonNull LoanCaseItem loanCaseItem,
            @NonNull String actionId,
            @NonNull String label,
            @NonNull ProgressBar reportProgress
    ) {
        if (!visibleActions.contains(actionId)) return;
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(false);
        chip.setClickable(true);
        chip.setChipBackgroundColorResource(R.color.white);
        chip.setChipStrokeColorResource(R.color.black);
        chip.setChipStrokeWidth(getResources().getDimension(R.dimen.chip_stroke_width));
        chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
        chip.setOnClickListener(v -> executeAction(loanCaseItem, actionId, reportProgress));
        group.addView(chip);
    }

    private void showActionMenu(@NonNull View anchor, @NonNull LoanCaseItem loanCaseItem, @NonNull ProgressBar reportProgress) {
        PopupMenu popupMenu = new PopupMenu(requireContext(), anchor);
        popupMenu.getMenu().add(0, 1, 1, "Record audio");
        popupMenu.getMenu().add(0, 2, 2, "Capture business photos");
        popupMenu.getMenu().add(0, 3, 3, "Capture collateral photos");
        popupMenu.getMenu().add(0, 4, 4, "Capture family photos");
        popupMenu.getMenu().add(0, 5, 5, "Generate report");
        popupMenu.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();
            if (id == 1) { executeAction(loanCaseItem, ACTION_AUDIO, reportProgress); return true; }
            if (id == 2) { executeAction(loanCaseItem, ACTION_BUSINESS_PHOTO, reportProgress); return true; }
            if (id == 3) { executeAction(loanCaseItem, ACTION_COLLATERAL_PHOTO, reportProgress); return true; }
            if (id == 4) { executeAction(loanCaseItem, ACTION_FAMILY_PHOTO, reportProgress); return true; }
            if (id == 5) { executeAction(loanCaseItem, ACTION_REPORT, reportProgress); return true; }
            return false;
        });
        popupMenu.show();
    }

    private void executeAction(@NonNull LoanCaseItem loanCaseItem, @NonNull String actionId, @NonNull ProgressBar reportProgress) {
        if (ACTION_AUDIO.equals(actionId)) {
            ableCreditRepository.recordAudio(loanCaseItem.applicationId);
        } else if (ACTION_BUSINESS_PHOTO.equals(actionId)) {
            ableCreditRepository.captureBusinessPhotos(loanCaseItem.applicationId);
        } else if (ACTION_COLLATERAL_PHOTO.equals(actionId)) {
            ableCreditRepository.captureCollateralPhotos(loanCaseItem.applicationId);
        } else if (ACTION_FAMILY_PHOTO.equals(actionId)) {
            ableCreditRepository.captureFamilyPhotos(loanCaseItem.applicationId);
        } else if (ACTION_REPORT.equals(actionId)) {
            reportProgress.setVisibility(View.VISIBLE);
            ableCreditRepository.requestReportGeneration(
                    loanCaseItem.applicationId,
                    result -> {
                        requireActivity().runOnUiThread(() -> {
                            reportProgress.setVisibility(View.GONE);
                            if (result instanceof AbleCreditResult.Success) {
                                Toast.makeText(requireContext(), "Report request submitted", Toast.LENGTH_SHORT).show();
                            } else if (result instanceof AbleCreditResult.Failure) {
                                String message = ((AbleCreditResult.Failure) result).getMessage();
                                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                            }
                        });
                        return Unit.INSTANCE;
                    }
            );
        }
    }

    private void fetchLoanCase() {
        CharSequence raw = fetchLoanReferenceInput.getText();
        String loanRef = raw != null ? raw.toString().trim() : "";
        if (loanRef.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a loan reference first", Toast.LENGTH_SHORT).show();
            return;
        }
        ableCreditRepository.fetchLoanDetails(loanRef, result -> {
            requireActivity().runOnUiThread(() -> handleFetchResult(loanRef, result));
            return Unit.INSTANCE;
        });
    }

    private void handleFetchResult(
            @NonNull String loanReference,
            @NonNull AbleCreditResult<AbleCreditLoanResponse> result
    ) {
        if (result instanceof AbleCreditResult.Success) {
            AbleCreditLoanResponse response = ((AbleCreditResult.Success<AbleCreditLoanResponse>) result).getData();
            String appId = extractApplicationId(response);
            if (!appId.isEmpty()) {
                loanCaseRepository.saveOrUpdate(new LoanCaseItem(appId, loanReference, System.currentTimeMillis()));
                renderLoanCards();
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Fetch successful")
                    .setMessage(String.valueOf(response != null ? response.getData() : "No payload"))
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        if (result instanceof AbleCreditResult.Failure) {
            AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
            new AlertDialog.Builder(requireContext())
                    .setTitle("Fetch failed (" + failure.getAbleCreditErrorCode() + ")")
                    .setMessage(failure.getMessage())
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private String extractApplicationId(AbleCreditLoanResponse response) {
        try {
            if (response != null
                    && response.getData() != null
                    && response.getData().getApplication() != null) {
                String id = response.getData().getApplication().get_id();
                return id != null ? id : "";
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
