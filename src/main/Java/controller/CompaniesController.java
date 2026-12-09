package controller;

import hibernate.CustomHibernate;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import main.MainApp;
import models.*;

import java.util.List;

import static controller.DialogUtils.*;

public class CompaniesController {
    private CustomHibernate custom;
    private Integer adminId;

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
    private TableColumn<Company, String> companyManagerColumn;
    @FXML
    private TableColumn<Company, String> companyActiveColumn;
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
    private TextField searchField;
    private final ObservableList<Company> data = FXCollections.observableArrayList();


    @FXML
    private void initialize() {
        custom = MainApp.custom;

        companyIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));

        companyNameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getName()));

        companyCityColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getCity()));

        companyAddressColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getAddress()));

        companyManagerColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().getManager().getName()));

        companyActiveColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(
                        c.getValue().isActive() ? "Active" : "Inactive"));


        //employee inicializacija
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

        TableSearch.setup(companiesTable, searchField, data);
    }

    void setAdmin(Admin admin) {
        adminId = admin == null ? null : admin.getId();
    }

    @FXML
    private void openWorkSchedule() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        User employee = employeesTable.getSelectionModel().getSelectedItem();
        if (company == null || employee == null || adminId == null) {
            showError("Selection required", "Select a company and an employee first.");
            return;
        }
        WorkScheduleDialog.show(employeesTable.getScene().getWindow(), adminId, company.getId(), employee);
    }

    @FXML
    private void openCompanyCreate() {
        openCompanyDialog(null);
    }

    @FXML
    private void openCompanyEdit() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Error", "Select a company.");
            return;
        }

        openCompanyDialog(selected);
    }

    private void openCompanyDialog(Company companyForEdit) {
        boolean editing = companyForEdit != null;

        Dialog<Company> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit company" : "Create company");

        ButtonType createButton = new ButtonType(
                editing ? "Save" : "Create",
                ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes()
                .addAll(createButton, ButtonType.CANCEL);

        // Formos laukai
        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Happy Paws");
        TextField cityField = new TextField();
        cityField.setPromptText("e.g. Vilnius");
        TextField addressField = new TextField();
        addressField.setPromptText("e.g. Gedimino pr. 10");
        TextField latitudeField = new TextField();
        latitudeField.setPromptText("Optional, e.g. 54.6872");
        TextField longitudeField = new TextField();
        longitudeField.setPromptText("Optional, e.g. 25.2797");
        ComboBox<Manager> managerChoice = new ComboBox<>();
        managerChoice.setPromptText("Select manager");

        try {
            managerChoice.getItems().setAll(
                    custom.getAll(Manager.class, "").stream()
                            .filter(manager -> !manager.isBlocked() || editing && manager.getId().equals(
                                    companyForEdit.getManager().getId()))
                            .toList()
            );
        } catch (PersistenceException e) {
            showError("Error", "Could not load managers.");
            return;
        }

        if (managerChoice.getItems().isEmpty()) {
            showError("Error", "Create an active manager first.");
            return;
        }

        if (editing) {
            nameField.setText(companyForEdit.getName());
            cityField.setText(companyForEdit.getCity());
            addressField.setText(companyForEdit.getAddress());
            latitudeField.setText(companyForEdit.getLatitude() == null ? "" : companyForEdit.getLatitude().toString());
            longitudeField.setText(companyForEdit.getLongitude() == null ? "" : companyForEdit.getLongitude().toString());

            managerChoice.getItems().stream()
                    .filter(manager -> manager.getId().equals(
                            companyForEdit.getManager().getId()))
                    .findFirst()
                    .ifPresent(managerChoice::setValue);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("City:"), cityField);
        grid.addRow(2, new Label("Address:"), addressField);
        grid.addRow(3, new Label("Manager:"), managerChoice);
        grid.addRow(4, new Label("Latitude:"), latitudeField);
        grid.addRow(5, new Label("Longitude:"), longitudeField);

        dialog.getDialogPane().setContent(grid);

        // Patikriname įvestį ir paruošiame Company objektą
        dataValidation(dialog, createButton, () -> {
            String name = nameField.getText().trim();
            String city = cityField.getText().trim();
            String address = addressField.getText().trim();
            Manager manager = managerChoice.getValue();

            if (name.isBlank() || city.isBlank() || address.isBlank()) {
                throw new IllegalArgumentException("Name, city and address are required.");
            }

            if (name.length() > 255 || city.length() > 255
                    || address.length() > 255) {
                throw new IllegalArgumentException("Each text field must contain at most 255 characters.");
            }

            if (manager == null) {
                throw new IllegalArgumentException("Select a manager.");
            }

            Double latitude = optionalCoordinate(latitudeField.getText(), 90);
            Double longitude = optionalCoordinate(longitudeField.getText(), 180);
            if ((latitude == null) != (longitude == null)) {
                throw new IllegalArgumentException("Enter both coordinates or leave both empty.");
            }
            Company company = new Company(name, city, address, manager);
            company.setLatitude(latitude);
            company.setLongitude(longitude);
            return company;
        });

        // jie patvritinatas tada issaugome
        dialog.showAndWait().ifPresent(new_company -> {
            try {
                if(editing){
                    Company company = custom.getEntityById(Company.class, companyForEdit.getId());

                    if(company == null){
                        showError("Error", "Company not found.");
                        refreshCompanies();
                        return;
                    }

                    company.setName(new_company.getName());
                    company.setCity(new_company.getCity());
                    company.setAddress(new_company.getAddress());
                    company.setLatitude(new_company.getLatitude());
                    company.setLongitude(new_company.getLongitude());
                    company.setManager(new_company.getManager());

                    custom.update(company);
                } else {
                    custom.create(new_company);
                }
            } catch (PersistenceException e) {
                showError("Error", "Could not save company.");
                return;
            }

            refreshCompanies();
            showMessage("Success", editing ? "Company updated successfully." : "Company created successfully.");
        });
    }

    @FXML
    private void openCompanyDelete() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();

        if (company == null) {
            showError("Error", "Select a company.");
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete company " + company.getName() + "?",
                ButtonType.YES,
                ButtonType.NO
        );
        confirm.setTitle("Delete company");
        confirm.setHeaderText(null);

        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }

        try {
            custom.delete(company);
        } catch (PersistenceException e) {
            showError("Error", "Could not delete company. Check linked records " + "and the database connection.");
            return;
        }

        refreshCompanies();
        showMessage("Success", "Company deleted successfully.");
    }


    @FXML
    private void openEmployeeAssignment() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        if (company == null) {
            showError("Error", "Select a company.");
            return;
        }
        List<User> employees;
        try {
            employees = custom.getUsersBytType(
                    List.of(Vet.class, Groomer.class));
        } catch (PersistenceException e) {
            showError("Error", "Could not load employees.");
            return;
        }

        if (employees.isEmpty()) {
            showError("Error", "Create a vet or groomer first.");
            return;
        }

        ChoiceDialog<User> dialog = new ChoiceDialog<>(employees.getFirst(), employees);
        dialog.setTitle("Assign employee");
        dialog.setHeaderText("Company: " + company.getName());
        dialog.setContentText("Employee:");

        dialog.showAndWait().ifPresent(employee -> {
            try {
                custom.assignEmployeeToCompany(employee.getId(), company.getId());
            } catch (IllegalArgumentException e) {
                showError("Error", e.getMessage());
                return;
            } catch (PersistenceException e) {
                showError("Error", "Could not assign employee.");
                return;
            }
            refreshEmployees();

            showMessage("Success", "Employee assigned successfully.");
        });
    }

    @FXML
    private void toggleCompanyActive() {
        Company company = companiesTable.getSelectionModel().getSelectedItem();

        if (company == null) {
            showError("Error", "Select a company.");
            return;
        }

        boolean wasActive = company.isActive();
        company.setActive(!wasActive);

        try {
            custom.update(company);
        } catch (PersistenceException e) {
            company.setActive(wasActive);
            showError("Error", "Could not change company status.");
            return;
        }

        refreshCompanies();
    }

    public void refreshCompanies() {
        Company selected = companiesTable.getSelectionModel().getSelectedItem();
        data.setAll(custom.getAll(Company.class, "manager"));
        companiesTable.getSelectionModel().clearSelection();

        if (selected != null) {
            companiesTable.getItems().stream().filter(company ->
                            company.getId().equals(selected.getId())).findFirst().ifPresent(company ->
                            companiesTable.getSelectionModel().select(company));
        }
    }

    private void refreshEmployees() {
        employeesTable.getItems().clear();
        Company company = companiesTable.getSelectionModel().getSelectedItem();
        if (company == null) {return;}
        try {
            employeesTable.getItems().setAll(custom.getCompanyEmployees(company.getId()));
        } catch (PersistenceException e) {
            showError("Error", "Could not load company employees.");
        }
    }




}