package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Contract;
import com.dorm.model.Request;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.Student;
import com.dorm.service.AuthService;
import com.dorm.service.ContractService;
import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.StudentService;
import com.dorm.service.impl.AuthServiceImpl;
import com.dorm.service.impl.ContractServiceImpl;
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
import javafx.scene.control.TableView;

import java.util.List;
import java.util.Optional;

public class StudentDashboardController implements Refreshable {

    @FXML private Label contractStatusBadge;
    @FXML private Label studentIdLabel;
    @FXML private Label studentNameLabel;
    @FXML private Label studentGenderLabel;
    @FXML private Label studentPhoneLabel;
    @FXML private Label studentEmailLabel;

    @FXML private Label roomOccupancyLabel;
    @FXML private Label roomTitleLabel;
    @FXML private Label roomTypePriceLabel;
    @FXML private TableView<Student> roommatesTable;
    @FXML private TableColumn<Student, String> colMateId;
    @FXML private TableColumn<Student, String> colMateName;
    @FXML private TableColumn<Student, String> colMatePhone;

    @FXML private Label roomIssueCountBadge;
    @FXML private TableView<Request> recentIssuesTable;
    @FXML private TableColumn<Request, String> colIssueTitle;
    @FXML private TableColumn<Request, String> colIssueDate;
    @FXML private TableColumn<Request, String> colIssueStatus;
    @FXML private Button openIssuePageBtn;

    private final AuthService authService = new AuthServiceImpl();
    private final StudentService studentService = new StudentServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final RoomService roomService = new RoomServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();

    private StudentLayoutController layoutController;
    private String currentStudentId;

    public void setLayoutController(StudentLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        colMateId.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStudentId()));
        colMateName.setCellValueFactory(cell -> {
            Student s = cell.getValue();
            String suffix = s.getStudentId().equals(currentStudentId) ? " (You)" : "";
            return new SimpleStringProperty(s.getFullName() + suffix);
        });
        colMatePhone.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPhone()));

        colIssueTitle.setCellValueFactory(cell -> new SimpleStringProperty(
                "[" + cell.getValue().getRequestType() + "] " + cell.getValue().getTitle()));
        colIssueDate.setCellValueFactory(cell -> new SimpleStringProperty(UiFormat.timestamp(cell.getValue().getRequestedTime())));
        colIssueStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRequestStatus().name()));
        UiFormat.applyRequestStatusCell(colIssueStatus);
    }

    @Override
    public void refresh() {
        Account acc = Session.getAccount();
        if (acc == null) {
            return;
        }

        try {
            Optional<Student> studentOpt = authService.getStudentProfile(acc.getId());
            if (studentOpt.isEmpty()) {
                studentNameLabel.setText("Profile Missing");
                return;
            }
            Student student = studentOpt.get();
            currentStudentId = student.getStudentId();
            studentIdLabel.setText(student.getStudentId());
            studentNameLabel.setText(student.getFullName());
            studentEmailLabel.setText(student.getEmail());
            studentGenderLabel.setText(student.getGender() != null ? student.getGender().name() : "-");
            studentPhoneLabel.setText(student.getPhone());

            Optional<Contract> activeContract = contractService.getActiveContractByStudent(currentStudentId);
            if (activeContract.isEmpty()) {
                contractStatusBadge.setText("NO ROOM ASSIGNED");
                roomTitleLabel.setText("Unassigned");
                roomTypePriceLabel.setText("Waiting for room allocation");
                roomOccupancyLabel.setText("0 / 0");
                roommatesTable.setItems(FXCollections.emptyObservableList());
                recentIssuesTable.setItems(FXCollections.emptyObservableList());
                roomIssueCountBadge.setText("0");
                return;
            }

            contractStatusBadge.setText("ACTIVE RESIDENT");
            int roomId = activeContract.get().getRoomId();
            Optional<Room> roomOpt = roomService.getRoomById(roomId);
            if (roomOpt.isPresent()) {
                Room room = roomOpt.get();
                roomTitleLabel.setText("Dorm " + room.getBuilding() + " - Room " + room.getRoomNumber());
                Optional<RoomType> typeOpt = roomService.getRoomTypeById(room.getRoomTypeId());
                if (typeOpt.isPresent()) {
                    RoomType type = typeOpt.get();
                    roomOccupancyLabel.setText(room.getCurrentOccupancy() + " / " + type.getCapacity());
                    roomTypePriceLabel.setText(type.getTypeName() + " (" + UiFormat.money(type.getPrice()) + " VND)");
                }
            }

            List<Student> residents = studentService.getResidentsOfRoom(roomId);
            roommatesTable.setItems(FXCollections.observableArrayList(residents));

            List<Request> issues = requestService.getRequestsByStudent(currentStudentId);
            recentIssuesTable.setItems(FXCollections.observableArrayList(issues));
            roomIssueCountBadge.setText(String.valueOf(issues.size()));
        } catch (ServiceException e) {
            roomTitleLabel.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    private void handleOpenIssues() {
        if (layoutController != null) {
            layoutController.showIssues();
        }
    }
}
