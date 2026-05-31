package com.ablecredit.manualjavaclient.data.model;

public class MainButtonState {

    public final boolean initSdkEnabled;
    public final boolean createLoanEnabled;
    public final boolean viewLoansEnabled;
    public final boolean clearEnabled;
    public final boolean getLoanEnabled;

    public MainButtonState(boolean sdkInitialized) {
        this.initSdkEnabled = !sdkInitialized;
        this.createLoanEnabled = sdkInitialized;
        this.viewLoansEnabled = sdkInitialized;
        this.clearEnabled = sdkInitialized;
        this.getLoanEnabled = sdkInitialized;
    }
}
