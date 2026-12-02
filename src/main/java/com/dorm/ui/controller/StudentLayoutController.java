package com.dorm.ui.controller;

import com.dorm.App;
import com.dorm.model.Account;
import com.dorm.util.Session;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.List;

public class StudentLayoutController {

    @FXML private Label sidebarRoleBadge;
    @FXML private Button navDashboardBtn;
    @FXML private Button navIssuesBtn;
    @FXML private Button navPaymentsBtn;
    @FXML private Button logoutBtn;

    @FXML private Label pageTitleLabel;
    @FXML private Label currentUserLabel;
    @FXML private Button refreshBtn;
    @FXML private StackPane contentArea;

    private Refreshable currentViewController;

    @FXML
    public void initialize() {
        Account acc = Session.getAccount();
        if (acc != null) {
            currentUserLabel.setText(acc.getUsername());
            showDashboard();
        }
    }

    @FXML
    public void showDashboard() {
        setActiveButton(navDashboardBtn);
        pageTitleLabel.setText("My Room & Profile");
        StudentDashboardController ctrl = loadView("StudentDashboardView");
        if (ctrl != null) {
            ctrl.setLayoutController(this);
            ctrl.refresh();
        }
    }

    @FXML
    public void showIssues() {
        setActiveButton(navIssuesBtn);
        pageTitleLabel.setText("Repair & Room Services");
        StudentIssueController ctrl = loadView("StudentIssueView");
        if (ctrl != null) {
            ctrl.refresh();
        }
    }

    @FXML
    public void showPayments() {
        setActiveButton(navPaymentsBtn);
        pageTitleLabel.setText("My Payments");
        StudentPaymentController ctrl = loadView("StudentPaymentView");
        if (ctrl != null) {
            ctrl.refresh();
        }
    }

    @FXML
    private void handleRefresh() {
        if (currentViewController != null) {
            currentViewController.refresh();
        }
    }

    @FXML
    private void handleLogout() {
        Session.logout();
        try {
            App.setRoot("LoginPage");
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Failed to return to login: " + e.getMessage()).showAndWait();
        }
    }

    private <T extends Refreshable> T loadView(String fxmlName) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource(fxmlName + ".fxml"));
            Parent view = loader.load();
            T controller = loader.getController();
            this.currentViewController = controller;
            contentArea.getChildren().setAll(view);
            return controller;
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, "Could not load view " + fxmlName + ": " + e.getMessage()).showAndWait();
            return null;
        }
    }

    private void setActiveButton(Button active) {
        List<Button> buttons = List.of(navDashboardBtn, navIssuesBtn, navPaymentsBtn);
        for (Button btn : buttons) {
            btn.getStyleClass().removeAll("sidebar-btn", "sidebar-btn-active");
            btn.getStyleClass().add(btn == active ? "sidebar-btn-active" : "sidebar-btn");
        }
    }
}
