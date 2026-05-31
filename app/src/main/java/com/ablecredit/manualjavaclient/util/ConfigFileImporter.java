package com.ablecredit.manualjavaclient.util;

import android.content.Context;
import android.net.Uri;

import com.ablecredit.manualjavaclient.data.model.UserSdkConfiguration;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConfigFileImporter {

    public static class ImportResult {
        public final boolean success;
        public final List<UserSdkConfiguration> configurations;
        public final String errorMessage;

        public ImportResult(boolean success, List<UserSdkConfiguration> configurations, String errorMessage) {
            this.success = success;
            this.configurations = configurations;
            this.errorMessage = errorMessage;
        }

        public ImportResult(boolean success, List<UserSdkConfiguration> configurations) {
            this(success, configurations, "");
        }

        public ImportResult(boolean success, String errorMessage) {
            this(success, new ArrayList<>(), errorMessage);
        }
    }

    public static ImportResult importFromUri(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream == null) {
                return new ImportResult(false, "Cannot open file");
            }
            String jsonString = convertStreamToString(inputStream);
            inputStream.close();
            return parseConfigurations(jsonString);
        } catch (Exception e) {
            return new ImportResult(false, "Error reading file: " + e.getMessage());
        }
    }

    private static String convertStreamToString(InputStream is) {
        Scanner s = new Scanner(is).useDelimiter("\\A");
        return s.hasNext() ? s.next() : "";
    }

    private static ImportResult parseConfigurations(String jsonString) {
        try {
            JSONObject root = new JSONObject(jsonString);
            if (!root.has("configurations")) {
                return new ImportResult(false, "Missing 'configurations' array in JSON");
            }
            JSONArray configurationsArray = root.getJSONArray("configurations");
            List<UserSdkConfiguration> configurations = new ArrayList<>();
            for (int i = 0; i < configurationsArray.length(); i++) {
                JSONObject configObj = configurationsArray.getJSONObject(i);
                String name = configObj.optString("name", "Imported Config");
                String apiKey = configObj.optString("apiKey", "");
                String tenantId = configObj.optString("tenantId", "");
                String baseUrl = configObj.optString("baseUrl", "");
                String userId = configObj.optString("userId", "");
                String branchId = configObj.optString("branchId", "");
                if (apiKey.isEmpty() || tenantId.isEmpty() || baseUrl.isEmpty() || userId.isEmpty()) {
                    return new ImportResult(false,
                            "Configuration at index " + i + " is missing required fields (apiKey, tenantId, baseUrl, userId)");
                }
                String id = "imported:" + System.currentTimeMillis() + "_" + i;
                configurations.add(new UserSdkConfiguration(id, name, apiKey, tenantId, baseUrl, userId, branchId));
            }
            if (configurations.isEmpty()) {
                return new ImportResult(false, "No valid configurations found in file");
            }
            return new ImportResult(true, configurations);
        } catch (JSONException e) {
            return new ImportResult(false, "Invalid JSON format: " + e.getMessage());
        } catch (Exception e) {
            return new ImportResult(false, "Parsing error: " + e.getMessage());
        }
    }
}
