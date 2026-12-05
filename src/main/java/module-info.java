module com.jobportal {
    requires transitive javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    requires transitive java.sql;

    opens com.jobportal to javafx.fxml, javafx.graphics;
    opens com.jobportal.controller to javafx.fxml;
    opens com.jobportal.model to javafx.base;

    exports com.jobportal;
    exports com.jobportal.controller;
    exports com.jobportal.model;
    exports com.jobportal.dao;
}