package controller;

import hibernate.CustomHibernate;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import main.MainApp;
import models.RegistrationMessage;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static controller.DialogUtils.*;

final class RegistrationMessagesDialog {
    private final CustomHibernate custom = MainApp.custom;
    private final Integer userId;
    private final Integer companyId;
    private final Integer registrationId;
    private final boolean managerView;
    private final TableView<RegistrationMessage> messagesTable = new TableView<>();
    private final ObservableList<RegistrationMessage> data = FXCollections.observableArrayList();
    private final TextArea messageText = readOnlyText("");
    private final TextArea replyText = new TextArea();

    private RegistrationMessagesDialog(Integer userId, Integer companyId, Integer registrationId) {
        this.userId = userId;
        this.companyId = companyId;
        this.registrationId = registrationId;
        managerView = companyId != null;
    }

    static void show(Window owner, Integer userId, Integer companyId, Integer registrationId) {
        new RegistrationMessagesDialog(userId, companyId, registrationId).open(owner);
    }

    private boolean unread(RegistrationMessage message) {
        return managerView && !message.isDeleted() && !message.getSender().getId().equals(userId)
                && !message.getReadAt().containsKey(userId);
    }

    private void open(Window owner) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Registration messages");
        dialog.setHeaderText("Registration #" + registrationId);
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        messagesTable.getColumns().setAll(List.of(
                column("ID", 55, RegistrationMessage::getId),
                column("Sender", 150, message -> message.getSender().getName()),
                column("Message", 280, message -> message.isDeleted() ? "[Deleted]" : message.getText()),
                column("Sent", 150, message -> dateTime(message.getSentAt())),
                column("Edited", 150, message -> dateTime(message.getEditedAt())),
                column("Status", 90, message -> message.isDeleted() ? "Deleted" : !managerView ? "-" : unread(message) ? "Unread" : "Read")));
        messagesTable.setPlaceholder(new Label("No messages for this registration."));
        messagesTable.setRowFactory(table -> new TableRow<>() {
            @Override protected void updateItem(RegistrationMessage message, boolean empty) {
                super.updateItem(message, empty);
                setStyle(!empty && message != null && unread(message) ? "-fx-font-weight: bold;" : "");
            }
        });
        Label readBy = new Label();
        readBy.setWrapText(true);
        messagesTable.getSelectionModel().selectedItemProperty().addListener((observable, oldMessage, message) -> {
            messageText.setText(message == null ? "" : message.isDeleted() ? "[Deleted]" : message.getText());
            String readers = message == null ? "" : message.getReadAt().entrySet().stream()
                    .filter(entry -> !entry.getKey().equals(message.getSender().getId()))
                    .sorted(Map.Entry.comparingByKey())
                    .map(entry -> "User #" + entry.getKey() + ": " + dateTime(entry.getValue()))
                    .collect(Collectors.joining("; "));
            readBy.setText(readers.isEmpty() ? "Not yet read by other participants." : "Read by: " + readers);
        });
        messageText.setPrefRowCount(3);

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> refreshMessages());
        Button deleteButton = new Button("Delete selected");
        deleteButton.setOnAction(event -> deleteMessage(owner));
        HBox buttons = new HBox(10, refreshButton, deleteButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(10, buttons, messagesTable, messageText, readBy);

        if (managerView) {
            Button readButton = new Button("Mark as read");
            readButton.setOnAction(event -> {
                if (runAction(() -> custom.markRegistrationMessagesRead(userId, companyId, registrationId))) refreshMessages();
            });
            Button editButton = new Button("Edit selected");
            editButton.setOnAction(event -> editMessage(owner));
            buttons.getChildren().addAll(readButton, editButton);
            replyText.setPromptText("Write a message (up to 4000 characters)");
            replyText.setWrapText(true);
            replyText.setPrefRowCount(3);
            Button sendButton = new Button("Send");
            sendButton.setOnAction(event -> {
                if (runAction(() -> custom.createEditRegistrationMessage(userId, companyId, registrationId, null, replyText.getText()))) {
                    replyText.clear();
                    refreshMessages();
                }
            });
            HBox sendButtons = new HBox(sendButton);
            sendButtons.setAlignment(Pos.CENTER_RIGHT);
            content.getChildren().addAll(new Label("Unread messages are bold. Use Mark as read after reading."), replyText, sendButtons);
        }
        content.setPadding(new Insets(10));
        VBox.setVgrow(messagesTable, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(950, 650);
        messagesTable.setItems(data);
        if (refreshMessages()) dialog.showAndWait();
    }

    private boolean refreshMessages() {
        data.clear();
        return runAction(() -> data.setAll(custom.getRegistrationMessages(userId, companyId, registrationId)));
    }

    private void editMessage(Window owner) {
        RegistrationMessage selected = messagesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isDeleted() || !selected.getSender().getId().equals(userId)) {
            showError("Selection required", "Select one of your active messages.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit message");
        dialog.initOwner(owner);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextArea text = new TextArea(selected.getText());
        text.setWrapText(true);
        dialog.getDialogPane().setContent(text);
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            if (!runAction(() -> custom.createEditRegistrationMessage(userId, companyId, registrationId, selected.getId(), text.getText()))) event.consume();
        });
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) refreshMessages();
    }

    private void deleteMessage(Window owner) {
        RegistrationMessage selected = messagesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isDeleted()) {
            showError("Selection required", "Select an active message first.");
            return;
        }
        if (confirm(owner, "Delete the selected message?") && runAction(() ->
                custom.deleteRegistrationMessage(userId, companyId, registrationId, selected.getId()))) refreshMessages();
    }
}
