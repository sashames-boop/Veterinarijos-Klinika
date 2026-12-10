package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import main.MainApp;
import models.ProfileComment;

import java.util.List;

import static controller.DialogUtils.*;

final class CommentsDialog {
    private final Integer userId;
    private final TableView<ProfileComment> commentsTable = new TableView<>();
    private final ObservableList<ProfileComment> data = FXCollections.observableArrayList();

    private CommentsDialog(Integer userId) { this.userId = userId; }

    static void show(Window owner, Integer userId) {
        new CommentsDialog(userId).open(owner);
    }

    private void open(Window owner) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Profile comments");
        dialog.setHeaderText("All profiles. Parent ID links a reply to its original comment.");
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        commentsTable.getColumns().setAll(List.of(
                column("ID", 50, ProfileComment::getId),
                column("Parent ID", 75, comment -> comment.getParent() == null ? null : comment.getParent().getId()),
                column("Author ID", 85, comment -> comment.getAuthor().getId()),
                column("Author", 150, comment -> comment.getAuthor().getName()),
                column("Profile", 200, comment -> comment.getCompany() != null ? "Company: " + comment.getCompany().getName()
                        : "Employee: " + comment.getEmployee().getName()),
                column("Comment", 280, comment -> comment.isDeleted() ? "[Deleted]" : comment.getText()),
                column("Created", 150, comment -> dateTime(comment.getCreatedAt())),
                column("Status", 85, comment -> comment.isDeleted() ? "Deleted" : "Active")));
        commentsTable.setPlaceholder(new Label("No comments."));
        TextArea text = readOnlyText("");
        text.setPrefRowCount(5);
        commentsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldComment, comment) ->
                text.setText(comment == null ? "" : comment.isDeleted() ? "[Deleted]" : comment.getText()));

        TextField searchField = new TextField();
        searchField.setPromptText("Search...");
        TableSearch.setup(commentsTable, searchField, data);
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> refreshComments());
        Button deleteButton = new Button("Delete selected");
        deleteButton.setOnAction(event -> {
            ProfileComment selected = commentsTable.getSelectionModel().getSelectedItem();
            if (selected == null || selected.isDeleted()) {
                showError("Selection required", "Select an active comment first.");
                return;
            }
            if (confirm(owner, "Delete this comment? Replies will remain.") && runAction(() ->
                    MainApp.custom.deleteProfileComment(userId, selected.getId()))) refreshComments();
        });
        HBox buttons = new HBox(10, searchField, refreshButton, deleteButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(10, buttons, commentsTable, text);
        content.setPadding(new Insets(10));
        VBox.setVgrow(commentsTable, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(1000, 580);
        if (refreshComments()) dialog.showAndWait();
    }

    private boolean refreshComments() {
        data.clear();
        return runAction(() -> data.setAll(MainApp.custom.getProfileComments(userId)));
    }
}
