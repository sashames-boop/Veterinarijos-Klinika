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
    private void initialize() {
        companyIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        companyNameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getName()));

        companyCityColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getCity()));

        companyAddressColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getAddress()));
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
                .addListener((observable, oldCompany, newCompany) ->
                        refreshEmployees());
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
        Stage stage = (Stage) companiesTable.getScene().getWindow();

        stage.setScene(new Scene(FXMLLoader.load(getClass().getResource("/veterinarija/login-form.fxml"))));
        stage.setTitle("Veterinary Clinic");
    }

    @FXML
    private void refreshCompanies() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();
        companiesTable.getItems().clear();
        employeesTable.getItems().clear();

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
}