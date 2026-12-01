package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;

import com.dorm.model.Account;
import com.dorm.model.Request;
import com.dorm.model.Room;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RoomStatus;

import com.dorm.service.ContractService;
import com.dorm.service.InvoiceService;
import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.StudentService;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.InvoiceServiceImpl;
import com.dorm.service.impl.RequestServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;
import com.dorm.service.impl.StudentServiceImpl;

import com.dorm.util.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDashboardController implements Refreshable {

    @FXML private Label adminRoleBadge;
    @FXML private Label adminEmailLabel;
    @FXML private Label activeResidentsCountLabel;
    @FXML private Label unassignedStudentsCountLabel;
    @FXML private Label unpaidRoomsCountLabel;

    @FXML private Label availableRoomsLabel;
    @FXML private Label totalRoomsLabel;
    @FXML private Label fullRoomsLabel;
    @FXML private Label maintenanceRoomsLabel;
    @FXML private Button manageRoomsBtn;

    @FXML private Label totalOpenIssuesBadge;
    @FXML private TableView<Request> dashboardIssuesTable;
    @FXML private TableColumn<Request, String> colDashRoom;
    @FXML private TableColumn<Request, String> colDashIssueTitle;
    @FXML private TableColumn<Request, String> colDashIssueDate;
    @FXML private Button viewAllIssuesBtn;

    private final RoomService roomService = new RoomServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final StudentService studentService = new StudentServiceImpl();
    private final InvoiceService invoiceService = new InvoiceServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();

    private AdminLayoutController layoutController;
    private final Map<Integer, String> roomLabels = new HashMap<>();

    public void setLayoutController(AdminLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        colDashRoom.setCellValueFactory(c -> new SimpleStringProperty(
                roomLabels.getOrDefault(c.getValue().getRoomId(), "Room #" + c.getValue().getRoomId())));
        colDashIssueTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colDashIssueDate.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.timestamp(c.getValue().getRequestedTime())));

        // Double-click an issue row to open that room's detail page
        dashboardIssuesTable.setRowFactory(tv -> {
            TableRow<Request> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && layoutController != null) {
                    layoutController.openRoomDetail(row.getItem().getRoomId(), layoutController::showDashboard);
                }
            });
            return row;
        });
    }

    @Override
    public void refresh() {
        Account acc = Session.getAccount();
        if (acc != null) {
            adminEmailLabel.setText(acc.getEmail());
            adminRoleBadge.setText(acc.getRole().name());
        }

        try {
            List<Room> allRooms = roomService.getAllRooms();
            roomLabels.clear();
            int full = 0;
            int maintenance = 0;
            for (Room r : allRooms) {
                roomLabels.put(r.getId(), r.getBuilding() + " - " + r.getRoomNumber());
                if (r.getRoomStatus() == RoomStatus.FULL) {
                    full++;
                } else if (r.getRoomStatus() == RoomStatus.MAINTENANCE) {
                    maintenance++;
                }
            }

            List<Room> available = roomService.getAvailableRooms();
            totalRoomsLabel.setText(String.valueOf(allRooms.size()));
            availableRoomsLabel.setText(String.valueOf(available.size()));
            fullRoomsLabel.setText(String.valueOf(full));
            maintenanceRoomsLabel.setText(String.valueOf(maintenance));

            activeResidentsCountLabel.setText(contractService.getActiveContracts().size() + " Students");
            unassignedStudentsCountLabel.setText(studentService.getStudentsWithoutRoom().size() + " Waiting");
            unpaidRoomsCountLabel.setText(invoiceService.getRoomIdsWithUnpaidInvoices().size() + " Rooms");

            // Open issues = PENDING + PROCESSING sorted from oldest to newest
            List<Request> openIssues = new ArrayList<>();
            for (Request req : requestService.getAllRequests()) {
                if (req.getRequestStatus() != RequestStatus.RESOLVED) {
                    openIssues.add(req);
                }
            }
            openIssues.sort(Comparator.comparing(Request::getRequestedTime, Comparator.nullsLast(Comparator.naturalOrder())));

            totalOpenIssuesBadge.setText("#" + openIssues.size());
            dashboardIssuesTable.setItems(FXCollections.observableArrayList(openIssues));
        } catch (ServiceException e) {
            adminEmailLabel.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleOpenRooms() {
        if (layoutController != null) {
            layoutController.showRooms();
        }
    }

    @FXML
    private void handleViewAllIssues() {
        if (layoutController != null) {
            layoutController.showIssues();
        }
    }
}
