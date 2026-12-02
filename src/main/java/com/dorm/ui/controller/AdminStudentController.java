package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Contract;
import com.dorm.model.Room;
import com.dorm.model.Student;
import com.dorm.model.enums.Gender;
import com.dorm.service.AuthService;
import com.dorm.service.ContractService;
import com.dorm.service.RoomService;
import com.dorm.service.StudentService;
import com.dorm.service.impl.AuthServiceImpl;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;
import com.dorm.service.impl.StudentServiceImpl;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminStudentController implements Refreshable {

    @FXML private ComboBox<String> studentFilterCombo;
    @FXML private TextField studentSearchInput;
    @FXML private TableView<Student> unassignedStudentsTable;
    @FXML private TableColumn<Student, String> colStuId;
    @FXML private TableColumn<Student, String> colStuName;
    @FXML private TableColumn<Student, String> colStuGender;
    @FXML private TableColumn<Student, String> colStuPhone;
    @FXML private TableColumn<Student, String> colStuAccountStatus;

    @FXML private ComboBox<Room> availableRoomCombo;
    @FXML private DatePicker assignEndDatePicker;
    @FXML private Button assignSelectedStudentBtn;
    @FXML private Button toggleAccountActiveBtn;

    @FXML private TextField regStudentIdInput;
    @FXML private TextField regFullNameInput;
    @FXML private TextField regEmailInput;
    @FXML private TextField regPhoneInput;
    @FXML private ComboBox<Gender> regGenderCombo;
    @FXML private PasswordField regPasswordInput;
    @FXML private Label regFeedbackLabel;
    @FXML private Button registerStudentBtn;

    private final StudentService studentService = new StudentServiceImpl();
    private final RoomService roomService = new RoomServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final AuthService authService = new AuthServiceImpl();

    private List<Student> allStudents = new ArrayList<>();
    private final Map<Integer, Boolean> accountActiveMap = new HashMap<>();
    private final Map<String, String> activeRoomLabelByStudent = new HashMap<>();

    @FXML
    public void initialize() {
        studentFilterCombo.setItems(FXCollections.observableArrayList(
                "All Students",
                "Unassigned Only",
                "No Account"
        ));
        studentFilterCombo.getSelectionModel().selectFirst();
        studentFilterCombo.setOnAction(e -> applySearchFilter());

        regGenderCombo.setItems(FXCollections.observableArrayList(Gender.values()));
        regGenderCombo.getSelectionModel().selectFirst();
        assignEndDatePicker.setValue(LocalDate.now().plusMonths(6));

        availableRoomCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Room r) {
                return r == null ? "" : "Dorm " + r.getBuilding() + " - " + r.getRoomNumber() + " (" + r.getRoomGender() + ")";
            }

            @Override
            public Room fromString(String s) {
                return null;
            }
        });

        colStuId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        colStuName.setCellValueFactory(c -> {
            Student s = c.getValue();
            String roomBadge = activeRoomLabelByStudent.get(s.getStudentId());
            return new SimpleStringProperty(roomBadge != null ? s.getFullName() + " (" + roomBadge + ")" : s.getFullName());
        });
        colStuGender.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGender() != null ? c.getValue().getGender().name() : "-"));
        colStuPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colStuAccountStatus.setCellValueFactory(c -> {
            Integer accId = c.getValue().getAccountId();
            if (accId == null) {
                return new SimpleStringProperty("NO ACCOUNT");
            }
            boolean active = accountActiveMap.getOrDefault(accId, true);
            return new SimpleStringProperty(active ? "ACTIVE" : "LOCKED");
        });
        colStuAccountStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("ACTIVE".equals(item)) {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    } else if ("LOCKED".equals(item)) {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #596573; -fx-font-weight: bold;");
                    }
                }
            }
        });

        unassignedStudentsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null && selected.getAccountId() == null) {
                regStudentIdInput.setText(selected.getStudentId());
                regFullNameInput.setText(selected.getFullName());
                regEmailInput.setText(selected.getEmail());
                regPhoneInput.setText(selected.getPhone());
                regGenderCombo.setValue(selected.getGender());
            }
        });

        studentSearchInput.textProperty().addListener((obs, oldVal, keyword) -> applySearchFilter());
    }

    @Override
    public void refresh() {
        try {
            accountActiveMap.clear();
            for (Account a : authService.getAllAccounts()) {
                accountActiveMap.put(a.getId(), a.isActive());
            }

            Map<Integer, Room> roomById = new HashMap<>();
            for (Room r : roomService.getAllRooms()) {
                roomById.put(r.getId(), r);
            }

            activeRoomLabelByStudent.clear();
            for (Contract c : contractService.getActiveContracts()) {
                Room r = roomById.get(c.getRoomId());
                String label = r != null ? r.getBuilding() + "-" + r.getRoomNumber() : "Room #" + c.getRoomId();
                activeRoomLabelByStudent.put(c.getStudentId(), label);
            }

            allStudents = studentService.getAllStudents();
            applySearchFilter();

            List<Room> availableRooms = roomService.getAvailableRooms();
            availableRoomCombo.setItems(FXCollections.observableArrayList(availableRooms));
            if (!availableRooms.isEmpty()) {
                availableRoomCombo.getSelectionModel().selectFirst();
            }
        } catch (ServiceException e) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText(e.getMessage());
        }
    }

    private void applySearchFilter() {
        String mode = studentFilterCombo.getValue();
        String kw = studentSearchInput.getText();
        String lower = kw == null ? "" : kw.trim().toLowerCase(Locale.ROOT);

        List<Student> filtered = new ArrayList<>();
        for (Student s : allStudents) {
            if ("Unassigned Only".equals(mode) && activeRoomLabelByStudent.containsKey(s.getStudentId())) {
                continue;
            }
            if ("No Account".equals(mode) && s.getAccountId() != null) {
                continue;
            }
            if (!lower.isEmpty()
                    && !s.getFullName().toLowerCase(Locale.ROOT).contains(lower)
                    && !s.getStudentId().toLowerCase(Locale.ROOT).contains(lower)) {
                continue;
            }
            filtered.add(s);
        }
        unassignedStudentsTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleAssignRoom() {
        Student student = unassignedStudentsTable.getSelectionModel().getSelectedItem();
        Room room = availableRoomCombo.getValue();
        LocalDate endDate = assignEndDatePicker.getValue();
        if (student == null || room == null || endDate == null) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText("Select an unassigned student, an available room, and an end date.");
            return;
        }
        try {
            contractService.createContract(
                    student.getStudentId(),
                    room.getId(),
                    Date.valueOf(LocalDate.now()),
                    Date.valueOf(endDate)
            );
            regFeedbackLabel.setStyle("-fx-text-fill: #2E7D32;");
            regFeedbackLabel.setText("Assigned " + student.getFullName() + " to Dorm " + room.getBuilding() + "-" + room.getRoomNumber() + ".");
            refresh();
        } catch (ServiceException e) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleToggleAccountActive() {
        Student selected = unassignedStudentsTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getAccountId() == null) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText("Select a student who already has a dorm account.");
            return;
        }
        boolean currentlyActive = accountActiveMap.getOrDefault(selected.getAccountId(), true);
        try {
            authService.setAccountActive(selected.getAccountId(), !currentlyActive);
            regFeedbackLabel.setStyle("-fx-text-fill: #2E7D32;");
            regFeedbackLabel.setText((currentlyActive ? "Locked" : "Unlocked")
                    + " account for student " + selected.getStudentId() + ".");
            refresh();
        } catch (ServiceException e) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleRegisterStudent() {
        Gender gender = regGenderCombo.getValue();
        try {
            authService.registerStudent(
                    regEmailInput.getText(),
                    regPasswordInput.getText(),
                    regStudentIdInput.getText(),
                    regFullNameInput.getText(),
                    regPhoneInput.getText(),
                    gender != null ? gender.name() : null
            );
            regStudentIdInput.clear();
            regFullNameInput.clear();
            regEmailInput.clear();
            regPhoneInput.clear();
            regPasswordInput.clear();
            regFeedbackLabel.setStyle("-fx-text-fill: #2E7D32;");
            regFeedbackLabel.setText("Dorm account issued successfully.");
            refresh();
        } catch (ServiceException e) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText(e.getMessage());
        }
    }
}
