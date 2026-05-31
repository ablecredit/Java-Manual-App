package com.ablecredit.manualjavaclient.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SampleLoanCaseData {

    private SampleLoanCaseData() {
    }

    public static Map<String, Object> buildCreateLoanPayload(
            String loanReference,
            String userName,
            String branchName,
            String product,
            String businessModel
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("client_unique_id", "CUST-20251017-1234");
        payload.put("product_id", "MUT-IND-3065");
        payload.put("branch_id", "ML1348");
        payload.put("source_system", "");
        payload.put("user_name", userName != null ? userName : "");
        payload.put("branch_name", branchName != null ? branchName : "");
        payload.put("loan_reference", loanReference != null ? loanReference : "");

        Map<String, String> borrowerDetails = new HashMap<>();
        borrowerDetails.put("state_name", "karnataka");
        borrowerDetails.put("entity_type", "individual");
        borrowerDetails.put("name", "Shwetanka Srivastava");
        borrowerDetails.put("dob", "24/01/1988");
        borrowerDetails.put("mobile", "8197837043");
        borrowerDetails.put("owner_of_business", "Yes");

        Map<String, String> coBorrower = new HashMap<>();
        coBorrower.put("entity_type", "individual");
        coBorrower.put("name", "Shwetanka Srivastava");
        coBorrower.put("dob", "24/01/1988");
        coBorrower.put("relation", "Brother");
        coBorrower.put("occupation", "IT Professional");
        coBorrower.put("owner_of_business", "No");

        List<Map<String, String>> coBorrowerList = new ArrayList<>();
        coBorrowerList.add(coBorrower);

        Map<String, String> employmentDetails = new HashMap<>();
        employmentDetails.put("employer_name", "optimus");
        employmentDetails.put("employer_contact_number", "9873654210");
        employmentDetails.put("doj", "14/10/2020");
        employmentDetails.put("nature_of_employment", "Full-Time");
        employmentDetails.put("total_experience", "36");
        employmentDetails.put("working_location", "#23, Bangalore");
        employmentDetails.put("working_days_in_month", "28");
        employmentDetails.put("per_day_earnings", "500");
        employmentDetails.put("per_month_earnings", "30000");

        Map<String, String> loanDetails = new HashMap<>();
        loanDetails.put("business_name", "trends");
        loanDetails.put("quantum", "500000");
        loanDetails.put("tenure", "24");

        Map<String, Object> data = new HashMap<>();
        data.put("borrower_details", borrowerDetails);
        data.put("co_borrower_details", coBorrowerList);
        data.put("employment_details", employmentDetails);
        data.put("loan_details", loanDetails);

        payload.put("data", data);

        Map<String, String> businessProfile = new HashMap<>();
        businessProfile.put("product", product);
        businessProfile.put("business_model", businessModel);
        businessProfile.put("industry", "Fashion Apparel");
        payload.put("business_profile", businessProfile);

        return payload;
    }
}
