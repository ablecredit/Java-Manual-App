package com.ablecredit.manualjavaclient.ui.home;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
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
import com.ablecredit.manualjavaclient.data.repository.WrapperSettingsRepository;
import com.ablecredit.manualjavaclient.ui.main.dialog.CreateLoanDialog;
import com.ablecredit.manualjavaclient.ui.main.dialog.FlowConfigDialog;
import com.ablecredit.sdk.model.AbleCreditFileStatus;
import com.ablecredit.sdk.model.AbleCreditFlowStep;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import kotlin.Unit;

public class HomeFragment extends Fragment {

    private static final String TAG = "AbleCreditWrapperFlow";
    private static final String ACTION_AUDIO = "audio";
    private static final String ACTION_BUSINESS_PHOTO = "business_photo";
    private static final String ACTION_COLLATERAL_PHOTO = "collateral_photo";
    private static final String ACTION_FAMILY_PHOTO = "family_photo";
    private static final String ACTION_REPORT = "report";

    private AbleCreditRepository ableCreditRepository;
    private LoanCaseRepository loanCaseRepository;
    private SdkConfigRepository sdkConfigRepository;
    private WrapperSettingsRepository wrapperSettingsRepository;

    private TextInputEditText fetchLoanReferenceInput;
    private TextInputEditText fetchLoanByIdInput;
    private LinearLayout loanCardsContainer;
    private Button createLoanButton;
    private AlertDialog createLoanProgressDialog;
    private final Set<String> visibleActions = new HashSet<>();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ableCreditRepository = new AbleCreditRepository(requireActivity().getApplication());
        loanCaseRepository = new LoanCaseRepository(requireContext());
        sdkConfigRepository = new SdkConfigRepository(requireContext());
        wrapperSettingsRepository = new WrapperSettingsRepository(requireContext());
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
        fetchLoanByIdInput = view.findViewById(R.id.et_fetch_loan_by_id);
        loanCardsContainer = view.findViewById(R.id.layout_loan_cards);
        createLoanButton = view.findViewById(R.id.btn_create_loan);
        Button fetchButton = view.findViewById(R.id.btn_fetch_loan);
        Button fetchByIdButton = view.findViewById(R.id.btn_fetch_loan_by_id);

        fetchButton.setOnClickListener(v -> fetchLoanCase());
        fetchByIdButton.setOnClickListener(v -> fetchLoanCaseById());
        createLoanButton.setOnClickListener(v -> showCreateLoanDialog());
        view.findViewById(R.id.btn_test_flows).setOnClickListener(v ->
                startActivity(com.ablecredit.manualjavaclient.ui.testflows.TestFlowsActivity.createIntent(requireContext())));

        setupDirectCallSection(view);
        initFilters(view);
        renderLoanCards();
    }

    @Override
    public void onResume() {
        super.onResume();
        renderLoanCards();
    }

    @Override
    public void onDestroyView() {
        dismissCreateLoanProgress();
        super.onDestroyView();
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
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_new_loan_choice, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_SdkConfigDialog)
                .setView(view)
                .create();
        view.findViewById(R.id.btn_create_loan_only).setOnClickListener(v -> {
            dialog.dismiss();
            showCreateLoanOnlyDialog();
        });
        view.findViewById(R.id.btn_create_and_run_flow).setOnClickListener(v -> {
            dialog.dismiss();
            showCreateLoanThroughFlow();
        });
        view.findViewById(R.id.btn_choice_cancel).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showCreateLoanOnlyDialog() {
        CreateLoanDialog.show(
                (AppCompatActivity) requireActivity(),
                (loanRef, userName, branch, product, businessModel) -> {
                    setCreateLoading(true);
                    showCreateLoanProgress();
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

    private void showCreateLoanProgress() {
        dismissCreateLoanProgress();
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(padding, padding, padding, padding);
        ProgressBar pb = new ProgressBar(requireContext());
        pb.setIndeterminate(true);
        int size = (int) (28 * getResources().getDisplayMetrics().density);
        pb.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        row.addView(pb);
        TextView tv = new TextView(requireContext());
        tv.setText(R.string.creating_loan_loader);
        tv.setTextSize(14f);
        tv.setPadding(padding, 0, 0, 0);
        row.addView(tv);
        createLoanProgressDialog = new AlertDialog.Builder(requireContext())
                .setView(row)
                .setCancelable(false)
                .create();
        createLoanProgressDialog.show();
    }

    private void dismissCreateLoanProgress() {
        if (createLoanProgressDialog != null) {
            createLoanProgressDialog.dismiss();
            createLoanProgressDialog = null;
        }
    }

    private void showCreateLoanThroughFlow() {
        FlowConfigDialog.show((AppCompatActivity) requireActivity(), config ->
                ableCreditRepository.startLoanFlow(requireContext(), config));
    }

    private void handleCreateLoanResult(
            @NonNull AbleCreditResult<AbleCreditLoanResponse> result,
            @NonNull String fallbackLoanReference
    ) {
        setCreateLoading(false);
        dismissCreateLoanProgress();
        if (result instanceof AbleCreditResult.Success) {
            AbleCreditLoanResponse response = ((AbleCreditResult.Success<AbleCreditLoanResponse>) result).getData();
            String applicationId = extractApplicationId(response);
            Log.d(TAG, "Loan created SUCCESS | applicationId=" + applicationId + ", loanReference=" + fallbackLoanReference);
            if (applicationId.isEmpty()) {
                wrapperToast("Loan created but loan reference is unavailable", true);
                renderLoanCards();
                return;
            }
            loanCaseRepository.saveOrUpdate(new LoanCaseItem(applicationId, fallbackLoanReference, System.currentTimeMillis()));
            wrapperToast("Loan case created", false);
            renderLoanCards();
            return;
        }
        if (result instanceof AbleCreditResult.Failure) {
            AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
            Log.e(TAG, "Loan created FAILED | code=" + failure.getAbleCreditErrorCode() + ", message=" + failure.getMessage());
            wrapperFailure(failure.getMessage());
        }
    }

    private void setCreateLoading(boolean loading) {
        if (createLoanButton != null) {
            createLoanButton.setEnabled(!loading);
            createLoanButton.setText(loading ? "Creating..." : "+ New loan");
        }
    }

    private void wrapperToast(String message, boolean longDuration) {
        if (!wrapperSettingsRepository.isWrapperToastsEnabled()) return;
        Toast.makeText(requireContext(), message,
                longDuration ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
    }

    private void wrapperSnackbar(String message) {
        if (!wrapperSettingsRepository.isWrapperToastsEnabled()) return;
        View root = getView();
        if (root == null) return;
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).setTextMaxLines(6).show();
    }

    private void wrapperFailure(String message) {
        if (!wrapperSettingsRepository.isWrapperToastsEnabled()) return;
        String text = (message != null && !message.isEmpty()) ? message : "Operation failed";
        View root = getView();
        if (root == null) return;
        Snackbar.make(root, text, Snackbar.LENGTH_INDEFINITE)
                .setTextMaxLines(6)
                .setAction("Dismiss", v -> { })
                .show();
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
        ImageButton copyButton = cardView.findViewById(R.id.btn_copy_loan_reference);
        ImageButton moreButton = cardView.findViewById(R.id.btn_more_actions);
        ProgressBar reportProgress = cardView.findViewById(R.id.progress_report);

        title.setText(loanCaseItem.loanReference.isEmpty()
                ? "Loan Reference: not available"
                : loanCaseItem.loanReference);

        copyButton.setVisibility(loanCaseItem.loanReference.isEmpty() ? View.GONE : View.VISIBLE);
        copyButton.setOnClickListener(v -> copyLoanReference(loanCaseItem.loanReference));

        String createdTime = DateFormat.getDateTimeInstance().format(loanCaseItem.createdAt);
        subTitle.setText(loanCaseItem.applicationId + "  ·  " + createdTime);

        actionChipGroup.removeAllViews();
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_AUDIO, "Audio", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_BUSINESS_PHOTO, "Business", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_COLLATERAL_PHOTO, "Collateral", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_FAMILY_PHOTO, "Family", reportProgress);
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_REPORT, "Report", reportProgress);
        addCompleteFlowChip(actionChipGroup, loanCaseItem);

        moreButton.setOnClickListener(v -> showActionMenu(v, loanCaseItem, reportProgress));
    }

    private void copyLoanReference(String loanReference) {
        if (loanReference.isEmpty()) return;
        ClipboardManager clipboard = (ClipboardManager) requireContext()
                .getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Loan reference", loanReference));
        Log.d(TAG, "Loan reference copied to clipboard | loanReference='" + loanReference + "'");
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), "Loan reference copied", Toast.LENGTH_SHORT).show();
        }
    }

    private void addCompleteFlowChip(@NonNull ChipGroup group, @NonNull LoanCaseItem loanCaseItem) {
        Chip chip = new Chip(requireContext());
        chip.setText("Complete flow");
        chip.setCheckable(false);
        chip.setClickable(true);
        chip.setChipBackgroundColorResource(R.color.black);
        chip.setChipStrokeWidth(0f);
        chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
        chip.setOnClickListener(v -> startCompleteFlow(loanCaseItem));
        group.addView(chip);
    }

    private void startCompleteFlow(@NonNull LoanCaseItem loanCaseItem) {
        FlowConfigDialog.show(
                (AppCompatActivity) requireActivity(),
                loanCaseItem.applicationId,
                config -> ableCreditRepository.startLoanFlow(requireContext(), config)
        );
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
        String appId = loanCaseItem.applicationId;
        if (ACTION_AUDIO.equals(actionId)) {
            Log.d(TAG, "Audio capture triggered | loanApplicationId=" + appId);
            ableCreditRepository.recordAudio(requireContext(), appId);
        } else if (ACTION_BUSINESS_PHOTO.equals(actionId)) {
            Log.d(TAG, "Business photo capture triggered | loanApplicationId=" + appId);
            ableCreditRepository.captureBusinessPhotos(requireContext(), appId);
        } else if (ACTION_COLLATERAL_PHOTO.equals(actionId)) {
            Log.d(TAG, "Collateral photo capture triggered | loanApplicationId=" + appId);
            ableCreditRepository.captureCollateralPhotos(requireContext(), appId);
        } else if (ACTION_FAMILY_PHOTO.equals(actionId)) {
            Log.d(TAG, "Family photo capture triggered | loanApplicationId=" + appId);
            ableCreditRepository.captureFamilyPhotos(requireContext(), appId);
        } else if (ACTION_REPORT.equals(actionId)) {
            Log.d(TAG, "Report generation triggered | loanApplicationId=" + appId);
            reportProgress.setVisibility(View.VISIBLE);
            ableCreditRepository.requestReportGeneration(
                    appId,
                    result -> {
                        requireActivity().runOnUiThread(() -> {
                            reportProgress.setVisibility(View.GONE);
                            if (result instanceof AbleCreditResult.Success) {
                                Log.d(TAG, "Report generation SUCCESS | loanApplicationId=" + appId);
                                wrapperToast("Report request submitted", false);
                            } else if (result instanceof AbleCreditResult.Failure) {
                                AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
                                Log.e(TAG, "Report generation FAILED | loanApplicationId=" + appId + ", code=" + failure.getAbleCreditErrorCode() + ", message=" + failure.getMessage());
                                wrapperFailure(failure.getMessage());
                            }
                        });
                        return Unit.INSTANCE;
                    }
            );
        }
    }

    private void setupDirectCallSection(@NonNull View root) {
        ProgressBar reportProgress = root.findViewById(R.id.progress_direct_report);

        root.findViewById(R.id.chip_direct_record_audio).setOnClickListener(v ->
                promptDirectLoanApplicationId("Record audio", appId -> {
                    Log.d(TAG, "Direct recordAudio triggered | loanApplicationId='" + appId + "'");
                    ableCreditRepository.recordAudio(requireContext(), appId);
                })
        );
        root.findViewById(R.id.chip_direct_business_photos).setOnClickListener(v ->
                promptDirectLoanApplicationId("Capture business photos", appId -> {
                    Log.d(TAG, "Direct captureBusinessPhotos triggered | loanApplicationId='" + appId + "'");
                    ableCreditRepository.captureBusinessPhotos(requireContext(), appId);
                })
        );
        root.findViewById(R.id.chip_direct_collateral_photos).setOnClickListener(v ->
                promptDirectLoanApplicationId("Capture collateral photos", appId -> {
                    Log.d(TAG, "Direct captureCollateralPhotos triggered | loanApplicationId='" + appId + "'");
                    ableCreditRepository.captureCollateralPhotos(requireContext(), appId);
                })
        );
        root.findViewById(R.id.chip_direct_family_photos).setOnClickListener(v ->
                promptDirectLoanApplicationId("Capture family photos", appId -> {
                    Log.d(TAG, "Direct captureFamilyPhotos triggered | loanApplicationId='" + appId + "'");
                    ableCreditRepository.captureFamilyPhotos(requireContext(), appId);
                })
        );
        root.findViewById(R.id.chip_direct_generate_report).setOnClickListener(v ->
                promptDirectLoanApplicationId("Generate report", appId -> {
                    Log.d(TAG, "Direct requestReportGeneration triggered | loanApplicationId='" + appId + "'");
                    reportProgress.setVisibility(View.VISIBLE);
                    ableCreditRepository.requestReportGeneration(appId, result -> {
                        requireActivity().runOnUiThread(() -> {
                            reportProgress.setVisibility(View.GONE);
                            if (result instanceof AbleCreditResult.Success) {
                                Log.d(TAG, "Direct report SUCCESS | loanApplicationId='" + appId + "'");
                                wrapperToast("Report request submitted", false);
                            } else if (result instanceof AbleCreditResult.Failure) {
                                AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
                                Log.e(TAG, "Direct report FAILED | loanApplicationId='" + appId + "', code=" + failure.getAbleCreditErrorCode() + ", message=" + failure.getMessage());
                                wrapperFailure(failure.getMessage());
                            }
                        });
                        return Unit.INSTANCE;
                    });
                })
        );
    }

    private void promptDirectLoanApplicationId(String actionLabel, DirectActionCallback callback) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_direct_loan_reference, null);
        com.google.android.material.textfield.TextInputEditText input = dialogView.findViewById(R.id.et_direct_loan_reference);
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_SdkConfigDialog)
                .setTitle(actionLabel + " (direct call)")
                .setView(dialogView)
                .setPositiveButton(actionLabel, (d, which) -> {
                    String appId = input.getText() != null ? input.getText().toString().trim() : "";
                    callback.onAction(appId);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private interface DirectActionCallback {
        void onAction(String appId);
    }

    private void fetchLoanCase() {
        String loanRef = fetchLoanReferenceInput.getText() != null
                ? fetchLoanReferenceInput.getText().toString().trim() : "";
        if (loanRef.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a loan reference first", Toast.LENGTH_SHORT).show();
            return;
        }
        ableCreditRepository.getLoanByReference(loanRef, result -> {
            requireActivity().runOnUiThread(() -> handleFetchResult(loanRef, result));
            return Unit.INSTANCE;
        });
    }

    private void fetchLoanCaseById() {
        String applicationId = fetchLoanByIdInput.getText() != null
                ? fetchLoanByIdInput.getText().toString().trim() : "";
        if (applicationId.isEmpty()) {
            Toast.makeText(requireContext(), "Enter a loan ID first", Toast.LENGTH_SHORT).show();
            return;
        }
        ableCreditRepository.getLoanById(applicationId, result -> {
            requireActivity().runOnUiThread(() -> handleFetchResult(applicationId, result));
            return Unit.INSTANCE;
        });
    }

    private void handleFetchResult(
            @NonNull String loanApplicationId,
            @NonNull AbleCreditResult<AbleCreditLoanResponse> result
    ) {
        if (result instanceof AbleCreditResult.Success) {
            AbleCreditLoanResponse response = ((AbleCreditResult.Success<AbleCreditLoanResponse>) result).getData();
            String appId = extractApplicationId(response);
            String loanRef = (response != null && response.getData() != null
                    && response.getData().getApplication() != null)
                    ? (response.getData().getApplication().getLoan_reference() != null
                            ? response.getData().getApplication().getLoan_reference() : "")
                    : "";
            Log.d(TAG, "Fetch loan SUCCESS | applicationId=" + appId + ", loanApplicationId=" + loanApplicationId);
            if (!appId.isEmpty()) {
                loanCaseRepository.saveOrUpdate(new LoanCaseItem(appId, loanRef, System.currentTimeMillis()));
                renderLoanCards();
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Fetch successful")
                    .setMessage(response != null && response.getData() != null
                            ? String.valueOf(response.getData()) : "No payload")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        if (result instanceof AbleCreditResult.Failure) {
            AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
            Log.e(TAG, "Fetch loan FAILED | loanApplicationId=" + loanApplicationId + ", code=" + failure.getAbleCreditErrorCode() + ", message=" + failure.getMessage());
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
