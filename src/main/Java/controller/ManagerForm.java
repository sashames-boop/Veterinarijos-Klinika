package controller;

import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import main.MainApp;
import models.Company;
import models.Manager;
import models.Registration;
import models.User;

import java.io.IOException;

import static controller.DialogUtils.showError;

public class ManagerForm {
    private Integer managerId;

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
    private TableView<Registration> registrationsTable;
    @FXML
    private TableColumn<Registration, Integer> registrationIdColumn;
    @FXML
    private TableColumn<Registration, String> registrationDateTimeColumn;
    @FXML
    private TableColumn<Registration, String> registrationPetColumn;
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

        companiesTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldCompany, newCompany) -> {
                    refreshEmployees();
                    refreshRegistrations();
                });

        //registration table
        registrationIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        registrationDateTimeColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getDate() + " " + c.getValue().getTime()));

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
                        c.getValue().isCancelled() ? "Cancelled" : c.getValue().isConfirmed() ? "Confirmed" : "Pending"));
    }

    public void setManager(Manager manager) {
        managerId = manager.getId();
        refreshCompanies();
    }


    @FXML
    private void logout() throws IOException {
        managerId = null;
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