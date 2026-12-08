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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static controller.DialogUtils.showError;

public class ServicesController {
    private CustomHibernate custom;
    private Integer userId;
    private Integer companyId;
    private boolean managerView;

    @FXML
    private TableView<CareService> servicesTable;
    @FXML
    private TableColumn<CareService, Integer> serviceIdColumn;
    @FXML
    private TableColumn<CareService, String> serviceNameColumn;
    @FXML
    private TableColumn<CareService, ServiceType> serviceTypeColumn;
    @FXML
    private TableColumn<CareService, String> serviceCompanyColumn;
    @FXML
    private TableColumn<CareService, BigDecimal> servicePriceColumn;
    @FXML
    private TableColumn<CareService, Integer> serviceDurationColumn;
    @FXML
    private TableColumn<CareService, String> serviceActiveColumn;
    @FXML
    private TextField searchField;
    @FXML
    private Label companyLabel;
    private final ObservableList<CareService> data = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        custom = MainApp.custom;

        serviceIdColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        serviceNameColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getName()));
        serviceTypeColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getType()));
        serviceCompanyColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getCompany().getName()));
        servicePriceColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getPrice()));
        serviceDurationColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().getDurationMinutes()));
        serviceActiveColumn.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().isActive() ? "Active" : "Inactive"));

        TableSearch.setup(servicesTable, searchField, data);
    }

    public void setAdmin(Admin admin) {
        userId = admin == null ? null : admin.getId();
        companyId = null;
        managerView = false;
        companyLabel.setText("All companies");
        refreshServices();
    }

    public void setManagerCompany(Integer managerId, Company company) {
        userId = managerId;
        companyId = company == null ? null : company.getId();
        managerView = true;
        companyLabel.setText(company == null ? "Select a company above." : "Company: " + company.getName());
        refreshServices();
    }

    @FXML
    private void openServiceCreate() {
        openServiceDialog(null);
    }

    @FXML
    private void openServiceEdit() {
        CareService selected = servicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Selection required", "Select a service first.");
            return;
        }
        openServiceDialog(selected);
    }

    private void openServiceDialog(CareService selected) {
        if (userId == null || (managerView && companyId == null)) {
            showError("Selection required", "Select a company first.");
            return;
        }

        boolean editing = selected != null;
        CareService serviceForEdit;
        Company company;
        List<User> employees;
        try {
            serviceForEdit = editing ? custom.getCareService(userId, companyId, selected.getId()) : null;
            if (editing) {
                company = serviceForEdit.getCompany();
            } else if (managerView) {
                company = custom.getManagerCompanies(userId).stream()
                        .filter(c -> c.getId().equals(companyId)).findFirst()
                        .orElseThrow(() -> new SecurityException("Company access denied."));
            } else {
                List<Company> companies = custom.getAll(Company.class, "");
                if (companies.isEmpty()) {
                    showError("Selection required", "Create a company first.");
                    return;
                }
                ChoiceDialog<Company> companyDialog = new ChoiceDialog<>(companies.getFirst(), companies);
                companyDialog.setTitle("Create service");
                companyDialog.setHeaderText("Select the service company.");
                companyDialog.initOwner(servicesTable.getScene().getWindow());
                company = companyDialog.showAndWait().orElse(null);
                if (company == null) return;
            }

            employees = (managerView ? custom.getManagerCompanyEmployees(userId, company.getId())
                    : custom.getCompanyEmployees(company.getId())).stream().filter(employee -> !employee.isBlocked()
                            || editing && serviceForEdit.getEmployees().stream()
                            .anyMatch(assigned -> assigned.getId().equals(employee.getId())))
                    .toList();
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
            return;
        } catch (IllegalArgumentException e) {
            showError("Cannot edit service", e.getMessage());
            return;
        } catch (PersistenceException e) {
            showError("Error", "Could not load service details.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(editing ? "Edit service" : "Create service");
        dialog.setHeaderText("Company: " + company.getName());
        dialog.initOwner(servicesTable.getScene().getWindow());
        dialog.setResizable(true);

        ButtonType saveButton = new ButtonType(editing ? "Save" : "Create", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Check-up");
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        descriptionField.setWrapText(true);
        ComboBox<ServiceType> typeField = new ComboBox<>();
        typeField.getItems().setAll(ServiceType.values());
        typeField.getSelectionModel().selectFirst();
        TextField priceField = new TextField();
        priceField.setPromptText("e.g. 25.50");
        TextField durationField = new TextField();
        durationField.setPromptText("e.g. 30");
        CheckBox activeField = new CheckBox("Service is available");
        activeField.setSelected(true);

        ListView<PetType> petTypesField = new ListView<>();
        petTypesField.getItems().setAll(PetType.values());
        petTypesField.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        petTypesField.setPrefHeight(110);
        ListView<PetSize> petSizesField = new ListView<>();
        petSizesField.getItems().setAll(PetSize.values());
        petSizesField.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        petSizesField.setPrefHeight(80);
        ListView<User> employeesField = new ListView<>();
        employeesField.getItems().setAll(employees);
        employeesField.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        employeesField.setPrefHeight(110);
        employeesField.setPlaceholder(new Label("No available employees"));
        employeesField.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(User employee, boolean empty) {
                super.updateItem(employee, empty);
                setText(empty || employee == null ? null : employee.getName()
                        + " (" + employee.getClass().getSimpleName() + ")" + (employee.isBlocked() ? " [blocked]" : ""));
            }
        });

        if (editing) {
            nameField.setText(serviceForEdit.getName());
            descriptionField.setText(serviceForEdit.getDescription());
            typeField.setValue(serviceForEdit.getType());
            priceField.setText(serviceForEdit.getPrice().toPlainString());
            durationField.setText(String.valueOf(serviceForEdit.getDurationMinutes()));
            activeField.setSelected(serviceForEdit.isActive());
            serviceForEdit.getPetTypes().forEach(petTypesField.getSelectionModel()::select);
            serviceForEdit.getPetSizes().forEach(petSizesField.getSelectionModel()::select);
            employees.stream().filter(employee -> serviceForEdit.getEmployees().stream()
                            .anyMatch(assigned -> assigned.getId().equals(employee.getId())))
                    .forEach(employeesField.getSelectionModel()::select);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Description:"), descriptionField);
        grid.addRow(2, new Label("Type:"), typeField);
        grid.addRow(3, new Label("Price (EUR):"), priceField);
        grid.addRow(4, new Label("Duration (min):"), durationField);
        grid.addRow(5, new Label("Active:"), activeField);
        grid.addRow(6, new Label("Pet types:"), petTypesField);
        grid.addRow(7, new Label("Pet sizes:"), petSizesField);
        grid.addRow(8, new Label("Employees (optional):"), employeesField);
        grid.add(new Label("Use Ctrl or Shift to select several items."), 0, 9, 2, 1);

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefViewportHeight(500);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setPrefWidth(580);

        dialog.getDialogPane().lookupButton(saveButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                BigDecimal price = new BigDecimal(priceField.getText().trim().replace(',', '.'));
                int duration = Integer.parseInt(durationField.getText().trim());
                custom.createEditCareService(userId, company.getId(), editing ? serviceForEdit.getId() : null,
                        nameField.getText(), descriptionField.getText(), typeField.getValue(), price, duration,
                        activeField.isSelected(), new ArrayList<>(petTypesField.getSelectionModel().getSelectedItems()),
                        new ArrayList<>(petSizesField.getSelectionModel().getSelectedItems()),
                        employeesField.getSelectionModel().getSelectedItems().stream().map(User::getId).toList());
            } catch (NumberFormatException e) {
                event.consume();
                showError("Invalid data", "Enter a valid price and a whole number of minutes.");
            } catch (IllegalArgumentException e) {
                event.consume();
                showError("Invalid data", e.getMessage());
            } catch (SecurityException e) {
                event.consume();
                showError("Access denied", e.getMessage());
            } catch (PersistenceException e) {
                event.consume();
                showError("Error", "Could not save service.");
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == saveButton) refreshServices();
    }

    @FXML
    private void refreshServices() {
        data.clear();
        if (userId == null || (managerView && companyId == null)) return;

        try {
            data.setAll(custom.getCompanyServices(userId, companyId));
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load services.");
        }
    }
}
