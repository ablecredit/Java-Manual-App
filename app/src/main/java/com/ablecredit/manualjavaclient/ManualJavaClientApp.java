package com.ablecredit.manualjavaclient;

import android.app.Application;

import com.ablecredit.sdk.manager.AbleCredit;

public class ManualJavaClientApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AbleCredit.initialize(this);
    }
}
