package controller;

import jakarta.persistence.PersistenceException;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.stage.Window;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import java.util.function.Supplier;

final class DialogUtils {
    private DialogUtils() {}

    static <T> void dataValidation(Dialog<T> dialog, ButtonType submitButton,
                                    Supplier<T> validator) {
        ObjectProperty<T> validResult = new SimpleObjectProperty<>();
        dialog.getDialogPane().lookupButton(submitButton).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                validResult.set(validator.get());
            } catch (IllegalArgumentException e) {
                event.consume();
                showError("Error", e.getMessage());
            }
        });
        dialog.setResultConverter(button -> button == submitButton ? validResult.get() : null);
        // jeigu submitButton - true(clicked), tada gerasusRezultatas.get() grazins rezultata, kitaip grazins null
    }

    // Bendros nauju dialogu detales, kad kiekviename nereiketu kartoti to paties kodo.
    static <T, V> TableColumn<T, V> column(String title, double width,
                                               Function<T, V> value) {
        TableColumn<T, V> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return column;
    }

    static TextArea readOnlyText(String value) {
        TextArea field = new TextArea(value);
        field.setEditable(false);
        field.setWrapText(true);
        return field;
    }

    static String dateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    static boolean confirm(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.initOwner(owner);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    static boolean runAction(Runnable action) {
        try {
            action.run();
            return true;
        } catch (SecurityException e) {
            showError("Access denied", e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError("Cannot complete action", e.getMessage());
        } catch (PersistenceException e) {
            showError("Error", "Could not complete the database operation. Refresh and try again.");
        }
        return false;
    }

    static Double optionalCoordinate(String value, double limit) {
        if (value == null || value.isBlank()) return null;
        try {
            double coordinate = Double.parseDouble(value.trim().replace(',', '.'));
            if (Double.isFinite(coordinate) && coordinate >= -limit && coordinate <= limit) return coordinate;
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Enter a coordinate between " + -limit + " and " + limit + ".");
    }

    static void showMessage(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
