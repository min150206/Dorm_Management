package com.dorm.ui.controller;

import com.dorm.App;
import com.dorm.model.Account;
import com.dorm.model.enums.Role;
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

public class AdminLayoutController {

    @FXML private Label sidebarRoleBadge;
    @FXML private Button navDashboardBtn;
    @FXML private Button navRoomsBtn;
    @FXML private Button navIssuesBtn;
    @FXML private Button navPaymentsBtn;
    @FXML private Button navStudentsBtn;
    @FXML private Button logoutBtn;

    @FXML private Label pageTitleLabel;
    @FXML private Label currentUserLabel;
    @FXML private Button refreshBtn;
    @FXML private StackPane contentArea;

    private Refreshable currentViewController;

    @FXML
    public void initialize() {
        Account acc = Session.getAccount();
        if (acc == null) {
            return;
        }
        currentUserLabel.setText(acc.getUsername());
        sidebarRoleBadge.setText(acc.getRole().name() + " PORTAL");

        if (acc.getRole() == Role.STAFF) {
            hideButton(navDashboardBtn);
            hideButton(navRoomsBtn);
            hideButton(navPaymentsBtn);
            hideButton(navStudentsBtn);
            showIssues();
        } else {
            showDashboard();
        }
    }

    private void hideButton(Button button) {
        button.setVisible(false);
        button.setManaged(false);
    }

    @FXML
    public void showDashboard() {
        setActiveButton(navDashboardBtn);
        pageTitleLabel.setText("Dashboard");
        AdminDashboardController ctrl = loadView("AdminDashboardView");
        if (ctrl != null) {
            ctrl.setLayoutController(this);
            ctrl.refresh();
        }
    }

    @FXML
    public void showRooms() {
        setActiveButton(navRoomsBtn);
        pageTitleLabel.setText("Rooms & Residents");
        AdminRoomListController ctrl = loadView("AdminRoomListView");
        if (ctrl != null) {
            ctrl.setLayoutController(this);
            ctrl.refresh();
        }
    }

    @FXML
    public void showIssues() {
        setActiveButton(navIssuesBtn);
        pageTitleLabel.setText(Session.getAccount().getRole() == Role.STAFF ? "Repair Requests" : "Requests & Issues");
        AdminIssueController ctrl = loadView("AdminIssueView");
        if (ctrl != null) {
            ctrl.setLayoutController(this);
            ctrl.refresh();
        }
    }

    @FXML
    public void showPayments() {
        setActiveButton(navPaymentsBtn);
        pageTitleLabel.setText("Payments & Invoices");
        AdminPaymentController ctrl = loadView("AdminPaymentView");
        if (ctrl != null) {
            ctrl.setLayoutController(this);
            ctrl.refresh();
        }
    }

    @FXML
    public void showStudents() {
        setActiveButton(navStudentsBtn);
        pageTitleLabel.setText("Students & Dorm Accounts");
        AdminStudentController ctrl = loadView("AdminStudentView");
        if (ctrl != null) {
            ctrl.refresh();
        }
    }

    public void openRoomDetail(int roomId, Runnable backAction) {
        if (Session.getAccount() != null && Session.getAccount().getRole() == Role.STAFF) {
            return;
        }
        pageTitleLabel.setText("Room Detail");
        AdminRoomDetailController ctrl = loadView("AdminRoomDetailView");
        if (ctrl != null) {
            ctrl.setup(roomId, backAction != null ? backAction : this::showRooms);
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
        List<Button> buttons = List.of(navDashboardBtn, navRoomsBtn, navIssuesBtn, navPaymentsBtn, navStudentsBtn);
        for (Button btn : buttons) {
            btn.getStyleClass().removeAll("sidebar-btn", "sidebar-btn-active");
            btn.getStyleClass().add(btn == active ? "sidebar-btn-active" : "sidebar-btn");
        }
    }
}
