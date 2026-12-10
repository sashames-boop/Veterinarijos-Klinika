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
import models.Review;

import java.util.List;

import static controller.DialogUtils.*;

final class ReviewsDialog {
    private final Integer userId;
    private final TableView<Review> reviewsTable = new TableView<>();
    private final ObservableList<Review> data = FXCollections.observableArrayList();

    private ReviewsDialog(Integer userId) { this.userId = userId; }

    static void show(Window owner, Integer userId) {
        new ReviewsDialog(userId).open(owner);
    }

    private void open(Window owner) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reviews");
        dialog.setHeaderText("Hidden reviews do not contribute to ratings. Their original text is preserved.");
        dialog.initOwner(owner);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        reviewsTable.getColumns().setAll(List.of(
                column("ID", 50, Review::getId),
                column("Registration", 90, review -> review.getRegistration().getId()),
                column("Author ID", 85, review -> review.getAuthor().getId()),
                column("Author", 130, review -> review.getAuthor().getName()),
                column("Target", 100, Review::getTarget),
                column("Rated person / company", 180, review -> review.getTargetCompany() != null
                        ? review.getTargetCompany().getName() : review.getTargetUser().getName()),
                column("Rating", 65, Review::getRating),
                column("Pet rating", 80, Review::getPetRating),
                column("Pet", 110, review -> review.getTargetPet() == null ? "-" : review.getTargetPet().getName()),
                column("Comment", 240, Review::getComment),
                column("Created", 150, review -> dateTime(review.getCreatedAt())),
                column("Status", 75, review -> review.isActive() ? "Active" : "Hidden")));
        reviewsTable.setPlaceholder(new Label("No reviews."));
        TextArea text = readOnlyText("");
        text.setPrefRowCount(5);
        reviewsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldReview, review) ->
                text.setText(review == null ? "" : review.getComment()));

        TextField searchField = new TextField();
        searchField.setPromptText("Search...");
        TableSearch.setup(reviewsTable, searchField, data);
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(event -> refreshReviews());
        Button activeButton = new Button("Hide / restore selected");
        activeButton.setOnAction(event -> {
            Review selected = reviewsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Selection required", "Select a review first.");
                return;
            }
            if (confirm(owner, selected.isActive() ? "Hide the selected review?" : "Restore the selected review?") && runAction(() ->
                    MainApp.custom.changeReviewActive(userId, selected.getId(), !selected.isActive()))) refreshReviews();
        });
        HBox buttons = new HBox(10, searchField, refreshButton, activeButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(10, buttons, reviewsTable, text);
        content.setPadding(new Insets(10));
        VBox.setVgrow(reviewsTable, Priority.ALWAYS);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(1050, 580);
        if (refreshReviews()) dialog.showAndWait();
    }

    private boolean refreshReviews() {
        data.clear();
        return runAction(() -> data.setAll(MainApp.custom.getReviews(userId)));
    }
}
