package controller;

import hibernate.CustomHibernate;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import main.MainApp;
import models.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import static controller.DialogUtils.dataValidation;
import static controller.DialogUtils.showError;
import static controller.DialogUtils.showMessage;

public class RegistrationsController {
    private CustomHibernate custom;
    private Integer adminId;

    //-------Registracijoms-----------//
    @FXML
    private TableView<Registration> regTable;
    @FXML
    private TableColumn<Registration, Integer> regIdColumn;
    @FXML
    private TableColumn<Registration, String> dateColumn;
    @FXML
    private TableColumn<Registration, String> timeColumn;
    @FXML
    private TableColumn<Registration, String> clientColumn;
    @FXML
    private TableColumn<Registration, String> petColumn;
    @FXML
    private TableColumn<Registration, String> serviceColumn;
    @FXML
    private TableColumn<Registration, String> vetColumn;
    @FXML
    private TableColumn<Registration, String> groomerColumn;
    @FXML
    private TableColumn<Registration, String> statusColumn;
    @FXML
    private TextField searchField;
    private final ObservableList<Registration> data = FXCollections.observableArrayList();

    @FXML
    void initialize() {
        custom = MainApp.custom;
        //Registraciju lentele
        regIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        dateColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getDate()));
        timeColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getTime()));
        clientColumn.setCellValueFactory(c -> {
            Client client = c.getValue().getClient();
            return new ReadOnlyObjectWrapper<>(client == null ? "-" : client.getName());
        });
        petColumn.setCellValueFactory(c -> {
            Pet pet = c.getValue().getPet();
            return new ReadOnlyObjectWrapper<>(pet == null ? "-" : pet.getName());
        });
        serviceColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getService() == null ? "-" : c.getValue().getService().getName()));
        vetColumn.setCellValueFactory(c -> {
            Vet vet = c.getValue().getVet();
            return new ReadOnlyObjectWrapper<>(vet == null ? "-" : vet.getName());
        });
        groomerColumn.setCellValueFactory(c -> {
            Groomer groomer = c.getValue().getGroomer();
            return new ReadOnlyObjectWrapper<>(groomer == null ? "-" : groomer.getName());
        });
        statusColumn.setCellValueFactory(c -> {
            Registration registration = c.getValue();
            String status = registration.getStatus().name();
            return new ReadOnlyObjectWrapper<>(status);
        });

        TableSearch.setup(regTable, searchField, data);

    }

    @FXML
    private void openRegistrationDetails() {
        Registration registration = regTable.getSelectionModel().getSelectedItem();
        if (registration == null) {
            showError("Selection required", "Select a registration first.");
            return;
        }
        RegistrationDetailsDialog.show(regTable.getScene().getWindow(), adminId, null, registration.getId());
        refreshRegistrations();
    }

    //REGISTRACIJU TAB-----------------------------------------------------------------------------------------------------------------------
    //PRIDETI REGISTRACIJA
    public void openRegistrationAdd(ActionEvent actionEvent) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Add registration");
        dialog.initOwner(regTable.getScene().getWindow());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ChoiceBox<Pet> petChoice = new ChoiceBox<>();
        ChoiceBox<CareService> serviceChoice = new ChoiceBox<>();
        ChoiceBox<User> specialistChoice = new ChoiceBox<>();
        ChoiceBox<PetSize> sizeChoice = new ChoiceBox<>();
        sizeChoice.getItems().setAll(PetSize.values());

        try {
            serviceChoice.getItems().setAll(custom.getCompanyServices(adminId, null).stream()
                    .filter(service -> service.isActive() && service.getCompany().isActive()).toList());
            petChoice.getItems().setAll(custom.getAll(Pet.class, "owner"));
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
            return;
        } catch (PersistenceException e) {
            showError("Error", "Could not load pets and services.");
            return;
        }

        dialog.getDialogPane().lookupButton(ButtonType.OK).setDisable(true);
        serviceChoice.valueProperty().addListener((observable, oldService, newService) -> {
            specialistChoice.getItems().clear();
            dialog.getDialogPane().lookupButton(ButtonType.OK).setDisable(true);
            if (newService == null) return;
            try {
                CareService service = custom.getCareService(adminId, null, newService.getId());
                specialistChoice.getItems().setAll(service.getEmployees().stream()
                        .filter(employee -> !employee.isBlocked()).toList());
                dialog.getDialogPane().lookupButton(ButtonType.OK).setDisable(false);
            } catch (SecurityException e) {
                showError("Access denied", e.getMessage());
            } catch (IllegalArgumentException e) {
                showError("Cannot load service", e.getMessage());
            } catch (PersistenceException e) {
                showError("Error", "Could not load service employees.");
            }
        });

        DatePicker dateField = new DatePicker();
        TextField timeField = new TextField();
        timeField.setPromptText("HH:mm");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Pet:"), petChoice);
        grid.addRow(1, new Label("Pet size:"), sizeChoice);
        grid.addRow(2, new Label("Service:"), serviceChoice);
        grid.addRow(3, new Label("Specialist:"), specialistChoice);
        grid.addRow(4, new Label("Date:"), dateField);
        grid.addRow(5, new Label("Time:"), timeField);
        dialog.getDialogPane().setContent(grid);

        dataValidation(dialog, ButtonType.OK, () -> {
            Pet pet = petChoice.getValue();
            CareService service = serviceChoice.getValue();
            User specialist = specialistChoice.getValue();

            if (pet == null || service == null || specialist == null || sizeChoice.getValue() == null
                    || dateField.getValue() == null) {
                throw new IllegalArgumentException("Please select a pet, size, service, specialist and date.");
            }

            LocalTime time;
            try {
                time = LocalTime.parse(timeField.getText().trim());
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Enter a valid time!");
            }

            try {
                custom.createRegistration(adminId, pet.getId(), service.getId(), specialist.getId(),
                        sizeChoice.getValue(), dateField.getValue().toString(), time.toString());
            } catch (SecurityException e) {
                throw new IllegalArgumentException(e.getMessage(), e);
            } catch (PersistenceException e) {
                throw new IllegalArgumentException("Could not save the registration.", e);
            }

            refreshRegistrations();
            return null;
        });

        dialog.showAndWait();
    }

    //REDAGUOTI REGISTRACIJA
    public void openRegistrationEdit(ActionEvent actionEvent) {
        Registration registration = regTable.getSelectionModel().getSelectedItem();
        if (registration == null) {
            showError("Selection required", "Select a registration first.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit registration");
        dialog.initOwner(regTable.getScene().getWindow());
        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);
        DatePicker dateField = new DatePicker(LocalDate.parse(registration.getDate()));
        TextField timeField = new TextField(registration.getTime());
        timeField.setPromptText("HH:mm");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Date:"), dateField);
        grid.addRow(1, new Label("Time:"), timeField);
        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().lookupButton(saveButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (dateField.getValue() == null) throw new IllegalArgumentException("Select a date.");
                LocalTime time = LocalTime.parse(timeField.getText().trim());
                custom.updateRegistrationTime(adminId, registration.getId(), dateField.getValue().toString(), time.toString());
            } catch (DateTimeParseException e) {
                event.consume();
                showError("Invalid data", "Enter a valid time (HH:mm).");
            } catch (IllegalArgumentException | IllegalStateException e) {
                event.consume();
                showError("Cannot save registration", e.getMessage());
            } catch (SecurityException e) {
                event.consume();
                showError("Access denied", e.getMessage());
            } catch (PersistenceException e) {
                event.consume();
                showError("Error", "Could not save registration.");
            }
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == saveButton) refreshRegistrations();
    }

    //ISTRINTI REGISTRACIJA
    @FXML
    public void openRegistrationDelete(ActionEvent event) {
        Registration registration = regTable.getSelectionModel().getSelectedItem();
        if (registration == null) {
            showError("Error", "Please select a registration!");
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete registration (ID " + registration.getId() + ")?",
                ButtonType.YES,
                ButtonType.NO
        );
        confirm.setTitle("Delete registration");
        confirm.setHeaderText("Are you sure?");

        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }

        try {
            custom.delete(registration);
        } catch (PersistenceException e) {
            e.printStackTrace();
            showError("Error", "Could not delete the registration.");
            return;
        }

        refreshRegistrations();
        showMessage("Success", "Registration deleted successfully!");
    }

    void setAdmin(Admin admin) {
        adminId = admin == null ? null : admin.getId();
    }

    void refreshRegistrations() {
        data.setAll(
                custom.getAll(Registration.class, "client pet vet groomer service")
        );
    }
}
