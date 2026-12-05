package com.jobportal.controller;

import com.jobportal.dao.DatabaseConnection;
import com.jobportal.model.ApplicationItem;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class EmployerDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private TextField jobTitleField;
    @FXML private TextField jobLocationField;
    @FXML private TextField jobSalaryField;
    @FXML private TextArea jobDescriptionArea;

    @FXML private TableView<ApplicationItem> applicationsTable;
    @FXML private TableColumn<ApplicationItem, Integer> appIdColumn;
    @FXML private TableColumn<ApplicationItem, String> appJobTitleColumn;
    @FXML private TableColumn<ApplicationItem, String> applicantNameColumn;
    @FXML private TableColumn<ApplicationItem, String> cvTitleColumn;
    @FXML private TableColumn<ApplicationItem, String> appStatusColumn;
    @FXML private TextArea cvViewerArea;
    @FXML private Label statusLabel;

    private int employerId;
    private String username = "Employer";
    private final ObservableList<ApplicationItem> applicationList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (appIdColumn != null) {
            appIdColumn.setCellValueFactory(new PropertyValueFactory<>("applicationId"));
        }
        if (appJobTitleColumn != null) {
            appJobTitleColumn.setCellValueFactory(new PropertyValueFactory<>("jobTitle"));
        }
        if (applicantNameColumn != null) {
            applicantNameColumn.setCellValueFactory(new PropertyValueFactory<>("applicantName"));
        }
        if (cvTitleColumn != null) {
            cvTitleColumn.setCellValueFactory(new PropertyValueFactory<>("cvTitle"));
        }
        if (appStatusColumn != null) {
            appStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        }

        if (applicationsTable != null) {
            applicationsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldItem, selected) -> {
                if (cvViewerArea != null) {
                    if (selected != null) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("Applicant: ").append(selected.getApplicantName())
                          .append(" (ID: ").append(selected.getApplicantId()).append(")\n");
                        sb.append("Job: ").append(selected.getJobTitle()).append("\n");
                        sb.append("Status: ").append(selected.getStatus()).append("\n");
                        sb.append("CV Title: ").append(selected.getCvTitle()).append("\n");
                        sb.append("--------------------------------------------------\n");
                        sb.append(selected.getCvContent().isEmpty() ? "(No CV text saved)" : selected.getCvContent());
                        cvViewerArea.setText(sb.toString());
                    } else {
                        cvViewerArea.clear();
                    }
                }
            });
        }

        loadApplications();
    }

    public void setUsername(String username) {
        this.username = username;
        updateWelcomeText();
    }

    public void setUserData(int userId, String username) {
        this.employerId = userId;
        this.username = username;
        updateWelcomeText();
        loadApplications();
    }
    private void updateWelcomeText() {
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + username + " (Employer)");
        }
    }

    @FXML
    public void handlePostJob() {
        String title = jobTitleField != null ? jobTitleField.getText().trim() : "";
        String location = jobLocationField != null ? jobLocationField.getText().trim() : "";
        String salary = jobSalaryField != null ? jobSalaryField.getText().trim() : "";
        String description = jobDescriptionArea != null ? jobDescriptionArea.getText().trim() : "";

        if (title.isEmpty() || description.isEmpty()) {
            if (statusLabel != null) {
                statusLabel.setText("Please enter at least Job Title and Description!");
            }
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "jobs");
            StringBuilder sql = new StringBuilder("INSERT INTO jobs (");
            StringBuilder vals = new StringBuilder(" VALUES (");
            java.util.List<Object> params = new java.util.ArrayList<>();

            String titleCol = cols.contains("title") ? "title" : (cols.contains("job_title") ? "job_title" : null);
            if (titleCol != null) {
                sql.append(titleCol);
                vals.append("?");
                params.add(title);
            }
            if (cols.contains("description")) {
                appendCol(sql, vals, "description", params, description);
            }
            if (cols.contains("location")) {
                appendCol(sql, vals, "location", params, location);
            }
            if (cols.contains("salary")) {
                appendCol(sql, vals, "salary", params, salary);
            }
            if (employerId > 0) {
                if (cols.contains("employer_id")) {
                    appendCol(sql, vals, "employer_id", params, employerId);
                } else if (cols.contains("user_id")) {
                    appendCol(sql, vals, "user_id", params, employerId);
                }
            }

            sql.append(")").append(vals).append(")");

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    pstmt.setObject(i + 1, params.get(i));
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    if (jobTitleField != null) jobTitleField.clear();
                    if (jobLocationField != null) jobLocationField.clear();
                    if (jobSalaryField != null) jobSalaryField.clear();
                    if (jobDescriptionArea != null) jobDescriptionArea.clear();
                    if (statusLabel != null) {
                        statusLabel.setText("Job posted successfully!");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to post job!");
            }
        }
    }

    private void appendCol(StringBuilder sql, StringBuilder vals, String col, java.util.List<Object> params, Object val) {
        if (!params.isEmpty()) {
            sql.append(", ");
            vals.append(", ");
        }
        sql.append(col);
        vals.append("?");
        params.add(val);
    }

    @FXML
    public void handleRefreshApplications() {
        loadApplications();
    }

    @FXML
    public void handleApproveApplication() {
        updateSelectedApplicationStatus("approved");
    }

    @FXML
    public void handleRejectApplication() {
        updateSelectedApplicationStatus("rejected");
    }

    private void updateSelectedApplicationStatus(String newStatus) {
        if (applicationsTable == null) {
            return;
        }
        ApplicationItem selected = applicationsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            if (statusLabel != null) {
                statusLabel.setText("Please select an application first!");
            }
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "applications");
            String idCol = cols.contains("application_id") ? "application_id"
                    : (cols.contains("id") ? "id" : null);
            String statusCol = cols.contains("status") ? "status" : null;

            if (idCol == null || statusCol == null) {
                if (statusLabel != null) {
                    statusLabel.setText("Applications table missing id or status column!");
                }
                return;
            }

            String sql = "UPDATE applications SET " + statusCol + " = ? WHERE " + idCol + " = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, newStatus);
                pstmt.setInt(2, selected.getApplicationId());
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    selected.setStatus(newStatus);
                    applicationsTable.refresh();
                    if (statusLabel != null) {
                        statusLabel.setText("Application #" + selected.getApplicationId() + " marked as " + newStatus + "!");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to update application status!");
            }
        }
    }

    private void loadApplications() {
        if (applicationsTable == null) {
            return;
        }
        applicationList.clear();

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> appCols = getTableColumns(conn, "applications");
            if (appCols.isEmpty()) {
                return;
            }

            Map<Integer, String> jobTitles = loadJobTitles(conn);
            Map<Integer, String> userNames = loadUserNames(conn);
            Map<Integer, String[]> cvMap = loadCvs(conn);

            String appIdCol = appCols.contains("application_id") ? "application_id"
                    : (appCols.contains("id") ? "id" : null);
            String jobIdCol = appCols.contains("job_id") ? "job_id" : null;
            String userIdCol = appCols.contains("user_id") ? "user_id"
                    : (appCols.contains("job_seeker_id") ? "job_seeker_id"
                    : (appCols.contains("seeker_id") ? "seeker_id" : null));
            String cvIdCol = appCols.contains("cv_id") ? "cv_id" : null;
            String statusCol = appCols.contains("status") ? "status" : null;

            String sql = "SELECT * FROM applications";
            if (appIdCol != null) {
                sql += " ORDER BY " + appIdCol + " DESC";
            }

            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {
                    int appId = appIdCol != null ? rs.getInt(appIdCol) : 0;
                    int jobId = jobIdCol != null ? rs.getInt(jobIdCol) : 0;
                    int applicantId = userIdCol != null ? rs.getInt(userIdCol) : 0;
                    int cvId = cvIdCol != null ? rs.getInt(cvIdCol) : 0;
                    String status = statusCol != null && rs.getString(statusCol) != null
                            ? rs.getString(statusCol) : "pending";

                    String jobTitle = jobTitles.getOrDefault(jobId, "Job #" + jobId);
                    String applicantName = userNames.getOrDefault(applicantId, "User #" + applicantId);
                    String cvTitle = "No CV";
                    String cvContent = "";
                    if (cvId > 0 && cvMap.containsKey(cvId)) {
                        cvTitle = cvMap.get(cvId)[0];
                        cvContent = cvMap.get(cvId)[1];
                    }

                    applicationList.add(new ApplicationItem(
                            appId, jobId, jobTitle, applicantId, applicantName, cvTitle, cvContent, status
                    ));
                }
            }

            applicationsTable.setItems(applicationList);
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to load applications!");
            }
        }
    }

    private Map<Integer, String> loadJobTitles(Connection conn) {
        Map<Integer, String> map = new HashMap<>();
        Set<String> cols = getTableColumns(conn, "jobs");
        String idCol = cols.contains("job_id") ? "job_id" : (cols.contains("id") ? "id" : null);
        String titleCol = cols.contains("title") ? "title" : (cols.contains("job_title") ? "job_title" : null);
        if (idCol == null || titleCol == null) return map;

        try (PreparedStatement pstmt = conn.prepareStatement("SELECT " + idCol + ", " + titleCol + " FROM jobs");
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), rs.getString(2));
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private Map<Integer, String> loadUserNames(Connection conn) {
        Map<Integer, String> map = new HashMap<>();
        Set<String> cols = getTableColumns(conn, "users");
        String idCol = cols.contains("user_id") ? "user_id" : (cols.contains("id") ? "id" : null);
        String nameCol = cols.contains("username") ? "username"
                : (cols.contains("name") ? "name" : (cols.contains("email") ? "email" : null));
        if (idCol == null || nameCol == null) return map;

        try (PreparedStatement pstmt = conn.prepareStatement("SELECT " + idCol + ", " + nameCol + " FROM users");
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), rs.getString(2));
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private Map<Integer, String[]> loadCvs(Connection conn) {
        Map<Integer, String[]> map = new HashMap<>();
        Set<String> cols = getTableColumns(conn, "cvs");
        String idCol = cols.contains("cv_id") ? "cv_id" : (cols.contains("id") ? "id" : null);
        String titleCol = cols.contains("cv_title") ? "cv_title" : (cols.contains("title") ? "title" : null);
        String contentCol = cols.contains("cv_content") ? "cv_content" : (cols.contains("content") ? "content" : null);
        if (idCol == null) return map;

        String selectTitle = titleCol != null ? titleCol : "''";
        String selectContent = contentCol != null ? contentCol : "''";
        String sql = "SELECT " + idCol + ", " + selectTitle + ", " + selectContent + " FROM cvs";

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                String t = rs.getString(2) != null ? rs.getString(2) : "CV #" + rs.getInt(1);
                String c = rs.getString(3) != null ? rs.getString(3) : "";
                map.put(rs.getInt(1), new String[]{t, c});
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    @FXML
    public void handleLogout() {
        try {
            Stage stage = (Stage) welcomeLabel.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/login.fxml"));
            stage.setScene(new Scene(loader.load(), 400, 350));
            stage.setTitle("Interactive Job Site - Login");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private Set<String> getTableColumns(Connection conn, String tableName) {
        Set<String> columns = new HashSet<>();
        try {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, tableName, null)) {
                while (rs.next()) {
                    columns.add(rs.getString("COLUMN_NAME").toLowerCase());
                }
            }
        } catch (Exception ignored) {
        }
        return columns;
    }
}