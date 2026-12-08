package controller;

import hibernate.CustomHibernate;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import main.MainApp;
import models.*;

import java.math.BigDecimal;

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
