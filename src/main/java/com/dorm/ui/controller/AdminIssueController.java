package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;

import com.dorm.model.Request;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.enums.RequestStatus;

import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.impl.RequestServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;

import com.dorm.util.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;

import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AdminIssueController implements Refreshable {

    @FXML private Label flaggedRoomsCountBadge;
    @FXML private TableView<Room> issueRoomsTable;
    @FXML private TableColumn<Room, String> colAlertDot;
    @FXML private TableColumn<Room, String> colAlertBuilding;
    @FXML private TableColumn<Room, String> colAlertRoom;
    @FXML private TableColumn<Room, String> colAlertOccupancy;
    @FXML private Button openSelectedRoomBtn;

    @FXML private ComboBox<String> adminIssueFilterCombo;
    @FXML private TableView<Request> allRequestsTable;
    @FXML private TableColumn<Request, String> colReqRoom;
    @FXML private TableColumn<Request, String> colReqStudent;
    @FXML private TableColumn<Request, String> colReqTitle;
    @FXML private TableColumn<Request, String> colReqReported;
    @FXML private TableColumn<Request, String> colReqStatus;
    @FXML private Label issueDetailDescriptionLabel;
    @FXML private Label issueActionFeedbackLabel;
    @FXML private Button setProcessingBtn;
    @FXML private Button setResolvedBtn;

    private final RoomService roomService = new RoomServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();

    private AdminLayoutController layoutController;
    private final Set<Integer> openIssueRoomIds = new HashSet<>();
    private final Map<Integer, Room> roomById = new HashMap<>();
    private final Map<Integer, Integer> capacityByTypeId = new HashMap<>();
    private List<Request> allRequests = new ArrayList<>();

    public void setLayoutController(AdminLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        adminIssueFilterCombo.setItems(FXCollections.observableArrayList(
                "All Statuses",
                RequestStatus.PENDING.name(),
                RequestStatus.PROCESSING.name(),
                RequestStatus.RESOLVED.name()
        ));
        adminIssueFilterCombo.getSelectionModel().selectFirst();
        adminIssueFilterCombo.setOnAction(e -> applyRequestFilter());

        colAlertDot.setCellValueFactory(c -> new SimpleStringProperty(
                openIssueRoomIds.contains(c.getValue().getId()) ? "DOT" : ""));
        colAlertDot.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setText("");
                    setStyle("");
                } else {
                    setText("\u25CF");
                    setStyle("-fx-text-fill: #C62828; -fx-alignment: CENTER; -fx-font-size: 14px;");
                }
            }
        });
        colAlertBuilding.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBuilding()));
        colAlertRoom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomNumber()));
        colAlertOccupancy.setCellValueFactory(c -> {
            Room r = c.getValue();
            int cap = capacityByTypeId.getOrDefault(r.getRoomTypeId(), 0);
            return new SimpleStringProperty(r.getCurrentOccupancy() + "/" + cap);
        });

        issueRoomsTable.setRowFactory(tv -> {
            TableRow<Room> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && layoutController != null) {
                    layoutController.openRoomDetail(row.getItem().getId(), layoutController::showIssues);
                }
            });
            return row;
        });

        colReqRoom.setCellValueFactory(c -> {
            Room r = roomById.get(c.getValue().getRoomId());
            return new SimpleStringProperty(r != null ? r.getBuilding() + " - " + r.getRoomNumber() : "#" + c.getValue().getRoomId());
        });
        colReqStudent.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        colReqTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colReqReported.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.timestamp(c.getValue().getRequestedTime())));
        colReqStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRequestStatus().name()));
        UiFormat.applyRequestStatusCell(colReqStatus);

        allRequestsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                issueDetailDescriptionLabel.setText(selected.getDescription());
            } else {
                issueDetailDescriptionLabel.setText("Select a request to view full description.");
            }
        });
    }

    @Override
    public void refresh() {
        try {
            capacityByTypeId.clear();
            for (RoomType rt : roomService.getAllRoomTypes()) {
                capacityByTypeId.put(rt.getId(), rt.getCapacity());
            }

            openIssueRoomIds.clear();
            openIssueRoomIds.addAll(requestService.getRoomIdsWithOpenRequests());
            flaggedRoomsCountBadge.setText(String.valueOf(openIssueRoomIds.size()));

            List<Room> rooms = new ArrayList<>(roomService.getAllRooms());
            roomById.clear();
            for (Room r : rooms) {
                roomById.put(r.getId(), r);
            }
            // Show rooms with open issues first
            rooms.sort(Comparator
                    .comparing((Room r) -> !openIssueRoomIds.contains(r.getId()))
                    .thenComparing(Room::getBuilding)
                    .thenComparing(Room::getRoomNumber));
            issueRoomsTable.setItems(FXCollections.observableArrayList(rooms));

            allRequests = requestService.getAllRequests();
            applyRequestFilter();
        } catch (ServiceException e) {
            issueActionFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            issueActionFeedbackLabel.setText(e.getMessage());
        }
    }

    private void applyRequestFilter() {
        String filter = adminIssueFilterCombo.getValue();
        if (filter == null || "All Statuses".equals(filter)) {
            allRequestsTable.setItems(FXCollections.observableArrayList(allRequests));
            return;
        }
        List<Request> filtered = new ArrayList<>();
        for (Request r : allRequests) {
            if (r.getRequestStatus().name().equals(filter)) {
                filtered.add(r);
            }
        }
        allRequestsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleOpenSelectedRoom() {
        Room selected = issueRoomsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            issueActionFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            issueActionFeedbackLabel.setText("Select a room on the left first.");
            return;
        }
        if (layoutController != null) {
            layoutController.openRoomDetail(selected.getId(), layoutController::showIssues);
        }
    }

    @FXML
    private void handleSetProcessing() {
        updateSelectedStatus(RequestStatus.PROCESSING);
    }

    @FXML
    private void handleSetResolved() {
        updateSelectedStatus(RequestStatus.RESOLVED);
    }

    private void updateSelectedStatus(RequestStatus target) {
        Request selected = allRequestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            issueActionFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            issueActionFeedbackLabel.setText("Select a maintenance request first.");
            return;
        }
        try {
            requestService.resolveRequest(selected.getId(), Session.getAccount().getId(), target);
            issueActionFeedbackLabel.setStyle("-fx-text-fill: #2E7D32;");
            issueActionFeedbackLabel.setText("Updated request #" + selected.getId() + " to " + target + ".");
            refresh();
        } catch (ServiceException e) {
            issueActionFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            issueActionFeedbackLabel.setText(e.getMessage());
        }
    }
}
