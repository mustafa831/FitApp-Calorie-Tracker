module com.example.fitapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires AnimateFX;

    opens com.example.fitapp to javafx.fxml;
    opens com.example.fitapp.controller to javafx.fxml;

    exports com.example.fitapp;
}