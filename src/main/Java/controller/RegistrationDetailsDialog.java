package controller;

import hibernate.CustomHibernate;
import jakarta.persistence.PersistenceException;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import main.MainApp;
import models.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static controller.DialogUtils.showError;

final class RegistrationDetailsDialog {
    private final CustomHibernate custom = MainApp.custom;
    private final Integer userId;
    private final Integer companyId;
    private final Integer registrationId;
    private final Window owner;
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final Tab detailsTab = new Tab("Details");
    private final TableView<Incident> incidentsTable = new TableView<>();
    private final TableView<RegistrationPhoto> photosTable = new TableView<>();
    private final TextArea incidentComment = readOnlyText("");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private RegistrationDetailsDialog(Window owner, Integer userId, Integer companyId, Integer registrationId) {
        this.owner = owner;
        this.userId = userId;
        this.companyId = companyId;
        this.registrationId = registrationId;
    }

    static void show(Window owner, Integer userId, Integer companyId, Integer registrationId) {
        new RegistrationDetailsDialog(owner, userId, companyId, registrationId).open();
    }

    private void open() {
        dialog.setTitle("Registration details");
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TabPane tabs = new TabPane(detailsTab, createIncidentsTab(), createPhotosTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> {
            if (!refreshDetails()) dialog.close();
        });
        Button messagesButton = new Button("Messages");
        messagesButton.setOnAction(event -> RegistrationMessagesDialog.show(dialog.getDialogPane().getScene().getWindow(),
                userId, companyId, registrationId));
        HBox buttons = new HBox(10, refreshButton, messagesButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(10));

        VBox content = new VBox(12, buttons, tabs);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(900, 600);
        if (refreshDetails()) dialog.showAndWait();
    }

    private boolean refreshDetails() {
        incidentsTable.getItems().clear();
        photosTable.getItems().clear();
        incidentComment.clear();
        try {
            CustomHibernate.RegistrationDetails details = custom.getRegistrationDetails(userId, companyId, registrationId);
            dialog.setHeaderText("Registration #" + details.registration().getId());
            detailsTab.setContent(createDetails(details.registration()));
            incidentsTable.getItems().setAll(details.incidents());
            photosTable.getItems().setAll(details.photos());
            return true;
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (IllegalArgumentException e) {
            showError("Cannot load registration", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not load registration details.");
        }
        return false;
    }

    private ScrollPane createDetails(Registration registration) {
        User employee = registration.getVet() != null ? registration.getVet() : registration.getGroomer();
        Company company = registration.getService() != null ? registration.getService().getCompany()
                : employee instanceof Vet vet ? vet.getCompany()
                : employee instanceof Groomer groomer ? groomer.getCompany() : null;

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));
        grid.addRow(0, new Label("Company:"), value(company == null ? null : company.getName()));
        grid.addRow(1, new Label("Service:"), value(registration.getService() == null ? null : registration.getService().getName()));
        grid.addRow(2, new Label("Client:"), value(registration.getClient() == null ? null : registration.getClient().getName()));
        grid.addRow(3, new Label("Pet:"), value(registration.getPet() == null ? null : registration.getPet().getName()));
        grid.addRow(4, new Label("Pet size:"), value(registration.getPetSize()));
        grid.addRow(5, new Label("Employee:"), value(employee == null ? null : employee.getName()));
        grid.addRow(6, new Label("Date and time:"), value(text(registration.getDate()) + " " + text(registration.getTime())));
        grid.addRow(7, new Label("Status:"), value(registration.getStatus()));
        grid.addRow(8, new Label("Started:"), value(dateTime(registration.getStartedAt())));
        grid.addRow(9, new Label("Finished:"), value(dateTime(registration.getFinishedAt())));
        grid.addRow(10, new Label("Distance:"), value(registration.getDistanceKm() == null ? null : registration.getDistanceKm() + " km"));
        grid.addRow(11, new Label("Fed:"), value(registration.getFed() == null ? null : registration.getFed() ? "Yes" : "No"));

        TextArea actions = readOnlyText(text(registration.getActions()));
        actions.setPrefRowCount(5);
        actions.setPrefWidth(620);
        grid.addRow(12, new Label("Actions:"), actions);
        GridPane.setHgrow(actions, Priority.ALWAYS);

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);
        return scrollPane;
    }

    private Tab createIncidentsTab() {
        TableColumn<Incident, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setPrefWidth(55);
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        TableColumn<Incident, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setPrefWidth(120);
        statusColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(text(c.getValue().getStatus())));
        TableColumn<Incident, String> createdColumn = new TableColumn<>("Reported");
        createdColumn.setPrefWidth(165);
        createdColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(dateTime(c.getValue().getRegistrationDate())));
        TableColumn<Incident, String> modifiedColumn = new TableColumn<>("Updated");
        modifiedColumn.setPrefWidth(165);
        modifiedColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(dateTime(c.getValue().getModificationDate())));
        TableColumn<Incident, String> commentColumn = new TableColumn<>("Comment");
        commentColumn.setPrefWidth(330);
        commentColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(text(c.getValue().getComment())));
        incidentsTable.getColumns().setAll(List.of(idColumn, statusColumn, createdColumn, modifiedColumn, commentColumn));
        incidentsTable.setPlaceholder(new Label("No incidents recorded."));
        incidentsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldIncident, newIncident) ->
                incidentComment.setText(newIncident == null ? "" : text(newIncident.getComment())));
        incidentComment.setPrefRowCount(4);

        VBox content = new VBox(10, incidentsTable, incidentComment);
        content.setPadding(new Insets(10));
        VBox.setVgrow(incidentsTable, Priority.ALWAYS);
        return new Tab("Incidents", content);
    }

    private Tab createPhotosTab() {
        TableColumn<RegistrationPhoto, Integer> idColumn = new TableColumn<>("ID");
        idColumn.setPrefWidth(65);
        idColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getId()));
        TableColumn<RegistrationPhoto, String> createdColumn = new TableColumn<>("Uploaded");
        createdColumn.setPrefWidth(180);
        createdColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(dateTime(c.getValue().getCreatedAt())));
        TableColumn<RegistrationPhoto, String> authorColumn = new TableColumn<>("Uploaded by");
        authorColumn.setPrefWidth(350);
        authorColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getUploadedBy().getName()));
        photosTable.getColumns().setAll(List.of(idColumn, createdColumn, authorColumn));
        photosTable.setPlaceholder(new Label("No photos uploaded."));

        Button openButton = new Button("View photo");
        openButton.disableProperty().bind(photosTable.getSelectionModel().selectedItemProperty().isNull());
        openButton.setOnAction(event -> openPhoto());
        HBox buttons = new HBox(10, openButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(10, buttons, photosTable);
        content.setPadding(new Insets(10));
        VBox.setVgrow(photosTable, Priority.ALWAYS);
        return new Tab("Photos", content);
    }

    private void openPhoto() {
        RegistrationPhoto selected = photosTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        try {
            // Is naujo tikrinama prieiga ir ar nuotrauka dar nepaslepta.
            RegistrationPhoto photo = custom.getRegistrationDetails(userId, companyId, registrationId).photos().stream()
                    .filter(item -> item.getId().equals(selected.getId())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Photo is no longer available. Refresh the registration."));

            Image image;
            try (var input = Files.newInputStream(photoPath(photo.getFilename()))) {
                image = new Image(input, 1100, 750, true, true);
            }
            if (image.isError()) throw new IllegalArgumentException("Could not read the photo.");

            ImageView imageView = new ImageView(image);
            imageView.setPreserveRatio(true);
            ScrollPane scrollPane = new ScrollPane(imageView);
            scrollPane.setPannable(true);
            scrollPane.setPrefViewportWidth(Math.min(image.getWidth(), 850));
            scrollPane.setPrefViewportHeight(Math.min(image.getHeight(), 550));
            Dialog<ButtonType> photoDialog = new Dialog<>();
            photoDialog.setTitle("Registration photo #" + photo.getId());
            photoDialog.initOwner(photosTable.getScene().getWindow());
            photoDialog.setResizable(true);
            photoDialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            photoDialog.getDialogPane().setContent(scrollPane);
            photoDialog.showAndWait();
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (IllegalArgumentException e) {
            showError("Cannot open photo", e.getMessage());
        } catch (IOException e) {
            showError("Cannot open photo", "Photo file was not found or cannot be read. Check the API uploads folder.");
        } catch (PersistenceException e) {
            showError("Error", "Could not load the registration photo.");
        }
    }

    private Path photoPath(String filename) throws IOException {
        String directory = System.getProperty("app.upload-dir");
        if (directory == null || directory.isBlank()) directory = System.getenv("APP_UPLOAD_DIR");
        if (directory == null || directory.isBlank()) directory = "uploads";
        Path root = Path.of(directory).toAbsolutePath().normalize().toRealPath();
        Path file = root.resolve(filename).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) throw new IOException("Photo file not found.");
        file = file.toRealPath();
        if (!file.startsWith(root)) throw new IOException("Photo file is outside the uploads folder.");
        return file;
    }

    private static TextArea readOnlyText(String value) {
        TextArea field = new TextArea(value);
        field.setEditable(false);
        field.setWrapText(true);
        return field;
    }

    private Label value(Object value) {
        Label label = new Label(text(value));
        label.setWrapText(true);
        return label;
    }

    private String text(Object value) {
        return value == null || value.toString().isBlank() ? "-" : value.toString();
    }

    private String dateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DATE_TIME);
    }
}
