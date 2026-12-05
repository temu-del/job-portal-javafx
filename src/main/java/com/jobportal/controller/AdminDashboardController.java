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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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

    private final ObservableList<EmployerRow> employersList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        empIdColumn.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getId()).asObject());
        empUsernameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUsername()));
        empEmailColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEmail()));
        empRoleColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getRole()));
        empStatusColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));

        employersTable.setItems(employersList);
        loadEmployers();
    }

    public void setAdminUsername(String username) {
        if (welcomeLabel != null && username != null && !username.isEmpty()) {
            welcomeLabel.setText("Welcome, " + username + " (Admin)");
        }
    }

    @FXML
    public void handleRefreshEmployers() {
        loadEmployers();
        if (statusLabel != null) {
            statusLabel.setStyle("-fx-text-fill: #0275d8;");
            statusLabel.setText("Employers list refreshed.");
        }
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

        public int getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getEmail() {
            return email;
        }

        public String getRole() {
            return role;
        }

        public String getStatus() {
            return status;
        }
    }
}