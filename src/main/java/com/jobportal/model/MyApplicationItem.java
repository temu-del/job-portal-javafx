package com.jobportal.model;

public class MyApplicationItem {
    private int applicationId;
    private String jobTitle;
    private String location;
    private String salary;
    private String cvTitle;
    private String status;

    public MyApplicationItem() {
    }

    public MyApplicationItem(int applicationId, String jobTitle, String location,
                             String salary, String cvTitle, String status) {
        this.applicationId = applicationId;
        this.jobTitle = jobTitle;
        this.location = location;
        this.salary = salary;
        this.cvTitle = cvTitle;
        this.status = status;
    }

    public int getApplicationId() {
        return applicationId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getLocation() {
        return location;
    }

    public String getSalary() {
        return salary;
    }

    public String getCvTitle() {
        return cvTitle;
    }

    public String getStatus() {
        return status;
    }
}