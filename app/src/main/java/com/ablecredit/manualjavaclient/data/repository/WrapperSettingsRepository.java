package com.ablecredit.manualjavaclient.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

public class WrapperSettingsRepository {

    private static final String PREFS_NAME = "WrapperSettingsPrefs";
    private static final String KEY_WRAPPER_TOASTS = "wrapper_toasts_enabled";
    private static final String KEY_SDK_TOASTS = "sdk_toasts_enabled";
    private static final String KEY_SDK_HEADER = "sdk_header_enabled";
    private static final boolean DEFAULT_WRAPPER_TOASTS = false;
    private static final boolean DEFAULT_SDK_TOASTS = true;
    private static final boolean DEFAULT_SDK_HEADER = true;

    private final SharedPreferences prefs;

    public WrapperSettingsRepository(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isWrapperToastsEnabled() {
        return prefs.getBoolean(KEY_WRAPPER_TOASTS, DEFAULT_WRAPPER_TOASTS);
    }

    public void setWrapperToastsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WRAPPER_TOASTS, enabled).apply();
    }

    public boolean isSdkToastsEnabled() {
        return prefs.getBoolean(KEY_SDK_TOASTS, DEFAULT_SDK_TOASTS);
    }

    public void setSdkToastsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SDK_TOASTS, enabled).apply();
    }

    public boolean isSdkHeaderEnabled() {
        return prefs.getBoolean(KEY_SDK_HEADER, DEFAULT_SDK_HEADER);
    }

    public void setSdkHeaderEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SDK_HEADER, enabled).apply();
    }
}
