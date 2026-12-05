package com.jobportal.model;

public class ApplicationItem {
    private int applicationId;
    private int jobId;
    private String jobTitle;
    private int applicantId;
    private String applicantName;
    private String cvTitle;
    private String cvContent;
    private String status;

    public ApplicationItem() {
    }

    public ApplicationItem(int applicationId, int jobId, String jobTitle,
                           int applicantId, String applicantName,
                           String cvTitle, String cvContent, String status) {
        this.applicationId = applicationId;
        this.jobId = jobId;
        this.jobTitle = jobTitle;
        this.applicantId = applicantId;
        this.applicantName = applicantName;
        this.cvTitle = cvTitle;
        this.cvContent = cvContent;
        this.status = status;
    }

    public int getApplicationId() {
        return applicationId;
    }

    public int getJobId() {
        return jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public int getApplicantId() {
        return applicantId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public String getCvTitle() {
        return cvTitle;
    }

    public String getCvContent() {
        return cvContent;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}