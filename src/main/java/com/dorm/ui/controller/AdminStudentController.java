package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;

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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminStudentController implements Refreshable {

    @FXML private TextField studentSearchInput;
    @FXML private TableView<Student> unassignedStudentsTable;
    @FXML private TableColumn<Student, String> colStuId;
    @FXML private TableColumn<Student, String> colStuName;
    @FXML private TableColumn<Student, String> colStuGender;
    @FXML private TableColumn<Student, String> colStuPhone;

    @FXML private ComboBox<Room> availableRoomCombo;
    @FXML private DatePicker assignEndDatePicker;
    @FXML private Button assignSelectedStudentBtn;
    @FXML private Button deleteStudentBtn;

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

    private List<Student> unassignedStudents = new ArrayList<>();

    @FXML
    public void initialize() {
        regGenderCombo.setItems(FXCollections.observableArrayList(Gender.values()));
        regGenderCombo.getSelectionModel().selectFirst();
        assignEndDatePicker.setValue(LocalDate.now().plusMonths(6));

        availableRoomCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Room r) {
                return r == null ? "" : "Dorm " + r.getBuilding() + " - " + r.getRoomNumber();
            }

            @Override
            public Room fromString(String s) {
                return null;
            }
        });

        colStuId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        colStuName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colStuGender.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGender() != null ? c.getValue().getGender().name() : "-"));
        colStuPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));

        studentSearchInput.textProperty().addListener((obs, oldVal, keyword) -> applySearchFilter());
    }

    @Override
    public void refresh() {
        try {
            unassignedStudents = studentService.getStudentsWithoutRoom();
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
        String kw = studentSearchInput.getText();
        if (kw == null || kw.trim().isEmpty()) {
            unassignedStudentsTable.setItems(FXCollections.observableArrayList(unassignedStudents));
            return;
        }
        String lower = kw.trim().toLowerCase(Locale.ROOT);
        List<Student> filtered = new ArrayList<>();
        for (Student s : unassignedStudents) {
            if (s.getFullName().toLowerCase(Locale.ROOT).contains(lower)
                    || s.getStudentId().toLowerCase(Locale.ROOT).contains(lower)) {
                filtered.add(s);
            }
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
    private void handleDeleteStudent() {
        Student selected = unassignedStudentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText("Select a student to delete.");
            return;
        }
        try {
            studentService.deleteStudent(selected.getStudentId());
            regFeedbackLabel.setStyle("-fx-text-fill: #2E7D32;");
            regFeedbackLabel.setText("Deleted student " + selected.getStudentId() + ".");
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
            regFeedbackLabel.setText("Student account created successfully.");
            refresh();
        } catch (ServiceException e) {
            regFeedbackLabel.setStyle("-fx-text-fill: #C62828;");
            regFeedbackLabel.setText(e.getMessage());
        }
    }
}
