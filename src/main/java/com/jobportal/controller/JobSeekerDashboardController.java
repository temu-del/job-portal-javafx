package com.jobportal.controller;

import com.jobportal.dao.DatabaseConnection;
import com.jobportal.model.MyApplicationItem;
import com.jobportal.model.job;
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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class JobSeekerDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private TableView<job> jobsTable;
    @FXML private TableColumn<job, Integer> jobIdColumn;
    @FXML private TableColumn<job, String> jobTitleColumn;
    @FXML private TableColumn<job, String> jobLocationColumn;
    @FXML private TableColumn<job, String> jobSalaryColumn;
    @FXML private TextArea jobDetailsArea;
    @FXML private TextField cvTitleField;
    @FXML private TextArea cvContentArea;

    @FXML private TableView<MyApplicationItem> myApplicationsTable;
    @FXML private TableColumn<MyApplicationItem, Integer> myAppIdColumn;
    @FXML private TableColumn<MyApplicationItem, String> myAppJobTitleColumn;
    @FXML private TableColumn<MyApplicationItem, String> myAppLocationColumn;
    @FXML private TableColumn<MyApplicationItem, String> myAppCvColumn;
    @FXML private TableColumn<MyApplicationItem, String> myAppStatusColumn;
    @FXML private Label statusLabel;

    private int jobSeekerId;
    private Integer latestCvId = null;
    private String username = "Job Seeker";
    private final ObservableList<job> jobList = FXCollections.observableArrayList();
    private final ObservableList<MyApplicationItem> myApplicationList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (jobIdColumn != null) {
            jobIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        }
        if (jobTitleColumn != null) {
            jobTitleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        }
        if (jobLocationColumn != null) {
            jobLocationColumn.setCellValueFactory(new PropertyValueFactory<>("location"));
        }
        if (jobSalaryColumn != null) {
            jobSalaryColumn.setCellValueFactory(new PropertyValueFactory<>("salary"));
        }

        if (myAppIdColumn != null) {
            myAppIdColumn.setCellValueFactory(new PropertyValueFactory<>("applicationId"));
        }
        if (myAppJobTitleColumn != null) {
            myAppJobTitleColumn.setCellValueFactory(new PropertyValueFactory<>("jobTitle"));
        }
        if (myAppLocationColumn != null) {
            myAppLocationColumn.setCellValueFactory(new PropertyValueFactory<>("location"));
        }
        if (myAppCvColumn != null) {
            myAppCvColumn.setCellValueFactory(new PropertyValueFactory<>("cvTitle"));
        }
        if (myAppStatusColumn != null) {
            myAppStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        }

        if (jobsTable != null) {
            jobsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldJob, newJob) -> {
                if (newJob != null && jobDetailsArea != null) {
                    jobDetailsArea.setText(newJob.getDescription());
                } else if (jobDetailsArea != null) {
                    jobDetailsArea.clear();
                }
            });
        }

        loadAvailableJobs();
        loadMyApplications();
    }

    public void setUsername(String username) {
        this.username = username;
        updateWelcomeText();
    }
    public void setUserData(int userId, String username) {
        this.jobSeekerId = userId;
        this.username = username;
        updateWelcomeText();
        loadLatestCvId();
        loadAvailableJobs();
        loadMyApplications();
    }

    private void updateWelcomeText() {
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + username + " (Job Seeker)");
        }
    }

    @FXML
    public void handleRefreshJobs() {
        loadAvailableJobs();
        loadMyApplications();
    }

    @FXML
    public void handleSaveCv() {
        String title = cvTitleField != null ? cvTitleField.getText().trim() : "";
        String content = cvContentArea != null ? cvContentArea.getText().trim() : "";

        if (title.isEmpty() || content.isEmpty()) {
            if (statusLabel != null) {
                statusLabel.setText("Please enter both CV Title and CV Content!");
            }
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "cvs");
            List<String> colNames = new ArrayList<>();
            List<Object> values = new ArrayList<>();

            if (jobSeekerId > 0) {
                if (cols.contains("user_id")) {
                    colNames.add("user_id");
                    values.add(jobSeekerId);
                } else if (cols.contains("job_seeker_id")) {
                    colNames.add("job_seeker_id");
                    values.add(jobSeekerId);
                }
            }

            if (cols.contains("cv_title")) {
                colNames.add("cv_title");
                values.add(title);
            } else if (cols.contains("title")) {
                colNames.add("title");
                values.add(title);
            }

            if (cols.contains("cv_content")) {
                colNames.add("cv_content");
                values.add(content);
            } else if (cols.contains("content")) {
                colNames.add("content");
                values.add(content);
            }

            if (colNames.isEmpty()) {
                if (statusLabel != null) {
                    statusLabel.setText("No matching columns found in cvs table!");
                }
                return;
            }

            StringBuilder sql = new StringBuilder("INSERT INTO cvs (");
            StringBuilder placeholders = new StringBuilder(" VALUES (");
            for (int i = 0; i < colNames.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                    placeholders.append(", ");
                }
                sql.append(colNames.get(i));
                placeholders.append("?");
            }
            sql.append(")").append(placeholders).append(")");

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString(), Statement.RETURN_GENERATED_KEYS)) {
                for (int i = 0; i < values.size(); i++) {
                    pstmt.setObject(i + 1, values.get(i));
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (keys.next()) {
                            latestCvId = keys.getInt(1);
                        }
                    }
                    if (statusLabel != null) {
                        statusLabel.setText("CV saved successfully! (CV ID: " + latestCvId + ")");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to save CV!");
            }
        }
    }

    private void loadLatestCvId() {
    if (jobSeekerId <= 0) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "cvs");
            String idCol = cols.contains("cv_id") ? "cv_id" : (cols.contains("id") ? "id" : null);
            String userCol = cols.contains("user_id") ? "user_id" : (cols.contains("job_seeker_id") ? "job_seeker_id" : null);

            if (idCol == null || userCol == null) {
                return;
            }

            String sql = "SELECT " + idCol + " FROM cvs WHERE " + userCol + " = ? ORDER BY " + idCol + " DESC LIMIT 1";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, jobSeekerId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        latestCvId = rs.getInt(1);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void loadAvailableJobs() {
        if (jobsTable == null) {
            return;
        }
        jobList.clear();
        String sql = "SELECT * FROM jobs";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            Set<String> cols = getTableColumns(conn, "jobs");
            while (rs.next()) {
                int id = cols.contains("job_id") ? rs.getInt("job_id")
                        : (cols.contains("id") ? rs.getInt("id") : 0);
                String title = cols.contains("title") ? rs.getString("title")
                        : (cols.contains("job_title") ? rs.getString("job_title") : "");
                String description = cols.contains("description") ? rs.getString("description") : "";
                String location = cols.contains("location") ? rs.getString("location") : "";
                String salary = cols.contains("salary") ? rs.getString("salary") : "";

                jobList.add(new job(id, title, description, location, salary));
            }
            jobsTable.setItems(jobList);
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to load available jobs!");
            }
        }
    }

    private void loadMyApplications() {
        if (myApplicationsTable == null) {
            return;
        }
        myApplicationList.clear();

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> appCols = getTableColumns(conn, "applications");
            if (appCols.isEmpty()) {
                return;
            }

            Map<Integer, String[]> jobMap = loadJobDetailsMap(conn);
            Map<Integer, String> cvTitleMap = loadCvTitleMap(conn);

            String appIdCol = appCols.contains("application_id") ? "application_id"
                    : (appCols.contains("id") ? "id" : null);
            String jobIdCol = appCols.contains("job_id") ? "job_id" : null;
            String userIdCol = appCols.contains("user_id") ? "user_id"
                    : (appCols.contains("job_seeker_id") ? "job_seeker_id"
                    : (appCols.contains("seeker_id") ? "seeker_id" : null));
            String cvIdCol = appCols.contains("cv_id") ? "cv_id" : null;
            String statusCol = appCols.contains("status") ? "status" : null;

            StringBuilder sql = new StringBuilder("SELECT * FROM applications");
            boolean filterByUser = (jobSeekerId > 0 && userIdCol != null);
            if (filterByUser) {
                sql.append(" WHERE ").append(userIdCol).append(" = ?");
            }
            if (appIdCol != null) {
                sql.append(" ORDER BY ").append(appIdCol).append(" DESC");
            }
try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                if (filterByUser) {
                    pstmt.setInt(1, jobSeekerId);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        int appId = appIdCol != null ? rs.getInt(appIdCol) : 0;
                        int jobId = jobIdCol != null ? rs.getInt(jobIdCol) : 0;
                        int cvId = cvIdCol != null ? rs.getInt(cvIdCol) : 0;
                        String status = statusCol != null && rs.getString(statusCol) != null
                                ? rs.getString(statusCol) : "pending";

                        String[] jInfo = jobMap.getOrDefault(jobId, new String[]{"Job #" + jobId, "", ""});
                        String cvTitle = cvId > 0 ? cvTitleMap.getOrDefault(cvId, "CV #" + cvId) : "None";

                        myApplicationList.add(new MyApplicationItem(
                                appId, jInfo[0], jInfo[1], jInfo[2], cvTitle, status
                        ));
                    }
                }
            }

            myApplicationsTable.setItems(myApplicationList);
            if (statusLabel != null && !myApplicationList.isEmpty()) {
                long hiredCount = myApplicationList.stream()
                        .filter(a -> "approved".equalsIgnoreCase(a.getStatus()) || "hired".equalsIgnoreCase(a.getStatus()))
                        .count();
                if (hiredCount > 0) {
                    statusLabel.setText("Good news! You have " + hiredCount + " approved application(s).");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Map<Integer, String[]> loadJobDetailsMap(Connection conn) {
        Map<Integer, String[]> map = new HashMap<>();
        Set<String> cols = getTableColumns(conn, "jobs");
        String idCol = cols.contains("job_id") ? "job_id" : (cols.contains("id") ? "id" : null);
        String titleCol = cols.contains("title") ? "title" : (cols.contains("job_title") ? "job_title" : null);
        if (idCol == null || titleCol == null) return map;

        String locCol = cols.contains("location") ? "location" : "''";
        String salCol = cols.contains("salary") ? "salary" : "''";
        String sql = "SELECT " + idCol + ", " + titleCol + ", " + locCol + ", " + salCol + " FROM jobs";

        try (PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), new String[]{
                        rs.getString(2) != null ? rs.getString(2) : "",
                        rs.getString(3) != null ? rs.getString(3) : "",
                        rs.getString(4) != null ? rs.getString(4) : ""
                });
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private Map<Integer, String> loadCvTitleMap(Connection conn) {
        Map<Integer, String> map = new HashMap<>();
        Set<String> cols = getTableColumns(conn, "cvs");
        String idCol = cols.contains("cv_id") ? "cv_id" : (cols.contains("id") ? "id" : null);
        String titleCol = cols.contains("cv_title") ? "cv_title" : (cols.contains("title") ? "title" : null);
        if (idCol == null || titleCol == null) return map;

        try (PreparedStatement pstmt = conn.prepareStatement("SELECT " + idCol + ", " + titleCol + " FROM cvs");
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), rs.getString(2));
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    @FXML
    public void handleApplyJob() {
    if (jobsTable == null) {
            return;
        }
        job selectedJob = jobsTable.getSelectionModel().getSelectedItem();
        if (selectedJob == null) {
            if (statusLabel != null) {
                statusLabel.setText("Please select a job from the table first!");
            }
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            Set<String> cols = getTableColumns(conn, "applications");
            List<String> colNames = new ArrayList<>();
            List<Object> values = new ArrayList<>();

            if (cols.contains("job_id")) {
                colNames.add("job_id");
                values.add(selectedJob.getId());
            }

            if (jobSeekerId > 0) {
                if (cols.contains("user_id")) {
                    colNames.add("user_id");
                    values.add(jobSeekerId);
                } else if (cols.contains("job_seeker_id")) {
                    colNames.add("job_seeker_id");
                    values.add(jobSeekerId);
                } else if (cols.contains("seeker_id")) {
                    colNames.add("seeker_id");
                    values.add(jobSeekerId);
                }
            }

            if (cols.contains("cv_id")) {
                colNames.add("cv_id");
                values.add(latestCvId);
            }

            if (cols.contains("status")) {
                colNames.add("status");
                values.add("pending");
            }

            if (colNames.isEmpty()) {
                if (statusLabel != null) {
                    statusLabel.setText("No matching columns found in applications table!");
                }
                return;
            }

            StringBuilder sql = new StringBuilder("INSERT INTO applications (");
            StringBuilder placeholders = new StringBuilder(" VALUES (");
            for (int i = 0; i < colNames.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                    placeholders.append(", ");
                }
                sql.append(colNames.get(i));
                placeholders.append("?");
            }
            sql.append(")").append(placeholders).append(")");

            try (PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
                for (int i = 0; i < values.size(); i++) {
                    pstmt.setObject(i + 1, values.get(i));
                }
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    loadMyApplications();
                    if (statusLabel != null) {
                        String cvInfo = latestCvId != null ? " with CV ID #" + latestCvId : "";
                        statusLabel.setText("Applied for \"" + selectedJob.getTitle() + "\"" + cvInfo + " successfully!");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setText("Failed to submit application!");
            }
        }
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