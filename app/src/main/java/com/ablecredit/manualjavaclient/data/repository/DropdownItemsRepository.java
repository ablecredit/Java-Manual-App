package com.ablecredit.manualjavaclient.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DropdownItemsRepository {

    private static final String PREFS_NAME = "DropdownItemsPrefs";
    private static final String KEY_CUSTOM_PRODUCTS = "custom_products";
    private static final String KEY_CUSTOM_BUSINESS_MODELS = "custom_business_models";

    private static final List<String> DEFAULT_PRODUCTS = Arrays.asList("LAP", "Unsecured");
    private static final List<String> DEFAULT_BUSINESS_MODELS = Arrays.asList(
            "Trading", "Manufacturing", "Service", "Agri", "Job Work", "Daily Wages", "Salaried");

    private final SharedPreferences prefs;

    public DropdownItemsRepository(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @NonNull
    public List<String> getProducts() {
        return merged(DEFAULT_PRODUCTS, loadCustom(KEY_CUSTOM_PRODUCTS));
    }

    @NonNull
    public List<String> getBusinessModels() {
        return merged(DEFAULT_BUSINESS_MODELS, loadCustom(KEY_CUSTOM_BUSINESS_MODELS));
    }

    public void addProduct(@NonNull String product) {
        addCustom(KEY_CUSTOM_PRODUCTS, product.trim());
    }

    public void addBusinessModel(@NonNull String model) {
        addCustom(KEY_CUSTOM_BUSINESS_MODELS, model.trim());
    }

    private void addCustom(@NonNull String key, @NonNull String value) {
        if (value.isEmpty()) return;
        List<String> existing = loadCustom(key);
        for (String item : existing) {
            if (item.equalsIgnoreCase(value)) return;
        }
        existing.add(value);
        saveCustom(key, existing);
    }

    @NonNull
    private List<String> loadCustom(@NonNull String key) {
        String raw = prefs.getString(key, "[]");
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw != null ? raw : "[]");
            for (int i = 0; i < arr.length(); i++) {
                String val = arr.optString(i, "").trim();
                if (!val.isEmpty()) out.add(val);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveCustom(@NonNull String key, @NonNull List<String> items) {
        JSONArray arr = new JSONArray();
        for (String item : items) arr.put(item);
        prefs.edit().putString(key, arr.toString()).apply();
    }

    @NonNull
    private List<String> merged(@NonNull List<String> defaults, @NonNull List<String> customs) {
        List<String> result = new ArrayList<>(defaults);
        for (String custom : customs) {
            boolean exists = false;
            for (String existing : result) {
                if (existing.equalsIgnoreCase(custom)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) result.add(custom);
        }
        return result;
    }
}
