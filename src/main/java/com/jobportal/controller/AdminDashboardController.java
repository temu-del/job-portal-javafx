package com.jobportal.controller;

import com.jobportal.dao.DatabaseConnection;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;

public class AdminDashboardController implements Initializable {

    @FXML private Label welcomeLabel;
    @FXML private TableView<EmployerRow> employersTable;
    @FXML private TableColumn<EmployerRow, Integer> empIdColumn;
    @FXML private TableColumn<EmployerRow, String> empUsernameColumn;
    @FXML private TableColumn<EmployerRow, String> empEmailColumn;
    @FXML private TableColumn<EmployerRow, String> empRoleColumn;
    @FXML private TableColumn<EmployerRow, String> empStatusColumn;
    @FXML private Button approveButton;
    @FXML private Button disapproveButton;
    @FXML private Button refreshButton;
    @FXML private Label statusLabel;

    @FXML private TextField templateTitleField;
    @FXML private ComboBox<String> templateSelector;
    @FXML private TextArea templateContentArea;
    @FXML private Label templateStatusLabel;

    @FXML private TableView<UserRow> usersTable;
    @FXML private TableColumn<UserRow, Integer> userIdColumn;
    @FXML private TableColumn<UserRow, String> userUsernameColumn;
    @FXML private TableColumn<UserRow, String> userEmailColumn;
    @FXML private TableColumn<UserRow, String> userRoleColumn;
    @FXML private TableColumn<UserRow, String> userStatusColumn;
    @FXML private TextField userUsernameField;
    @FXML private TextField userEmailField;
    @FXML private PasswordField userPasswordField;
    @FXML private ComboBox<String> userRoleCombo;
    @FXML private ComboBox<String> userStatusCombo;
    @FXML private Label userCrudStatusLabel;

    @FXML private Label totalUsersLabel;
    @FXML private Label totalEmployersLabel;
    @FXML private Label totalJobSeekersLabel;
    @FXML private Label totalJobsLabel;
    @FXML private Label totalApplicationsLabel;
    @FXML private Label totalCvsLabel;
    @FXML private Label totalTemplatesLabel;
    @FXML private Label systemSummaryStatusLabel;

    private final ObservableList<EmployerRow> employersList = FXCollections.observableArrayList();
    private final ObservableList<UserRow> usersList = FXCollections.observableArrayList();
    private final Map<String, Integer> templateIds = new HashMap<>();
    private Integer selectedTemplateId = null;
    private Integer selectedUserId = null;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        empIdColumn.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getId()).asObject());
        empUsernameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUsername()));
        empEmailColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEmail()));
        empRoleColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRole()));
        empStatusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        employersTable.setItems(employersList);
        userIdColumn.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getId()).asObject());
        userUsernameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUsername()));
        userEmailColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEmail()));
        userRoleColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRole()));
        userStatusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
        usersTable.setItems(usersList);

        if (userRoleCombo != null) {
            userRoleCombo.setItems(FXCollections.observableArrayList("admin", "employer", "job_seeker"));
            userRoleCombo.setValue("job_seeker");
        }
        if (userStatusCombo != null) {
            userStatusCombo.setItems(FXCollections.observableArrayList("pending", "approved", "rejected"));
            userStatusCombo.setValue("approved");
        }

        loadEmployers();
        loadCvTemplates();
        loadAllUsers();
        loadSystemSummary();
    }

    public void setAdminUsername(String username) {
        if (welcomeLabel != null && username != null && !username.isEmpty()) {
            welcomeLabel.setText("Welcome, " + username + " (Admin)");
        }
    }

    @FXML
    public void handleRefreshEmployers() {
        loadEmployers();
        loadCvTemplates();
        loadAllUsers();
        loadSystemSummary();
        if (statusLabel != null) {
            statusLabel.setStyle("-fx-text-fill: #0275d8;");
            statusLabel.setText("Lists refreshed.");
        }
    }

    @FXML
    public void handleRefreshSystemSummary() {
        loadSystemSummary();
        if (systemSummaryStatusLabel != null) {
            systemSummaryStatusLabel.setStyle("-fx-text-fill: #0275d8;");
            systemSummaryStatusLabel.setText("System summary updated.");
        }
    }

    private void loadSystemSummary() {
        int usersCount = countRows("SELECT COUNT(*) FROM users");
        int employersCount = countRows("SELECT COUNT(*) FROM users WHERE role = 'employer'");
        int jobSeekersCount = countRows("SELECT COUNT(*) FROM users WHERE role = 'job_seeker'");
        int jobsCount = countRows("SELECT COUNT(*) FROM jobs");
        int applicationsCount = countRows("SELECT COUNT(*) FROM applications");
        int cvsCount = countRows("SELECT COUNT(*) FROM cvs");
        int templatesCount = countRows("SELECT COUNT(*) FROM cv_templates");

        if (totalUsersLabel != null) totalUsersLabel.setText("Users: " + usersCount);
        if (totalEmployersLabel != null) totalEmployersLabel.setText("Employers: " + employersCount);
        if (totalJobSeekersLabel != null) totalJobSeekersLabel.setText("Job Seekers: " + jobSeekersCount);
        if (totalJobsLabel != null) totalJobsLabel.setText("Jobs: " + jobsCount);
        if (totalApplicationsLabel != null) totalApplicationsLabel.setText("Applications: " + applicationsCount);
        if (totalCvsLabel != null) totalCvsLabel.setText("CVs: " + cvsCount);
        if (totalTemplatesLabel != null) totalTemplatesLabel.setText("CV Templates: " + templatesCount);
    }

    private int countRows(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (systemSummaryStatusLabel != null) {
                systemSummaryStatusLabel.setStyle("-fx-text-fill: red;");
                systemSummaryStatusLabel.setText("Some summary counts could not be loaded (check table names).");
            }
        }
        return 0;
    }
@FXML
    public void handleApproveEmployer() {
        EmployerRow selected = employersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setStyle("-fx-text-fill: red;");
            statusLabel.setText("Please select an employer from the table first!");
            return;
        }

        if ("approved".equalsIgnoreCase(selected.getStatus())) {
            statusLabel.setStyle("-fx-text-fill: #0275d8;");
            statusLabel.setText("Employer '" + selected.getUsername() + "' is already approved.");
            return;
        }

        updateEmployerStatus(selected, "approved",
                "Employer '" + selected.getUsername() + "' approved successfully!",
                "-fx-text-fill: #2e8b57;");
    }

    @FXML
    public void handleDisapproveEmployer() {
        EmployerRow selected = employersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setStyle("-fx-text-fill: red;");
            statusLabel.setText("Please select an employer from the table first!");
            return;
        }

        if ("rejected".equalsIgnoreCase(selected.getStatus())) {
            statusLabel.setStyle("-fx-text-fill: #d9534f;");
            statusLabel.setText("Employer '" + selected.getUsername() + "' is already disapproved.");
            return;
        }

        updateEmployerStatus(selected, "rejected",
                "Employer '" + selected.getUsername() + "' disapproved (rejected)!",
                "-fx-text-fill: #d9534f;");
    }

    private void updateEmployerStatus(EmployerRow selected, String newStatus, String successMessage, String style) {
        String updateSql = "UPDATE users SET status = ? WHERE user_id = ? AND role = 'employer'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(updateSql)) {

            pstmt.setString(1, newStatus);
            pstmt.setInt(2, selected.getId());
            int updated = pstmt.executeUpdate();

            if (updated > 0) {
                statusLabel.setStyle(style);
                statusLabel.setText(successMessage);
                loadEmployers();
                loadAllUsers();
                loadSystemSummary();
            } else {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Failed to update employer status!");
            }
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setStyle("-fx-text-fill: red;");
            statusLabel.setText("Database error while updating employer status!");
        }
    }

    private void loadCvTemplates() {
        if (templateSelector == null) return;
        templateIds.clear();
        templateSelector.getItems().clear();

        String sql = "SELECT template_id, title FROM cv_templates ORDER BY updated_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                String title = rs.getString("title");
                templateIds.put(title, rs.getInt("template_id"));
                templateSelector.getItems().add(title);
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Error loading CV templates!");
            }
        }
    }

    @FXML
    public void handleLoadDefaultTemplate() {
        selectedTemplateId = null;
        if (templateSelector != null) {
            templateSelector.getSelectionModel().clearSelection();
}
        if (templateTitleField != null) {
            templateTitleField.setText("Standard Job Seeker CV");
        }
        if (templateContentArea != null) {
            templateContentArea.setText(
                    "FULL NAME:\n" +
                    "EMAIL:\n" +
                    "PHONE:\n\n" +
                    "PROFESSIONAL SUMMARY:\n\n" +
                    "EDUCATION:\n- Degree / Institution / Year\n\n" +
                    "TECHNICAL SKILLS:\n- Java, JavaFX, MySQL\n\n" +
                    "EXPERIENCE / PROJECTS:\n- Project or Role\n"
            );
        }
        if (templateStatusLabel != null) {
            templateStatusLabel.setStyle("-fx-text-fill: #0275d8;");
            templateStatusLabel.setText("Default template loaded.");
        }
    }

    @FXML
    public void handleSelectTemplate() {
        if (templateSelector == null) return;
        String title = templateSelector.getValue();
        if (title == null || title.isEmpty()) return;

        Integer id = templateIds.get(title);
        if (id == null) return;

        String sql = "SELECT title, content FROM cv_templates WHERE template_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    selectedTemplateId = id;
                    if (templateTitleField != null) {
                        templateTitleField.setText(rs.getString("title"));
                    }
                    if (templateContentArea != null) {
                        templateContentArea.setText(rs.getString("content"));
                    }
                    if (templateStatusLabel != null) {
                        templateStatusLabel.setStyle("-fx-text-fill: #2e8b57;");
                        templateStatusLabel.setText("Loaded template: " + title);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Error reading selected template!");
            }
        }
    }

    @FXML
    public void handleSaveTemplate() {
        String title = templateTitleField != null ? templateTitleField.getText().trim() : "";
        String content = templateContentArea != null ? templateContentArea.getText().trim() : "";

        if (title.isEmpty() || content.isEmpty()) {
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Please enter both template title and content!");
            }
            return;
        }

        String insertSql = "INSERT INTO cv_templates (title, content) VALUES (?, ?)";
        String updateSql = "UPDATE cv_templates SET title = ?, content = ? WHERE template_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(selectedTemplateId == null ? insertSql : updateSql)) {

            pstmt.setString(1, title);
            pstmt.setString(2, content);
            if (selectedTemplateId != null) {
                pstmt.setInt(3, selectedTemplateId);
            }

            pstmt.executeUpdate();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: #2e8b57;");
                templateStatusLabel.setText(selectedTemplateId == null ? "CV template saved!" : "CV template updated!");
            }
            selectedTemplateId = null;
            loadCvTemplates();

loadSystemSummary();
        } catch (Exception e) {
            e.printStackTrace();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Database error while saving CV template!");
            }
        }
    }

    @FXML
    public void handleDeleteTemplate() {
        if (selectedTemplateId == null) {
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Select a saved template from the dropdown first!");
            }
            return;
        }

        String sql = "DELETE FROM cv_templates WHERE template_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, selectedTemplateId);
            pstmt.executeUpdate();
            selectedTemplateId = null;
            if (templateTitleField != null) templateTitleField.clear();
            if (templateContentArea != null) templateContentArea.clear();
            if (templateSelector != null) templateSelector.getSelectionModel().clearSelection();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: #d9534f;");
                templateStatusLabel.setText("CV template deleted.");
            }
            loadCvTemplates();
            loadSystemSummary();
        } catch (Exception e) {
            e.printStackTrace();
            if (templateStatusLabel != null) {
                templateStatusLabel.setStyle("-fx-text-fill: red;");
                templateStatusLabel.setText("Database error while deleting CV template!");
            }
        }
    }

    private void loadAllUsers() {
        usersList.clear();
        String sql = "SELECT user_id, username, email, role, status FROM users ORDER BY user_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("user_id");
                String username = rs.getString("username");
                String email = rs.getString("email");
                String role = rs.getString("role");
                String status = rs.getString("status");
                if (status == null || status.trim().isEmpty()) {
                    status = "pending";
                }
                usersList.add(new UserRow(id, username, email, role, status));
            }
        } catch (Exception e) {
            e.printStackTrace();
            setUserCrudStatus("Failed to load users from database!", "-fx-text-fill: red;");
        }
    }

    @FXML
    public void handleRefreshUsers() {
        loadAllUsers();
        loadEmployers();
        loadSystemSummary();
        setUserCrudStatus("Users list refreshed.", "-fx-text-fill: #0275d8;");
    }

    @FXML
    public void handleSelectUserRow() {
        if (usersTable == null) return;
        UserRow selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        selectedUserId = selected.getId();
        if (userUsernameField != null) userUsernameField.setText(selected.getUsername());
        if (userEmailField != null) userEmailField.setText(selected.getEmail());
        if (userPasswordField != null) userPasswordField.clear();
        if (userRoleCombo != null) userRoleCombo.setValue(selected.getRole());
        if (userStatusCombo != null) userStatusCombo.setValue(selected.getStatus());
        setUserCrudStatus("Selected user ID: " + selectedUserId, "-fx-text-fill: #0275d8;");
    }
@FXML
    public void handleClearUserForm() {
        selectedUserId = null;
        if (usersTable != null) usersTable.getSelectionModel().clearSelection();
        if (userUsernameField != null) userUsernameField.clear();
        if (userEmailField != null) userEmailField.clear();
        if (userPasswordField != null) userPasswordField.clear();
        if (userRoleCombo != null) userRoleCombo.setValue("job_seeker");
        if (userStatusCombo != null) userStatusCombo.setValue("approved");
        setUserCrudStatus("Form cleared.", "-fx-text-fill: #555555;");
    }

    @FXML
    public void handleAddUser() {
        String username = userUsernameField != null ? userUsernameField.getText().trim() : "";
        String email = userEmailField != null ? userEmailField.getText().trim() : "";
        String password = userPasswordField != null ? userPasswordField.getText() : "";
        String role = userRoleCombo != null && userRoleCombo.getValue() != null ? userRoleCombo.getValue() : "job_seeker";
        String status = userStatusCombo != null && userStatusCombo.getValue() != null ? userStatusCombo.getValue() : "approved";

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            setUserCrudStatus("Username, email, and password are required to add a user!", "-fx-text-fill: red;");
            return;
        }

        String sql = "INSERT INTO users (username, email, password, role, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, email);
            pstmt.setString(3, password);
            pstmt.setString(4, role);
            pstmt.setString(5, status);

            pstmt.executeUpdate();
            setUserCrudStatus("User '" + username + "' added successfully!", "-fx-text-fill: #2e8b57;");
            handleClearUserForm();
            loadAllUsers();
            loadEmployers();
            loadSystemSummary();
        } catch (Exception e) {
            e.printStackTrace();
            setUserCrudStatus("Database error while adding user: " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    @FXML
    public void handleUpdateUser() {
        if (selectedUserId == null) {
            setUserCrudStatus("Please select a user row from the table to update!", "-fx-text-fill: red;");
            return;
        }

        String username = userUsernameField != null ? userUsernameField.getText().trim() : "";
        String email = userEmailField != null ? userEmailField.getText().trim() : "";
        String password = userPasswordField != null ? userPasswordField.getText() : "";
        String role = userRoleCombo != null && userRoleCombo.getValue() != null ? userRoleCombo.getValue() : "job_seeker";
        String status = userStatusCombo != null && userStatusCombo.getValue() != null ? userStatusCombo.getValue() : "approved";

        if (username.isEmpty() || email.isEmpty()) {
            setUserCrudStatus("Username and email cannot be empty!", "-fx-text-fill: red;");
            return;
        }

        boolean updatePassword = password != null && !password.isEmpty();
        String sql = updatePassword
                ? "UPDATE users SET username = ?, email = ?, password = ?, role = ?, status = ? WHERE user_id = ?"
                : "UPDATE users SET username = ?, email = ?, role = ?, status = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            int idx = 1;
            pstmt.setString(idx++, username);
            pstmt.setString(idx++, email);
            if (updatePassword) {
                pstmt.setString(idx++, password);
            }
            pstmt.setString(idx++, role);
            pstmt.setString(idx++, status);
            pstmt.setInt(idx, selectedUserId);
int updated = pstmt.executeUpdate();
            if (updated > 0) {
                setUserCrudStatus("User ID " + selectedUserId + " updated successfully!", "-fx-text-fill: #2e8b57;");
                handleClearUserForm();
                loadAllUsers();
                loadEmployers();
                loadSystemSummary();
            } else {
                setUserCrudStatus("No user updated. Check user ID.", "-fx-text-fill: red;");
            }
        } catch (Exception e) {
            e.printStackTrace();
            setUserCrudStatus("Database error while updating user: " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    @FXML
    public void handleDeleteUser() {
        if (selectedUserId == null) {
            setUserCrudStatus("Please select a user row from the table to delete!", "-fx-text-fill: red;");
            return;
        }

        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, selectedUserId);
            int deleted = pstmt.executeUpdate();
            if (deleted > 0) {
                setUserCrudStatus("User ID " + selectedUserId + " deleted!", "-fx-text-fill: #d9534f;");
                handleClearUserForm();
                loadAllUsers();
                loadEmployers();
                loadSystemSummary();
            } else {
                setUserCrudStatus("Failed to delete user!", "-fx-text-fill: red;");
            }
        } catch (Exception e) {
            e.printStackTrace();
            setUserCrudStatus("Cannot delete user (may have linked jobs/CVs/applications): " + e.getMessage(), "-fx-text-fill: red;");
        }
    }

    private void setUserCrudStatus(String msg, String style) {
        if (userCrudStatusLabel != null) {
            userCrudStatusLabel.setStyle(style);
            userCrudStatusLabel.setText(msg);
        }
    }

    @FXML
    public void handleLogout() {
        try {
            Stage stage = (Stage) employersTable.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/login.fxml"));
            Scene scene = new Scene(loader.load(), 400, 350);
            stage.setScene(scene);
            stage.setTitle("Interactive Job Site - Login");
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Failed to return to login page!");
            }
        }
    }

    private void loadEmployers() {
        employersList.clear();
        String sql = "SELECT user_id, username, email, role, status FROM users WHERE role = 'employer' ORDER BY user_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("user_id");
                String username = rs.getString("username");
                String email = rs.getString("email");
                String role = rs.getString("role");
                String status = rs.getString("status");
                if (status == null || status.trim().isEmpty()) {
                    status = "pending";
                }
                employersList.add(new EmployerRow(id, username, email, role, status));
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (statusLabel != null) {
                statusLabel.setStyle("-fx-text-fill: red;");
                statusLabel.setText("Failed to load employers from database!");
            }
        }
    }

    public static class EmployerRow {
        private final int id;
        private final String username;
        private final String email;
        private final String role;
        private final String status;
public EmployerRow(int id, String username, String email, String role, String status) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.role = role;
            this.status = status;
        }

        public int getId() { return id; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getStatus() { return status; }
    }

    public static class UserRow {
        private final int id;
        private final String username;
        private final String email;
        private final String role;
        private final String status;

        public UserRow(int id, String username, String email, String role, String status) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.role = role;
            this.status = status;
        }

        public int getId() { return id; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getStatus() { return status; }
    }
}
