package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Contract;
import com.dorm.model.Invoice;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.enums.Gender;
import com.dorm.model.enums.InvoiceStatus;
import com.dorm.model.enums.RoomStatus;
import com.dorm.service.ContractService;
import com.dorm.service.InvoiceService;
import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.InvoiceServiceImpl;
import com.dorm.service.impl.RequestServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AdminRoomListController implements Refreshable {

    private static final int PAGE_SIZE = 10;

    @FXML private Button openRoomDetailBtn;
    @FXML private TextField newBuildingInput;
    @FXML private TextField newRoomNumberInput;
    @FXML private ComboBox<Gender> newRoomGenderCombo;
    @FXML private ComboBox<RoomType> newRoomTypeCombo;
    @FXML private Button addRoomBtn;
    @FXML private ComboBox<String> statusFilterCombo;

    @FXML private TableView<Room> roomsTable;
    @FXML private TableColumn<Room, String> colBuilding;
    @FXML private TableColumn<Room, String> colRoomNumber;
    @FXML private TableColumn<Room, String> colRoomGender;
    @FXML private TableColumn<Room, String> colRoomType;
    @FXML private TableColumn<Room, String> colOccupancy;
    @FXML private TableColumn<Room, String> colPaymentRatio;
    @FXML private TableColumn<Room, String> colIssueIndicator;
    @FXML private TableColumn<Room, String> colRoomStatus;

    @FXML private HBox dormFilterButtonsBox;
    @FXML private Label roomPageInfoLabel;
    @FXML private Button prevPageBtn;
    @FXML private Button nextPageBtn;

    private final RoomService roomService = new RoomServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final InvoiceService invoiceService = new InvoiceServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();

    private AdminLayoutController layoutController;
    private final Map<Integer, RoomType> roomTypeMap = new HashMap<>();
    private final Map<Integer, String> paymentRatioByRoom = new HashMap<>();
    private final Set<Integer> openIssueRoomIds = new HashSet<>();

    private List<Room> allRooms = new ArrayList<>();
    private List<Room> filteredRooms = new ArrayList<>();
    private String selectedBuilding = "ALL";
    private int currentPage = 0;

    public void setLayoutController(AdminLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        newRoomGenderCombo.setItems(FXCollections.observableArrayList(Gender.values()));
        newRoomGenderCombo.getSelectionModel().selectFirst();

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All Statuses",
                RoomStatus.AVAILABLE.name(),
                RoomStatus.FULL.name(),
                RoomStatus.MAINTENANCE.name()
        ));
        statusFilterCombo.getSelectionModel().selectFirst();
        statusFilterCombo.setOnAction(e -> {
            currentPage = 0;
            applyFiltersAndRender();
        });

        newRoomTypeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(RoomType rt) {
                return rt == null ? "" : rt.getTypeName() + " (" + rt.getCapacity() + " beds)";
            }

            @Override
            public RoomType fromString(String s) {
                return null;
            }
        });

        colBuilding.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBuilding()));
        colRoomNumber.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomNumber()));
        colRoomGender.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRoomGender() != null ? c.getValue().getRoomGender().name() : "-"));
        colRoomType.setCellValueFactory(c -> {
            RoomType rt = roomTypeMap.get(c.getValue().getRoomTypeId());
            return new SimpleStringProperty(rt != null ? rt.getTypeName() : "-");
        });
        colOccupancy.setCellValueFactory(c -> {
            Room r = c.getValue();
            RoomType rt = roomTypeMap.get(r.getRoomTypeId());
            int cap = rt != null ? rt.getCapacity() : 0;
            return new SimpleStringProperty(r.getCurrentOccupancy() + " / " + cap);
        });
        colPaymentRatio.setCellValueFactory(c -> new SimpleStringProperty(
                paymentRatioByRoom.getOrDefault(c.getValue().getId(), "0 / 0")));
        colIssueIndicator.setCellValueFactory(c -> new SimpleStringProperty(
                openIssueRoomIds.contains(c.getValue().getId()) ? "OPEN ISSUE" : "-"));
        colIssueIndicator.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else if ("OPEN ISSUE".equals(item)) {
                    setText("\u25CF Issue");
                    setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                } else {
                    setText("-");
                    setStyle("-fx-text-fill: #596573;");
                }
            }
        });
        colRoomStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoomStatus().name()));

        roomsTable.setRowFactory(tv -> {
            TableRow<Room> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openDetail(row.getItem());
                }
            });
            return row;
        });
    }

    @Override
    public void refresh() {
        try {
            roomTypeMap.clear();
            List<RoomType> types = roomService.getAllRoomTypes();
            for (RoomType rt : types) {
                roomTypeMap.put(rt.getId(), rt);
            }
            newRoomTypeCombo.setItems(FXCollections.observableArrayList(types));
            if (!types.isEmpty() && newRoomTypeCombo.getValue() == null) {
                newRoomTypeCombo.getSelectionModel().selectFirst();
            }

            openIssueRoomIds.clear();
            openIssueRoomIds.addAll(requestService.getRoomIdsWithOpenRequests());

            computePaymentRatios();

            allRooms = new ArrayList<>(roomService.getAllRooms());
            allRooms.sort(Comparator.comparing(Room::getBuilding).thenComparing(Room::getRoomNumber));

            rebuildDormButtons();
            applyFiltersAndRender();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    private void computePaymentRatios() {
        paymentRatioByRoom.clear();
        Map<Integer, Integer> contractToRoom = new HashMap<>();
        for (Contract c : contractService.getAllContracts()) {
            contractToRoom.put(c.getId(), c.getRoomId());
        }

        Map<Integer, int[]> counts = new HashMap<>();
        for (Invoice inv : invoiceService.getAllInvoices()) {
            Integer roomId = contractToRoom.get(inv.getContractId());
            if (roomId == null) {
                continue;
            }
            int[] pair = counts.computeIfAbsent(roomId, k -> new int[2]);
            pair[1]++;
            if (inv.getInvoiceStatus() == InvoiceStatus.PAID) {
                pair[0]++;
            }
        }
        for (Map.Entry<Integer, int[]> entry : counts.entrySet()) {
            int[] pair = entry.getValue();
            paymentRatioByRoom.put(entry.getKey(), pair[0] + " / " + pair[1]);
        }
    }

    private void rebuildDormButtons() {
        Set<String> buildings = new LinkedHashSet<>();
        for (Room r : allRooms) {
            buildings.add(r.getBuilding());
        }
        if (!"ALL".equals(selectedBuilding) && !buildings.contains(selectedBuilding)) {
            selectedBuilding = "ALL";
        }

        dormFilterButtonsBox.getChildren().clear();
        dormFilterButtonsBox.getChildren().add(createDormButton("All", "ALL"));
        for (String b : buildings) {
            dormFilterButtonsBox.getChildren().add(createDormButton(b, b));
        }
    }

    private Button createDormButton(String label, String buildingKey) {
        Button btn = new Button(label);
        btn.getStyleClass().add(buildingKey.equals(selectedBuilding) ? "btn-primary" : "btn-dark");
        btn.setOnAction(e -> {
            selectedBuilding = buildingKey;
            currentPage = 0;
            rebuildDormButtons();
            applyFiltersAndRender();
        });
        return btn;
    }

    private void applyFiltersAndRender() {
        String statusFilter = statusFilterCombo.getValue();
        filteredRooms = new ArrayList<>();
        for (Room r : allRooms) {
            boolean matchBuilding = "ALL".equals(selectedBuilding) || r.getBuilding().equals(selectedBuilding);
            boolean matchStatus = statusFilter == null
                    || "All Statuses".equals(statusFilter)
                    || r.getRoomStatus().name().equals(statusFilter);
            if (matchBuilding && matchStatus) {
                filteredRooms.add(r);
            }
        }

        int totalPages = Math.max(1, (int) Math.ceil((double) filteredRooms.size() / PAGE_SIZE));
        if (currentPage >= totalPages) {
            currentPage = totalPages - 1;
        }
        int from = currentPage * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, filteredRooms.size());
        List<Room> pageItems = filteredRooms.isEmpty() ? List.of() : filteredRooms.subList(from, to);

        roomsTable.setItems(FXCollections.observableArrayList(pageItems));
        roomPageInfoLabel.setText("Page " + (currentPage + 1) + " / " + totalPages);
        prevPageBtn.setDisable(currentPage <= 0);
        nextPageBtn.setDisable(currentPage >= totalPages - 1);
    }

    @FXML
    private void handleAddRoom() {
        RoomType selectedType = newRoomTypeCombo.getValue();
        Gender selectedGender = newRoomGenderCombo.getValue();
        if (selectedType == null || selectedGender == null) {
            new Alert(Alert.AlertType.WARNING, "Please select both room type and room gender.").showAndWait();
            return;
        }
        try {
            roomService.addRoom(selectedType.getId(), newRoomNumberInput.getText(), newBuildingInput.getText(), selectedGender);
            newRoomNumberInput.clear();
            refresh();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void handleOpenRoomDetail() {
        Room selected = roomsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select a room in the table first.").showAndWait();
            return;
        }
        openDetail(selected);
    }

    private void openDetail(Room room) {
        if (layoutController != null) {
            layoutController.openRoomDetail(room.getId(), layoutController::showRooms);
        }
    }

    @FXML
    private void handlePrevPage() {
        if (currentPage > 0) {
            currentPage--;
            applyFiltersAndRender();
        }
    }

    @FXML
    private void handleNextPage() {
        currentPage++;
        applyFiltersAndRender();
    }
}
