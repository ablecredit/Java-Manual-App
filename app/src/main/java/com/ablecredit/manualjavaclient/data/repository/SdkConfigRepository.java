package com.ablecredit.manualjavaclient.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ablecredit.manualjavaclient.data.model.UserSdkConfiguration;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SdkConfigRepository {

    public static final String PREFS_NAME = "SdkPrefs";
    public static final String KEY_SDK_INITIALIZED = "sdk_initialized";
    public static final String KEY_API_KEY = "api_key";
    public static final String KEY_TENANT_ID = "tenant_id";
    public static final String KEY_USER_ID = "user_id";
    public static final String KEY_BASE_URL = "base_url";
    public static final String KEY_CONFIG_TAGS = "config_tags";
    public static final String DEFAULT_CONFIG_TAGS = "default";
    public static final String KEY_BRANCH_ID = "branch_id";
    private static final String KEY_PRESET_OVERRIDES = "preset_overrides_json";
    private static final String KEY_USER_CONFIGS = "user_configs_json";
    private static final String KEY_FILTERS_ENABLED = "filters_enabled";

    public static final String DEFAULT_USER_ID = "";

    private final SharedPreferences prefs;

    public SdkConfigRepository(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSdkInitialized() {
        return prefs.getBoolean(KEY_SDK_INITIALIZED, false);
    }

    @NonNull
    public String getSavedConfigTag() {
        String tag = prefs.getString(KEY_CONFIG_TAGS, DEFAULT_CONFIG_TAGS);
        return tag != null ? tag : DEFAULT_CONFIG_TAGS;
    }

    @NonNull
    public String getSavedApiKey() {
        String v = prefs.getString(KEY_API_KEY, "");
        return v != null ? v : "";
    }

    @NonNull
    public String getSavedTenantId() {
        String v = prefs.getString(KEY_TENANT_ID, "");
        return v != null ? v : "";
    }

    @NonNull
    public String getSavedBaseUrl() {
        String v = prefs.getString(KEY_BASE_URL, "");
        return v != null ? v : "";
    }

    @NonNull
    public String getSavedUserId() {
        String v = prefs.getString(KEY_USER_ID, "");
        return v != null ? v : "";
    }

    @NonNull
    public String getSavedBranchId() {
        String v = prefs.getString(KEY_BRANCH_ID, "");
        return v != null ? v : "";
    }

    public void saveSuccessfulConfiguration(
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String userId,
            @NonNull String baseUrl,
            @NonNull String selectionId
    ) {
        saveSuccessfulConfiguration(apiKey, tenantId, userId, baseUrl, selectionId, "");
    }

    public void saveSuccessfulConfiguration(
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String userId,
            @NonNull String baseUrl,
            @NonNull String selectionId,
            @NonNull String branchId
    ) {
        prefs.edit()
                .putBoolean(KEY_SDK_INITIALIZED, true)
                .putString(KEY_API_KEY, apiKey)
                .putString(KEY_TENANT_ID, tenantId)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_BASE_URL, baseUrl)
                .putString(KEY_CONFIG_TAGS, selectionId)
                .putString(KEY_BRANCH_ID, branchId)
                .apply();
    }

    public boolean isFiltersEnabled() {
        return prefs.getBoolean(KEY_FILTERS_ENABLED, false);
    }

    public void setFiltersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FILTERS_ENABLED, enabled).apply();
    }

    public void clearSavedConfiguration() {
        prefs.edit()
                .putBoolean(KEY_SDK_INITIALIZED, false)
                .remove(KEY_API_KEY)
                .remove(KEY_TENANT_ID)
                .remove(KEY_USER_ID)
                .remove(KEY_BASE_URL)
                .remove(KEY_CONFIG_TAGS)
                .remove(KEY_BRANCH_ID)
                .apply();
    }

    @NonNull
    private JSONObject presetOverridesRoot() {
        try {
            String raw = prefs.getString(KEY_PRESET_OVERRIDES, null);
            if (raw == null || raw.isEmpty()) return new JSONObject();
            return new JSONObject(raw);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void persistPresetOverrides(@NonNull JSONObject root) {
        prefs.edit().putString(KEY_PRESET_OVERRIDES, root.toString()).apply();
    }

    public void putPresetOverride(
            @NonNull String presetTag,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String baseUrl
    ) {
        try {
            JSONObject root = presetOverridesRoot();
            JSONObject o = new JSONObject();
            o.put("apiKey", apiKey);
            o.put("tenantId", tenantId);
            o.put("baseUrl", baseUrl);
            root.put(presetTag, o);
            persistPresetOverrides(root);
        } catch (JSONException ignored) {
        }
    }

    public void mergePresetOverrideInto(
            @NonNull String presetTag,
            @NonNull String[] outApiTenantUrl
    ) {
        if (outApiTenantUrl.length < 3) return;
        try {
            JSONObject root = presetOverridesRoot();
            if (!root.has(presetTag)) return;
            JSONObject o = root.getJSONObject(presetTag);
            if (o.has("apiKey")) outApiTenantUrl[0] = o.optString("apiKey", outApiTenantUrl[0]);
            if (o.has("tenantId")) outApiTenantUrl[1] = o.optString("tenantId", outApiTenantUrl[1]);
            if (o.has("baseUrl")) outApiTenantUrl[2] = o.optString("baseUrl", outApiTenantUrl[2]);
        } catch (JSONException ignored) {
        }
    }

    @NonNull
    public List<UserSdkConfiguration> loadUserConfigurations() {
        List<UserSdkConfiguration> list = new ArrayList<>();
        try {
            String raw = prefs.getString(KEY_USER_CONFIGS, null);
            if (raw == null || raw.isEmpty()) return list;
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                list.add(UserSdkConfiguration.fromJson(arr.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    private void persistUserConfigs(@NonNull JSONArray arr) {
        prefs.edit().putString(KEY_USER_CONFIGS, arr.toString()).apply();
    }

    @NonNull
    public UserSdkConfiguration addUserConfiguration(
            @NonNull String displayName,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String baseUrl,
            @NonNull String userId
    ) {
        return addUserConfiguration(displayName, apiKey, tenantId, baseUrl, userId, "");
    }

    @NonNull
    public UserSdkConfiguration addUserConfiguration(
            @NonNull String displayName,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String baseUrl,
            @NonNull String userId,
            @NonNull String branchId
    ) {
        String id = "user:" + System.currentTimeMillis();
        UserSdkConfiguration cfg = new UserSdkConfiguration(id, displayName, apiKey, tenantId, baseUrl, userId, branchId);
        try {
            JSONArray arr = new JSONArray();
            String raw = prefs.getString(KEY_USER_CONFIGS, null);
            if (raw != null && !raw.isEmpty()) arr = new JSONArray(raw);
            arr.put(cfg.toJson());
            persistUserConfigs(arr);
        } catch (JSONException ignored) {
        }
        return cfg;
    }

    public void updateUserConfiguration(@NonNull UserSdkConfiguration updated) {
        try {
            JSONArray arr;
            String raw = prefs.getString(KEY_USER_CONFIGS, null);
            if (raw == null || raw.isEmpty()) {
                arr = new JSONArray();
            } else {
                arr = new JSONArray(raw);
            }
            JSONArray next = new JSONArray();
            boolean replaced = false;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (updated.id.equals(o.optString("id"))) {
                    next.put(updated.toJson());
                    replaced = true;
                } else {
                    next.put(o);
                }
            }
            if (!replaced) next.put(updated.toJson());
            persistUserConfigs(next);
        } catch (JSONException ignored) {
        }
    }

    @Nullable
    public UserSdkConfiguration findUserConfiguration(@NonNull String id) {
        for (UserSdkConfiguration c : loadUserConfigurations()) {
            if (id.equals(c.id)) return c;
        }
        return null;
    }

    public void setLastSelectionId(@NonNull String selectionId) {
        prefs.edit().putString(KEY_CONFIG_TAGS, selectionId).apply();
    }
}
