package com.ablecredit.manualjavaclient.data.model;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

public final class UserSdkConfiguration {

    public final String id;
    public final String displayName;
    public final String apiKey;
    public final String tenantId;
    public final String baseUrl;
    public final String userId;
    public final String branchId;

    public UserSdkConfiguration(
            @NonNull String id,
            @NonNull String displayName,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String baseUrl,
            @NonNull String userId
    ) {
        this(id, displayName, apiKey, tenantId, baseUrl, userId, "");
    }

    public UserSdkConfiguration(
            @NonNull String id,
            @NonNull String displayName,
            @NonNull String apiKey,
            @NonNull String tenantId,
            @NonNull String baseUrl,
            @NonNull String userId,
            @NonNull String branchId
    ) {
        this.id = id;
        this.displayName = displayName;
        this.apiKey = apiKey;
        this.tenantId = tenantId;
        this.baseUrl = baseUrl;
        this.userId = userId;
        this.branchId = branchId;
    }

    @NonNull
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", displayName);
        o.put("apiKey", apiKey);
        o.put("tenantId", tenantId);
        o.put("baseUrl", baseUrl);
        o.put("userId", userId);
        o.put("branchId", branchId);
        return o;
    }

    @NonNull
    public static UserSdkConfiguration fromJson(@NonNull JSONObject o) throws JSONException {
        return new UserSdkConfiguration(
                o.getString("id"),
                o.optString("name", "Custom"),
                o.optString("apiKey", ""),
                o.optString("tenantId", ""),
                o.optString("baseUrl", ""),
                o.optString("userId", ""),
                o.optString("branchId", "")
        );
    }
}
