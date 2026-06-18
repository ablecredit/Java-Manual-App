package com.ablecredit.manualjavaclient.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.ablecredit.sdk.model.AbleCreditFlowStep;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FlowStepsRepository {

    private static final String PREFS_NAME = "FlowStepsPrefs";
    private static final String KEY_STEPS = "flow_steps";

    public static final List<AbleCreditFlowStep> DEFAULT_STEPS = Arrays.asList(
            AbleCreditFlowStep.RECORD_AUDIO,
            AbleCreditFlowStep.CAPTURE_BUSINESS_PHOTOS,
            AbleCreditFlowStep.CAPTURE_FAMILY_PHOTOS,
            AbleCreditFlowStep.CAPTURE_COLLATERAL_PHOTOS,
            AbleCreditFlowStep.CREATE_LOAN_CASE
    );

    public static final List<AbleCreditFlowStep> ALL_STEPS =
            Arrays.asList(AbleCreditFlowStep.values());

    private final SharedPreferences prefs;

    public FlowStepsRepository(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Returns only the enabled steps in their saved order, or the default set if nothing saved. */
    @NonNull
    public List<AbleCreditFlowStep> getSteps() {
        String raw = prefs.getString(KEY_STEPS, null);
        if (raw == null) return new ArrayList<>(DEFAULT_STEPS);

        List<AbleCreditFlowStep> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String name = arr.optString(i, "");
                try {
                    out.add(AbleCreditFlowStep.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return out.isEmpty() ? new ArrayList<>(DEFAULT_STEPS) : out;
    }

    /** Persists only the enabled steps (in order). */
    public void saveSteps(@NonNull List<AbleCreditFlowStep> steps) {
        JSONArray arr = new JSONArray();
        for (AbleCreditFlowStep step : steps) {
            arr.put(step.name());
        }
        prefs.edit().putString(KEY_STEPS, arr.toString()).apply();
    }
}
