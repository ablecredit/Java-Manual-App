package com.ablecredit.manualjavaclient.data.model;

import androidx.annotation.NonNull;

public class LoanCaseItem {

    @NonNull
    public final String applicationId;
    @NonNull
    public final String loanReference;
    public final long createdAt;

    public LoanCaseItem(@NonNull String applicationId, @NonNull String loanReference, long createdAt) {
        this.applicationId = applicationId;
        this.loanReference = loanReference;
        this.createdAt = createdAt;
    }
}
