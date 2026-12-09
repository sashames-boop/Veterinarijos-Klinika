package controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import main.MainApp;
import models.*;

import java.io.IOException;

import static controller.DialogUtils.showError;
import static main.MainApp.entityManagerFactory;

public class ManagerForm {
    private Integer managerId;

    @FXML
    private ServicesController servicesController;

    @FXML
    private TableView<Company> companiesTable;
    @FXML
    private TableColumn<Company, Integer> companyIdColumn;
    @FXML
    private TableColumn<Company, String> companyNameColumn;
    @FXML
    private TableColumn<Company, String> companyCityColumn;
    @FXML
    private TableColumn<Company, String> companyAddressColumn;
    @FXML
    private TableView<User> employeesTable;
    @FXML
    private TableColumn<User, Integer> employeeIdColumn;
    @FXML
    private TableColumn<User, String> employeeNameColumn;
    @FXML
    private TableColumn<User, String> employeeUsernameColumn;
    @FXML
    private TableColumn<User, String> employeeRoleColumn;
    @FXML
    private TableColumn<User, String> employeeSpecializationColumn;
    @FXML
    private TableView<Registration> registrationsTable;
    @FXML
    private TableColumn<Registration, Integer> registrationIdColumn;
    @FXML
    private TableColumn<Registration, String> registrationDateTimeColumn;
    @FXML
    private TableColumn<Registration, String> registrationPetColumn;
    @FXML
    private TableColumn<Registration, String> registrationServiceColumn;
    @FXML
    private TableColumn<Registration, String> registrationClientColumn;
    @FXML
    private TableColumn<Registration, String> registrationEmployeeColumn;
    @FXML
    private TableColumn<Registration, String> registrationStatusColumn;

    @FXML
    private void initialize() {
        //company table
        companyIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        companyNameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getName()));

        companyCityColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getCity()));

        companyAddressColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getAddress()));

        //employee table
        employeeIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        employeeNameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getName()));

        employeeUsernameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getUsername()));

        employeeRoleColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getClass().getSimpleName()));

        employeeSpecializationColumn.setCellValueFactory(c -> {
            User employee = c.getValue();
            String specialization = null;

            if (employee instanceof Vet vet) {
                specialization = vet.getSpecialization();
            } else if (employee instanceof Groomer groomer) {
                specialization = groomer.getSpecialization();
            }

            return new ReadOnlyObjectWrapper<>(
                    specialization == null || specialization.isBlank()
                            ? "-" : specialization);
        });

        companiesTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldCompany, newCompany) -> {
                    refreshEmployees();
                    refreshRegistrations();
                    servicesController.setManagerCompany(managerId, newCompany);
                });

        //registration table
        registrationIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        registrationDateTimeColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getDate() + " " + c.getValue().getTime()));

        registrationServiceColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getService() == null ? "-" : c.getValue().getService().getName()));

        registrationPetColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getPet() == null ? "-" : c.getValue().getPet().getName()));

        registrationClientColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getClient() == null ? "-" : c.getValue().getClient().getName()));

        registrationEmployeeColumn.setCellValueFactory(c -> {
            Registration registration = c.getValue();
            User employee = registration.getVet() != null ? registration.getVet() : registration.getGroomer();

            return new ReadOnlyObjectWrapper<>(
                    employee == null ? "-" : employee.getName());
        });

        registrationStatusColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getStatus().name()));
    }

    @FXML
    private void openRegistrationDetails() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        Registration registration = registrationsTable.getSelectionModel().getSelectedItem();
        if (company == null || registration == null) {
            showError("Selection required", "Select a company and a registration first.");
            return;
        }
        RegistrationDetailsDialog.show(registrationsTable.getScene().getWindow(), managerId,
                company.getId(), registration.getId());
        refreshRegistrations();
    }

    @FXML
    private void confirmRegistration() {
        changeRegistrationStatus(true);
    }

    @FXML
    private void cancelRegistration() {
        changeRegistrationStatus(false);
    }

    private void changeRegistrationStatus(boolean confirm) {
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        Registration registration = registrationsTable.getSelectionModel().getSelectedItem();

        if (company == null || registration == null) {
            showError("Selection required", "Select a company and a registration first.");
            return;
        }

        if (!confirm) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Cancel the selected registration?",
                    ButtonType.YES, ButtonType.NO);
            alert.setHeaderText("Cancel registration");
            if (alert.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
                return;
            }
        }

        try {
            MainApp.custom.changeManagerRegistrationStatus(managerId, company.getId(), registration.getId(), confirm);
            refreshRegistrations();

        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError("Cannot change registration", e.getMessage());

        } catch (PersistenceException e) {
            showError("Error", "Could not update the registration.");
        }
    }

    @FXML
    private void openWorkSchedule() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        User employee = employeesTable.getSelectionModel().getSelectedItem();
        if (company == null || employee == null || managerId == null) {
            showError("Selection required", "Select a company and an employee first.");
            return;
        }
        WorkScheduleDialog.show(employeesTable.getScene().getWindow(), managerId, company.getId(), employee);
    }

    @FXML
    private void openEmployeeRegistration() {
        openEmployeeDialog(null);
    }

    @FXML
    private void openEmployeeEdit() {
        User employee = employeesTable.getSelectionModel().getSelectedItem();

        if (employee == null) {
            showError("Selection required", "Select an employee first.");
            return;
        }

        openEmployeeDialog(employee);
    }

    private void openEmployeeDialog(User employeeForEdit) {
        boolean editing = employeeForEdit != null;
        Company company = companiesTable.getSelectionModel().getSelectedItem();

        if (company == null) {
            showError("Selection required", "Select a company first.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit employee" : "Create employee");
        dialog.setHeaderText("Company: " + company.getName());
        dialog.initOwner(companiesTable.getScene().getWindow());

        ButtonType createButton = new ButtonType(editing ? "Save" : "Create", ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes().addAll(createButton, ButtonType.CANCEL);

        ComboBox<String> typeField = new ComboBox<>();
        typeField.getItems().setAll("Vet", "Groomer");
        typeField.getSelectionModel().selectFirst();

        TextField nameField = new TextField();
        nameField.setPromptText("First name Last name");
        TextField phoneField = new TextField();
        phoneField.setPromptText("+37061234567");
        TextField usernameField = new TextField();
        usernameField.setPromptText("3-20 characters");
        TextField specializationField = new TextField();
        specializationField.setPromptText("Dentistry / grooming");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("At least 6 characters");
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Repeat password");

        if (editing) {
            nameField.setText(employeeForEdit.getName());
            phoneField.setText(employeeForEdit.getPhone());
            usernameField.setText(employeeForEdit.getUsername());

            if (employeeForEdit instanceof Vet vet) {
                typeField.setValue("Vet");
                specializationField.setText(vet.getSpecialization());

            } else if (employeeForEdit instanceof Groomer groomer) {
                typeField.setValue("Groomer");
                specializationField.setText(groomer.getSpecialization());
            }

            typeField.setDisable(true);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.addRow(0, new Label("Type:"), typeField);
        grid.addRow(1, new Label("Name:"), nameField);
        grid.addRow(2, new Label("Phone:"), phoneField);
        grid.addRow(3, new Label("Username:"), usernameField);
        grid.addRow(4, new Label("Specialization:"), specializationField);
        if (!editing) {
            grid.addRow(5, new Label("Password:"), passwordField);
            grid.addRow(6, new Label("Confirm password:"), confirmPasswordField);
        }

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().lookupButton(createButton)
                .addEventFilter(ActionEvent.ACTION, event -> {
                    try {
                        String name = nameField.getText().trim();
                        String phone = phoneField.getText().trim();
                        String username = usernameField.getText().trim();
                        String specialization = specializationField.getText().trim();
                        String password = passwordField.getText();

                        if (name.length() < 3 || name.length() > 50) {
                            throw new IllegalArgumentException("Name must be between 3 and 50 characters.");
                        }

                        if (!phone.matches("\\+[0-9]{11}")) {
                            throw new IllegalArgumentException("Phone must start with + and contain 11 digits.");
                        }

                        if (username.length() < 3 || username.length() > 20) {
                            throw new IllegalArgumentException("Username must be between 3 and 20 characters.");
                        }

                        if (specialization.isBlank()
                                || specialization.length() > 255) {
                            throw new IllegalArgumentException("Specialization must contain 1–255 characters.");
                        }

                        if (editing) {
                            MainApp.custom.updateManagerEmployee(managerId, company.getId(), employeeForEdit.getId(),
                                    name, phone, username, specialization);
                        } else {
                            if (!password.equals(confirmPasswordField.getText())) {
                                throw new IllegalArgumentException("Passwords do not match.");
                            }
                            MainApp.custom.createManagerEmployee(managerId, company.getId(), name, phone, username, password,
                                    specialization, typeField.getValue());
                        }
                    } catch (IllegalArgumentException e) {
                        event.consume();
                        showError("Invalid data", e.getMessage());

                    } catch (SecurityException e) {
                        event.consume();
                        showError("Access denied", e.getMessage());

                    } catch (PersistenceException e) {
                        event.consume();
                        showError("Error", "Could not save employee. The username may already be in use.");
                    }
                });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == createButton) {
            refreshEmployees();

            if (editing) {
                refreshRegistrations();
            }
        }
    }




    public void setManager(Manager manager) {
        managerId = manager.getId();
        servicesController.setManagerCompany(managerId, null);
        refreshCompanies();
    }



    @FXML
    private void logout() throws IOException {
        managerId = null;
        servicesController.setManagerCompany(null, null);
        companiesTable.getItems().clear();
        employeesTable.getItems().clear();
        registrationsTable.getItems().clear();
        Stage stage = (Stage) companiesTable.getScene().getWindow();

        stage.setScene(new Scene(FXMLLoader.load(getClass().getResource("/veterinarija/login-form.fxml"))));
        stage.setTitle("Veterinary Clinic");
    }

    @FXML
    private void refreshCompanies() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();
        companiesTable.getItems().clear();
        employeesTable.getItems().clear();
        registrationsTable.getItems().clear();
        servicesController.setManagerCompany(managerId, null);

        try {
            companiesTable.getItems().setAll(MainApp.custom.getManagerCompanies(managerId));
            if(selected != null) {
                companiesTable.getItems().stream().filter(company ->
                        company.getId().equals(selected.getId())).findFirst().ifPresent(company ->
                        companiesTable.getSelectionModel().select(company));
            }
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load companies.");
        }
    }

    @FXML
    private void refreshEmployees() {
        employeesTable.getItems().clear();
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        if (company == null || managerId == null) {
            return;
        }

        try {
            employeesTable.getItems().setAll(MainApp.custom.getManagerCompanyEmployees(
                            managerId, company.getId()));
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load employees.");
        }
    }

    @FXML
    private void refreshRegistrations() {
        registrationsTable.getItems().clear();
        Company company = companiesTable.getSelectionModel().getSelectedItem();

        if (company == null || managerId == null) { return; }

        try {
            registrationsTable.getItems().setAll(MainApp.custom.getManagerCompanyRegistrations(managerId, company.getId()));
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load registrations.");
        }
    }
}