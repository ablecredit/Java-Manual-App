package com.ablecredit.manualjavaclient.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.ablecredit.manualjavaclient.data.model.LoanCaseItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class LoanCaseRepository {

    private static final String PREFS_NAME = "LoanCasePrefs";
    private static final String KEY_CASES = "loan_cases";

    private final SharedPreferences prefs;

    public LoanCaseRepository(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveOrUpdate(@NonNull LoanCaseItem item) {
        List<LoanCaseItem> all = getAll();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            LoanCaseItem current = all.get(i);
            if (current.applicationId.equals(item.applicationId)) {
                all.set(i, item);
                replaced = true;
                break;
            }
        }
        if (!replaced) all.add(item);
        persist(all);
    }

    @NonNull
    public List<LoanCaseItem> getAll() {
        String raw = prefs.getString(KEY_CASES, "[]");
        List<LoanCaseItem> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw != null ? raw : "[]");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                String appId = item.optString("applicationId", "");
                String ref = item.optString("loanReference", "");
                long createdAt = item.optLong("createdAt", System.currentTimeMillis());
                if (!appId.isEmpty()) out.add(new LoanCaseItem(appId, ref, createdAt));
            }
        } catch (Exception ignored) {
        }
        Collections.sort(out, Comparator.comparingLong(o -> -o.createdAt));
        return out;
    }

    public void clear() {
        prefs.edit().remove(KEY_CASES).apply();
    }

    private void persist(@NonNull List<LoanCaseItem> cases) {
        JSONArray arr = new JSONArray();
        for (LoanCaseItem item : cases) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("applicationId", item.applicationId);
                obj.put("loanReference", item.loanReference);
                obj.put("createdAt", item.createdAt);
                arr.put(obj);
            } catch (Exception ignored) {
            }
        }
        prefs.edit().putString(KEY_CASES, arr.toString()).apply();
    }
}
