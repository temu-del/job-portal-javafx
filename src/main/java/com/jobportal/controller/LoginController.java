package com.jobportal.controller;

import com.jobportal.dao.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    public void handleLogin() {
        String email = emailField.getText().trim();
        String password = passwordField.getText().trim();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please fill in all fields!");
            return;
        }

        String query = "SELECT * FROM users WHERE email = ? AND password = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, email);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int userId = hasColumn(rs, "user_id") ? rs.getInt("user_id") : rs.getInt("id");
                String role = rs.getString("role");
                String status = hasColumn(rs, "status") ? rs.getString("status") : "approved";
                String username = rs.getString("username");

                if ("employer".equalsIgnoreCase(role) && "pending".equalsIgnoreCase(status)) {
                    errorLabel.setText("Account is pending admin approval.");
                    return;
                }

                Stage stage = (Stage) emailField.getScene().getWindow();
                FXMLLoader loader;
                Scene scene;

                if ("admin".equalsIgnoreCase(role)) {
                    loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/admin_dashboard.fxml"));
                    scene = new Scene(loader.load(), 600, 400);
                    stage.setTitle("Admin Dashboard");
                } else if ("employer".equalsIgnoreCase(role)) {
                    loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/employer_dashboard.fxml"));
                    scene = new Scene(loader.load(), 500, 480);
                    EmployerDashboardController controller = loader.getController();
                    controller.setUsername(username);
                    stage.setTitle("Employer Dashboard");
                } else {
                    loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/jobseeker_dashboard.fxml"));
                    scene = new Scene(loader.load(), 550, 450);
                    JobSeekerDashboardController controller = loader.getController();
                    controller.setUserData(userId, username);
                    stage.setTitle("Job Seeker Dashboard");
                }

                stage.setScene(scene);
            } else {
                errorLabel.setText("Invalid email or password!");
            }
        } catch (Exception e) {
            e.printStackTrace();
            errorLabel.setText("Database Error!");
        }
    }

    private boolean hasColumn(ResultSet rs, String columnName) {
        try {
            rs.findColumn(columnName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @FXML
    public void openRegisterPage() {
        try {
            Stage stage = (Stage) emailField.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/jobportal/views/register.fxml"));
            stage.setScene(new Scene(loader.load(), 400, 420));
            stage.setTitle("Job Portal - Register");
        } catch (Exception e) {
            e.printStackTrace();
            errorLabel.setText("Failed to open register page!");
        }
    }

}