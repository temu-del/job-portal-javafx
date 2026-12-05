package com.jobportal.controller;

import com.jobportal.dao.DatabaseConnection;
import com.jobportal.model.ApplicationItem;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EmployerDashboardController {

    @FXML private Label welcomeLabel;
    @FXML private TextField jobTitleField;
    @FXML private TextField jobLocationField;
    @FXML private TextField jobSalaryField;
    @FXML private TextArea jobDescriptionArea;

    @FXML private TableView<PostedJobRow> postedJobsTable;
    @FXML private TableColumn<PostedJobRow, Integer> jobIdColumn;
    @FXML private TableColumn<PostedJobRow, String> jobTitleColumn;
    @FXML private TableColumn<PostedJobRow, String> jobLocationColumn;
    @FXML private TableColumn<PostedJobRow, String> jobSalaryColumn;
    @FXML private TableColumn<PostedJobRow, String> jobDescriptionColumn;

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
    private Integer selectedJobId = null;

    private final ObservableList<PostedJobRow> postedJobsList = FXCollections.observableArrayList();
    private final ObservableList<ApplicationItem> applicationList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (jobIdColumn != null) {
            jobIdColumn.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getJobId()).asObject());
        }
        if (jobTitleColumn != null) {
            jobTitleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        }
        if (jobLocationColumn != null) {
            jobLocationColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLocation()));
        }
        if (jobSalaryColumn != null) {
            jobSalaryColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getSalary()));
        }
        if (jobDescriptionColumn != null) {
            jobDescriptionColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        }
        if (postedJobsTable != null) {
            postedJobsTable.setItems(postedJobsList);
            postedJobsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldJob, selected) -> {
                if (selected != null) {
                    selectedJobId = selected.getJobId();
                    if (jobTitleField != null) jobTitleField.setText(selected.getTitle());
                    if (jobLocationField != null) jobLocationField.setText(selected.getLocation());
                    if (jobSalaryField != null) jobSalaryField.setText(selected.getSalary());
                    if (jobDescriptionArea != null) jobDescriptionArea.setText(selected.getDescription());
                }
            });
        }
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

        loadPostedJobs();
        loadApplications();
    }

    public void setUsername(String username) {
        this.username = username;
        updateWelcomeText();
    }

    public void setEmployerSession(int employerId, String username) {
        this.employerId = employerId;
        this.username = username;
        updateWelcomeText();
        loadPostedJobs();
        loadApplications();
    }

    public void setUserData(int userId, String username) {
        setEmployerSession(userId, username);
    }

    private void updateWelcomeText() {
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + username + " (Employer)");
        }
    }

    @FXML
    public void handleClearJobForm() {
        selectedJobId = null;
        if (jobTitleField != null) jobTitleField.clear();
        if (jobLocationField != null) jobLocationField.clear();
        if (jobSalaryField != null) jobSalaryField.clear();
        if (jobDescriptionArea != null) jobDescriptionArea.clear();
        if (postedJobsTable != null) postedJobsTable.getSelectionModel().clearSelection();
    }

    @FXML
    public void handleRefreshJobs() {
        loadPostedJobs();
        setStatus("Posted jobs refreshed.", "-fx-text-fill: #0275d8;");
    }

    @FXML
    public void handlePostJob() {
        String title = jobTitleField != null ? jobTitleField.getText().trim() : "";
        String location = jobLocationField != null ? jobLocationField.getText().trim() : "";
        String salary = jobSalaryField != null ? jobSalaryField.getText().trim() : "";
        String description = jobDescriptionArea != null ? jobDescriptionArea.getText().trim() : "";

        if (title.isEmpty() || description.isEmpty()) {
            setStatus("Please enter at least Job Title and Description!", "-fx-text-fill: red;");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "jobs");
            StringBuilder sql = new StringBuilder("INSERT INTO jobs (");
            StringBuilder vals = new StringBuilder(" VALUES (");
            List<Object> params = new ArrayList<>();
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
                    handleClearJobForm();
                    setStatus("Job posted successfully!", "-fx-text-fill: #2e8b57;");
                    loadPostedJobs();
                    loadApplications();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatus("Failed to post job: " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    @FXML
    public void handleUpdateJob() {
        PostedJobRow selected = postedJobsTable != null ? postedJobsTable.getSelectionModel().getSelectedItem() : null;
        int targetJobId = selected != null ? selected.getJobId() : (selectedJobId != null ? selectedJobId : 0);

        if (targetJobId <= 0) {
            setStatus("Please select a posted job from 'My Posted Jobs' to update!", "-fx-text-fill: red;");
            return;
        }

        String title = jobTitleField != null ? jobTitleField.getText().trim() : "";
        String location = jobLocationField != null ? jobLocationField.getText().trim() : "";
        String salary = jobSalaryField != null ? jobSalaryField.getText().trim() : "";
        String description = jobDescriptionArea != null ? jobDescriptionArea.getText().trim() : "";

        if (title.isEmpty() || description.isEmpty()) {
            setStatus("Job title and description cannot be empty!", "-fx-text-fill: red;");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "jobs");
            String idCol = cols.contains("job_id") ? "job_id" : (cols.contains("id") ? "id" : null);
            String titleCol = cols.contains("title") ? "title" : (cols.contains("job_title") ? "job_title" : null);

            if (idCol == null || titleCol == null) {
                setStatus("Jobs table is missing id or title column!", "-fx-text-fill: red;");
                return;
            }

            List<String> setClauses = new ArrayList<>();
            List<Object> params = new ArrayList<>();

            setClauses.add(titleCol + " = ?");
            params.add(title);

            if (cols.contains("description")) {
                setClauses.add("description = ?");
                params.add(description);
            }
            if (cols.contains("location")) {
                setClauses.add("location = ?");
                params.add(location);
            }
            if (cols.contains("salary")) {
                setClauses.add("salary = ?");
                params.add(salary);
            }
StringBuilder sql = new StringBuilder("UPDATE jobs SET ");
            sql.append(String.join(", ", setClauses));
            sql.append(" WHERE ").append(idCol).append(" = ?");
            params.add(targetJobId);

            String ownerCol = cols.contains("employer_id") ? "employer_id" : (cols.contains("user_id") ? "user_id" : null);
            if (employerId > 0 && ownerCol != null) {
                sql.append(" AND ").append(ownerCol).append(" = ?");
                params.add(employerId);
            }

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    pstmt.setObject(i + 1, params.get(i));
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    setStatus("Job #" + targetJobId + " updated successfully!", "-fx-text-fill: #2e8b57;");
                    loadPostedJobs();
                    loadApplications();
                } else {
                    setStatus("No job updated (check job ownership).", "-fx-text-fill: red;");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatus("Failed to update job: " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    @FXML
    public void handleDeleteJob() {
        PostedJobRow selected = postedJobsTable != null ? postedJobsTable.getSelectionModel().getSelectedItem() : null;
        int targetJobId = selected != null ? selected.getJobId() : (selectedJobId != null ? selectedJobId : 0);

        if (targetJobId <= 0) {
            setStatus("Please select a posted job from 'My Posted Jobs' to delete!", "-fx-text-fill: red;");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "jobs");
            String idCol = cols.contains("job_id") ? "job_id" : (cols.contains("id") ? "id" : null);
            if (idCol == null) {
                setStatus("Jobs table is missing id column!", "-fx-text-fill: red;");
                return;
            }

            StringBuilder sql = new StringBuilder("DELETE FROM jobs WHERE ").append(idCol).append(" = ?");
            List<Object> params = new ArrayList<>();
            params.add(targetJobId);

            String ownerCol = cols.contains("employer_id") ? "employer_id" : (cols.contains("user_id") ? "user_id" : null);
            if (employerId > 0 && ownerCol != null) {
                sql.append(" AND ").append(ownerCol).append(" = ?");
                params.add(employerId);
            }

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    pstmt.setObject(i + 1, params.get(i));
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    handleClearJobForm();
                    setStatus("Job #" + targetJobId + " deleted successfully!", "-fx-text-fill: #2e8b57;");
                    loadPostedJobs();
                    loadApplications();
                } else {
                    setStatus("Could not delete job (may have linked applications or different owner).", "-fx-text-fill: red;");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatus("Failed to delete job: " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    private void loadPostedJobs() {
        if (postedJobsTable == null) {
            return;
        }
        postedJobsList.clear();

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "jobs");
            if (cols.isEmpty()) {
                return;
            }
String idCol = cols.contains("job_id") ? "job_id" : (cols.contains("id") ? "id" : null);
            String titleCol = cols.contains("title") ? "title" : (cols.contains("job_title") ? "job_title" : null);
            String locCol = cols.contains("location") ? "location" : null;
            String salCol = cols.contains("salary") ? "salary" : null;
            String descCol = cols.contains("description") ? "description" : null;
            String ownerCol = cols.contains("employer_id") ? "employer_id" : (cols.contains("user_id") ? "user_id" : null);

            StringBuilder sql = new StringBuilder("SELECT * FROM jobs");
            List<Object> params = new ArrayList<>();
            if (employerId > 0 && ownerCol != null) {
                sql.append(" WHERE ").append(ownerCol).append(" = ?");
                params.add(employerId);
            }
            if (idCol != null) {
                sql.append(" ORDER BY ").append(idCol).append(" DESC");
            }

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < params.size(); i++) {
                    pstmt.setObject(i + 1, params.get(i));
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        int jId = idCol != null ? rs.getInt(idCol) : 0;
                        String t = titleCol != null && rs.getString(titleCol) != null ? rs.getString(titleCol) : "";
                        String loc = locCol != null && rs.getString(locCol) != null ? rs.getString(locCol) : "";
                        String sal = salCol != null && rs.getString(salCol) != null ? rs.getString(salCol) : "";
                        String desc = descCol != null && rs.getString(descCol) != null ? rs.getString(descCol) : "";
                        postedJobsList.add(new PostedJobRow(jId, t, loc, sal, desc));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatus("Failed to load posted jobs!", "-fx-text-fill: red;");
        }
    }

    private void appendCol(StringBuilder sql, StringBuilder vals, String col, List<Object> params, Object val) {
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
        setStatus("Applications refreshed.", "-fx-text-fill: #0275d8;");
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
            setStatus("Please select an application first!", "-fx-text-fill: red;");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "applications");
            String idCol = cols.contains("application_id") ? "application_id"
                    : (cols.contains("id") ? "id" : null);
            String statusCol = cols.contains("status") ? "status" : null;

            if (idCol == null || statusCol == null) {
                setStatus("Applications table missing id or status column!", "-fx-text-fill: red;");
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
                    setStatus(
                            "Application #" + selected.getApplicationId() + " marked as " + newStatus + "!",
                            "approved".equals(newStatus) ? "-fx-text-fill: #2e8b57;" : "-fx-text-fill: #d9534f;"
                    );
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            setStatus("Failed to update application status!", "-fx-text-fill: red;");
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
            setStatus("Failed to load applications!", "-fx-text-fill: red;");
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

    private void setStatus(String msg, String style) {
        if (statusLabel != null) {
            statusLabel.setStyle(style);
            statusLabel.setText(msg);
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
public static class PostedJobRow {
        private final int jobId;
        private final String title;
        private final String location;
        private final String salary;
        private final String description;

        public PostedJobRow(int jobId, String title, String location, String salary, String description) {
            this.jobId = jobId;
            this.title = title;
            this.location = location;
            this.salary = salary;
            this.description = description;
        }

        public int getJobId() { return jobId; }
        public String getTitle() { return title; }
        public String getLocation() { return location; }
        public String getSalary() { return salary; }
        public String getDescription() { return description; }
    }
}