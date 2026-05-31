package com.ablecredit.manualjavaclient.ui.main.dialog;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.ablecredit.manualjavaclient.R;
import com.ablecredit.manualjavaclient.data.repository.DropdownItemsRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class CreateLoanDialog {

    public interface OnCreateRequested {
        void onCreateLoan(
                @NonNull String loanReference,
                @NonNull String userName,
                @NonNull String branchName,
                @NonNull String product,
                @NonNull String businessModel
        );
    }

    private interface OnItemAdded {
        void onItemAdded(@NonNull String item);
    }

    private CreateLoanDialog() {
    }

    public static void show(@NonNull AppCompatActivity activity, @NonNull OnCreateRequested listener) {
        DropdownItemsRepository repo = new DropdownItemsRepository(activity);

        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_create_loan, null);

        TextInputEditText etLoanRef = dialogView.findViewById(R.id.et_loan_reference);
        TextInputEditText etUserName = dialogView.findViewById(R.id.et_user_name);
        TextInputEditText etBranchName = dialogView.findViewById(R.id.et_branch_name);
        MaterialAutoCompleteTextView actProduct = dialogView.findViewById(R.id.act_product);
        MaterialAutoCompleteTextView actBusinessModel = dialogView.findViewById(R.id.act_business_model);
        MaterialButton btnAddProduct = dialogView.findViewById(R.id.btn_add_product);
        MaterialButton btnAddBusinessModel = dialogView.findViewById(R.id.btn_add_business_model);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        String datePart = dateFormat.format(new Date());
        long timeMillis = System.currentTimeMillis();
        int timeSuffix = (int) (timeMillis % 10000);
        String paddedSuffix = String.format(Locale.US, "%04d", timeSuffix);
        etLoanRef.setText("LN-REF-" + datePart + "-" + paddedSuffix);

        List<String> productList = repo.getProducts();
        List<String> businessModelList = repo.getBusinessModels();

        ArrayAdapter<String> productAdapter = new ArrayAdapter<>(
                activity, android.R.layout.simple_list_item_1, productList);
        actProduct.setAdapter(productAdapter);
        actProduct.setText(productList.get(0), false);

        ArrayAdapter<String> businessAdapter = new ArrayAdapter<>(
                activity, android.R.layout.simple_list_item_1, businessModelList);
        actBusinessModel.setAdapter(businessAdapter);
        actBusinessModel.setText(businessModelList.get(0), false);

        btnAddProduct.setOnClickListener(v ->
                showAddItemDialog(activity, "Add product", "e.g. Home Loan", newItem -> {
                    repo.addProduct(newItem);
                    productAdapter.add(newItem);
                    productAdapter.notifyDataSetChanged();
                    actProduct.setText(newItem, false);
                })
        );

        btnAddBusinessModel.setOnClickListener(v ->
                showAddItemDialog(activity, "Add business model", "e.g. Retail", newItem -> {
                    repo.addBusinessModel(newItem);
                    businessAdapter.add(newItem);
                    businessAdapter.notifyDataSetChanged();
                    actBusinessModel.setText(newItem, false);
                })
        );

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setView(dialogView)
                .setPositiveButton(R.string.create_loan_continue, null)
                .setNegativeButton(android.R.string.cancel, (d, which) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String product = actProduct.getText() != null ? actProduct.getText().toString().trim() : "";
                String businessModel = actBusinessModel.getText() != null
                        ? actBusinessModel.getText().toString().trim() : "";
                if (product.isEmpty() || businessModel.isEmpty()) {
                    Toast.makeText(activity, "Select product and business model", Toast.LENGTH_SHORT).show();
                    return;
                }
                String loanRef = etLoanRef.getText() != null ? etLoanRef.getText().toString().trim() : "";
                Toast.makeText(activity, "Creating loan...", Toast.LENGTH_SHORT).show();
                listener.onCreateLoan(
                        loanRef,
                        etUserName.getText() != null ? etUserName.getText().toString() : "",
                        etBranchName.getText() != null ? etBranchName.getText().toString() : "",
                        product,
                        businessModel
                );
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private static void showAddItemDialog(
            @NonNull AppCompatActivity activity,
            @NonNull String title,
            @NonNull String hint,
            @NonNull OnItemAdded callback
    ) {
        View addView = LayoutInflater.from(activity).inflate(R.layout.dialog_add_item, null);
        TextInputLayout tilNewItem = addView.findViewById(R.id.til_new_item);
        TextInputEditText etNewItem = addView.findViewById(R.id.et_new_item);
        tilNewItem.setHint(hint);

        AlertDialog addDialog = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_SdkConfigDialog)
                .setTitle(title)
                .setView(addView)
                .setPositiveButton("Add", null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        addDialog.setOnShowListener(d -> {
            android.widget.Button positive = addDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String value = etNewItem.getText() != null ? etNewItem.getText().toString().trim() : "";
                if (value.isEmpty()) {
                    tilNewItem.setError("Enter a value");
                    return;
                }
                tilNewItem.setError(null);
                callback.onItemAdded(value);
                addDialog.dismiss();
            });
        });

        addDialog.show();
        if (etNewItem.requestFocus()) {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) activity.getSystemService(
                            android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etNewItem, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        }
    }
}
