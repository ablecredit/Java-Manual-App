package com.ablecredit.manualjavaclient.ui.loan;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.model.LoanCaseItem;
import com.ablecredit.manualjavaclient.data.repository.AbleCreditRepository;
import com.ablecredit.manualjavaclient.data.repository.LoanCaseRepository;
import com.ablecredit.manualjavaclient.data.repository.SdkConfigRepository;
import com.ablecredit.sdk.model.AbleCreditLoanResponse;
import com.ablecredit.sdk.model.AbleCreditResult;
import com.google.android.material.appbar.MaterialToolbar;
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

public class LoanListWrapperActivity extends AppCompatActivity {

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
    private final Set<String> visibleActions = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loan_list_wrapper);

        ableCreditRepository = new AbleCreditRepository(getApplication());
        loanCaseRepository = new LoanCaseRepository(getApplicationContext());
        sdkConfigRepository = new SdkConfigRepository(getApplicationContext());

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        fetchLoanReferenceInput = findViewById(R.id.et_fetch_loan_reference);
        loanCardsContainer = findViewById(R.id.layout_loan_cards);
        Button fetchButton = findViewById(R.id.btn_fetch_loan);
        fetchButton.setOnClickListener(v -> fetchLoanCase());

        initFilters();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderLoanCards();
    }

    private void initFilters() {
        SwitchMaterial switchView = findViewById(R.id.switch_show_all_actions);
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

    private void renderLoanCards() {
        loanCardsContainer.removeAllViews();
        List<LoanCaseItem> loans = loanCaseRepository.getAll();
        if (loans.isEmpty()) {
            TextView emptyState = new TextView(this);
            emptyState.setText("No loans yet. Create a loan case from the action hub.");
            emptyState.setTextColor(ContextCompat.getColor(this, R.color.sdk_dialog_muted));
            emptyState.setTextSize(15f);
            loanCardsContainer.addView(emptyState);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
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

        title.setText(loanCaseItem.loanReference.isEmpty()
                ? "Loan Reference: not available"
                : "Loan Reference: " + loanCaseItem.loanReference);
        String createdTime = DateFormat.getDateTimeInstance().format(loanCaseItem.createdAt);
        subTitle.setText("Application ID: " + loanCaseItem.applicationId + "  •  " + createdTime);

        actionChipGroup.removeAllViews();
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_AUDIO, "Record audio");
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_BUSINESS_PHOTO, "Business photos");
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_COLLATERAL_PHOTO, "Collateral photos");
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_FAMILY_PHOTO, "Family photos");
        maybeAddActionChip(actionChipGroup, loanCaseItem, ACTION_REPORT, "Generate report");

        moreButton.setOnClickListener(v -> showActionMenu(v, loanCaseItem));
    }

    private void maybeAddActionChip(
            @NonNull ChipGroup group,
            @NonNull LoanCaseItem loanCaseItem,
            @NonNull String actionId,
            @NonNull String label
    ) {
        if (!visibleActions.contains(actionId)) return;
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCheckable(false);
        chip.setClickable(true);
        chip.setOnClickListener(v -> executeAction(loanCaseItem, actionId));
        group.addView(chip);
    }

    private void showActionMenu(@NonNull View anchor, @NonNull LoanCaseItem loanCaseItem) {
        PopupMenu popupMenu = new PopupMenu(this, anchor);
        popupMenu.getMenu().add(0, 1, 1, "Record audio");
        popupMenu.getMenu().add(0, 2, 2, "Capture business photos");
        popupMenu.getMenu().add(0, 3, 3, "Capture collateral photos");
        popupMenu.getMenu().add(0, 4, 4, "Capture family photos");
        popupMenu.getMenu().add(0, 5, 5, "Generate report");
        popupMenu.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();
            if (id == 1) { executeAction(loanCaseItem, ACTION_AUDIO); return true; }
            if (id == 2) { executeAction(loanCaseItem, ACTION_BUSINESS_PHOTO); return true; }
            if (id == 3) { executeAction(loanCaseItem, ACTION_COLLATERAL_PHOTO); return true; }
            if (id == 4) { executeAction(loanCaseItem, ACTION_FAMILY_PHOTO); return true; }
            if (id == 5) { executeAction(loanCaseItem, ACTION_REPORT); return true; }
            return false;
        });
        popupMenu.show();
    }

    private void executeAction(@NonNull LoanCaseItem loanCaseItem, @NonNull String actionId) {
        if (ACTION_AUDIO.equals(actionId)) {
            ableCreditRepository.recordAudio(loanCaseItem.applicationId);
        } else if (ACTION_BUSINESS_PHOTO.equals(actionId)) {
            ableCreditRepository.captureBusinessPhotos(loanCaseItem.applicationId);
        } else if (ACTION_COLLATERAL_PHOTO.equals(actionId)) {
            ableCreditRepository.captureCollateralPhotos(loanCaseItem.applicationId);
        } else if (ACTION_FAMILY_PHOTO.equals(actionId)) {
            ableCreditRepository.captureFamilyPhotos(loanCaseItem.applicationId);
        } else if (ACTION_REPORT.equals(actionId)) {
            ableCreditRepository.requestReportGeneration(
                    loanCaseItem.applicationId,
                    result -> {
                        runOnUiThread(() -> {
                            if (result instanceof AbleCreditResult.Success) {
                                Toast.makeText(this, "Report request submitted", Toast.LENGTH_SHORT).show();
                            } else if (result instanceof AbleCreditResult.Failure) {
                                String message = ((AbleCreditResult.Failure) result).getMessage();
                                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
            Toast.makeText(this, "Enter a loan reference first", Toast.LENGTH_SHORT).show();
            return;
        }
        ableCreditRepository.fetchLoanDetails(loanRef, result -> {
            runOnUiThread(() -> handleFetchResult(loanRef, result));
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
            new AlertDialog.Builder(this)
                    .setTitle("Fetch successful")
                    .setMessage(String.valueOf(response != null ? response.getData() : "No payload"))
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        if (result instanceof AbleCreditResult.Failure) {
            AbleCreditResult.Failure failure = (AbleCreditResult.Failure) result;
            new AlertDialog.Builder(this)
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
