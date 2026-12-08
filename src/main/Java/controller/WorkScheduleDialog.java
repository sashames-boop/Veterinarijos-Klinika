package controller;

import hibernate.CustomHibernate;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import main.MainApp;
import models.User;
import models.WorkSchedule;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import static controller.DialogUtils.showError;

final class WorkScheduleDialog {
    private final CustomHibernate custom = MainApp.custom;
    private final Integer userId;
    private final Integer companyId;
    private final User employee;
    private final Window owner;
    private final TableView<WorkSchedule> schedulesTable = new TableView<>();

    private WorkScheduleDialog(Window owner, Integer userId, Integer companyId, User employee) {
        this.owner = owner;
        this.userId = userId;
        this.companyId = companyId;
        this.employee = employee;
    }

    static void show(Window owner, Integer userId, Integer companyId, User employee) {
        new WorkScheduleDialog(owner, userId, companyId, employee).open();
    }

    private void open() {
        TableColumn<WorkSchedule, DayOfWeek> dayColumn = new TableColumn<>("Day");
        dayColumn.setPrefWidth(130);
        dayColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDayOfWeek()));
        TableColumn<WorkSchedule, String> startColumn = new TableColumn<>("Start");
        startColumn.setPrefWidth(90);
        startColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(timeText(c.getValue().getStartTime())));
        TableColumn<WorkSchedule, String> endColumn = new TableColumn<>("End");
        endColumn.setPrefWidth(90);
        endColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(timeText(c.getValue().getEndTime())));
        TableColumn<WorkSchedule, String> breakStartColumn = new TableColumn<>("Break start");
        breakStartColumn.setPrefWidth(100);
        breakStartColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(timeText(c.getValue().getBreakStart())));
        TableColumn<WorkSchedule, String> breakEndColumn = new TableColumn<>("Break end");
        breakEndColumn.setPrefWidth(100);
        breakEndColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(timeText(c.getValue().getBreakEnd())));
        TableColumn<WorkSchedule, Integer> capacityColumn = new TableColumn<>("Max animals");
        capacityColumn.setPrefWidth(130);
        capacityColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getCapacity()));
        schedulesTable.getColumns().setAll(List.of(dayColumn, startColumn, endColumn,
                breakStartColumn, breakEndColumn, capacityColumn));
        schedulesTable.setPlaceholder(new Label("No working days configured."));
        if (!refreshSchedules()) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Work schedule");
        dialog.setHeaderText("Employee: " + employee.getName());
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> refreshSchedules());
        Button deleteButton = new Button("Delete day");
        deleteButton.setOnAction(event -> deleteSchedule());
        Button editButton = new Button("Edit day");
        editButton.setOnAction(event -> {
            WorkSchedule selected = schedulesTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Selection required", "Select a working day first.");
                return;
            }
            openScheduleEdit(selected);
        });
        Button createButton = new Button("Create day");
        createButton.setOnAction(event -> openScheduleEdit(null));
        HBox buttons = new HBox(10, refreshButton, deleteButton, editButton, createButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(10));
        VBox content = new VBox(12, buttons, schedulesTable);
        VBox.setVgrow(schedulesTable, javafx.scene.layout.Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(760, 440);
        dialog.showAndWait();
    }

    private String timeText(LocalTime time) {
        return time == null ? "-" : time.toString();
    }

    private boolean refreshSchedules() {
        schedulesTable.getItems().clear();
        try {
            schedulesTable.getItems().setAll(custom.getEmployeeWorkSchedules(userId, companyId, employee.getId()));
            return true;
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (IllegalArgumentException e) {
            showError("Cannot load schedule", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load work schedule.");
        }
        return false;
    }

    private void openScheduleEdit(WorkSchedule scheduleForEdit) {
        boolean editing = scheduleForEdit != null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit working day" : "Create working day");
        dialog.setHeaderText("Employee: " + employee.getName());
        dialog.initOwner(schedulesTable.getScene().getWindow());
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        ComboBox<DayOfWeek> dayField = new ComboBox<>();

        dayField.getItems().setAll(DayOfWeek.values());
        dayField.setValue(editing ? scheduleForEdit.getDayOfWeek()
                : dayField.getItems().stream().filter(day -> schedulesTable.getItems().stream()
                        .noneMatch(schedule -> schedule.getDayOfWeek() == day)).findFirst().orElse(DayOfWeek.MONDAY));
        TextField startField = new TextField(editing ? scheduleForEdit.getStartTime().toString() : "09:00");
        TextField endField = new TextField(editing ? scheduleForEdit.getEndTime().toString() : "17:00");
        TextField breakStartField = new TextField(editing && scheduleForEdit.getBreakStart() != null
                ? scheduleForEdit.getBreakStart().toString() : "");
        TextField breakEndField = new TextField(editing && scheduleForEdit.getBreakEnd() != null
                ? scheduleForEdit.getBreakEnd().toString() : "");
        TextField capacityField = new TextField(editing ? String.valueOf(scheduleForEdit.getCapacity()) : "1");
        startField.setPromptText("HH:mm");
        endField.setPromptText("HH:mm");
        breakStartField.setPromptText("HH:mm (optional)");
        breakEndField.setPromptText("HH:mm (optional)");
        capacityField.setPromptText("At least 1");


        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Day:"), dayField);
        grid.addRow(1, new Label("Start:"), startField);
        grid.addRow(2, new Label("End:"), endField);
        grid.addRow(3, new Label("Break start:"), breakStartField);
        grid.addRow(4, new Label("Break end:"), breakEndField);
        grid.addRow(5, new Label("Max animals:"), capacityField);
//        grid.add(new Label("Leave both break times empty for no break."), 0, 6, 2, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().lookupButton(saveButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                custom.createEditWorkSchedule(userId, companyId, employee.getId(),
                        editing ? scheduleForEdit.getId() : null, dayField.getValue(),
                        LocalTime.parse(startField.getText().trim()), LocalTime.parse(endField.getText().trim()),
                        breakStartField.getText().isBlank() ? null : LocalTime.parse(breakStartField.getText().trim()),
                        breakEndField.getText().isBlank() ? null : LocalTime.parse(breakEndField.getText().trim()),
                        Integer.parseInt(capacityField.getText().trim()));
            } catch (DateTimeParseException | NumberFormatException e) {
                event.consume();
                showError("Invalid data", "Enter valid times (HH:mm) and a whole number of pets.");
            } catch (IllegalArgumentException e) {
                event.consume();
                showError("Invalid data", e.getMessage());
            } catch (SecurityException e) {
                event.consume();
                showError("Access denied", e.getMessage());
            } catch (PersistenceException e) {
                event.consume();
                showError("Error", "Could not save work schedule.");
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == saveButton) refreshSchedules();
    }

    private void deleteSchedule() {
        WorkSchedule selected = schedulesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Selection required", "Select a working day first.");
            return;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Delete the selected working day?", ButtonType.YES, ButtonType.NO);
        alert.initOwner(schedulesTable.getScene().getWindow());
        if (alert.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            custom.deleteWorkSchedule(userId, companyId, employee.getId(), selected.getId());
            refreshSchedules();
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (IllegalArgumentException e) {
            showError("Cannot delete schedule", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not delete working day.");
        }
    }
}
