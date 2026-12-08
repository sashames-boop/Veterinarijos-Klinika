package controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import models.Admin;

import java.io.IOException;

public class MainForm {
    @FXML
    private UsersController usersController;
    @FXML
    private PetsController petsController;
    @FXML
    private RegistrationsController registrationsController;
    @FXML
    private IncidentsController incidentsController;
    @FXML
    private CompaniesController companiesController;
    @FXML
    private ServicesController servicesController;
    @FXML
    private Button logoutButton;

    public void setAdmin(Admin admin) {
        usersController.setAdmin(admin);
        companiesController.setAdmin(admin);
        registrationsController.setAdmin(admin);
        petsController.refreshPets();
        usersController.refreshUsers();
        registrationsController.refreshRegistrations();
        incidentsController.refreshIncidents();
        companiesController.refreshCompanies();
        servicesController.setAdmin(admin);
    }

//    @FXML
//    private void refresh(){
//        petsController.refreshPets();
//        usersController.refreshUsers();
//        registrationsController.refreshRegistrations();
//        incidentsController.refreshIncidents();
//        companiesController.refreshCompanies();
//    }

    @FXML
    private void logout() throws IOException {
        Stage stage = (Stage) logoutButton.getScene().getWindow();

        Scene loginScene = new Scene(FXMLLoader.load(getClass().getResource("/veterinarija/login-form.fxml")));

        usersController.setAdmin(null);
        companiesController.setAdmin(null);
        registrationsController.setAdmin(null);
        servicesController.setAdmin(null);

        stage.setScene(loginScene);
        stage.setTitle("Veterinary Clinic");
    }
}
