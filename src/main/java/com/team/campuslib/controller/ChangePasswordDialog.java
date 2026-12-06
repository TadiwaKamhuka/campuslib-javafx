package com.team.campuslib.controller;

import com.team.campuslib.model.User;
import com.team.campuslib.service.AuthService;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;

public final class ChangePasswordDialog {

    private ChangePasswordDialog() {
    }

    // knownCurrentPassword: when not null, the "current password" field is
    // skipped and this value is sent instead (used right after login).
    // forced: the only way out besides success is "Sign out".
    public static boolean show(Window owner, List<String> stylesheets,
                               AuthService authService, User user,
                               String knownCurrentPassword, boolean forced) {
        boolean askCurrent = knownCurrentPassword == null;

        PasswordField currentField = passwordField("Current password");
        PasswordField newField = passwordField("At least 8 characters");
        PasswordField confirmField = passwordField("Repeat the new password");

        Label error = new Label();
        error.getStyleClass().add("error-label");
        error.setWrapText(true);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        error.visibleProperty().bind(error.textProperty().isNotEmpty());

        VBox content = new VBox(10);

        if (forced) {
            Label notice = new Label(
                    "You must choose a new password before you continue.");
            notice.setWrapText(true);
            content.getChildren().add(notice);
        }

        if (askCurrent) {
            content.getChildren().addAll(
                    formLabel("Current password"), currentField);
        }

        content.getChildren().addAll(
                formLabel("New password"), newField,
                formLabel("Confirm new password"), confirmField,
                error);
        content.setPadding(new Insets(10));
        content.setPrefWidth(380);

        ButtonType saveType = new ButtonType(
                "Change password", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = forced
                ? new ButtonType("Sign out", ButtonBar.ButtonData.CANCEL_CLOSE)
                : ButtonType.CANCEL;

        Dialog<ButtonType> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Change Password");
        dialog.setHeaderText(
                forced ? "Set a new password" : "Change your password");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, cancelType);
        dialog.getDialogPane().getStylesheets().addAll(stylesheets);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveType);
        saveButton.getStyleClass().add("primary-button");

        boolean[] changed = {false};

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String newPassword = newField.getText();

            if (!newPassword.equals(confirmField.getText())) {
                error.setText("The new passwords do not match.");
                event.consume();
                return;
            }

            String current = askCurrent
                    ? currentField.getText()
                    : knownCurrentPassword;

            try {
                authService.changePassword(user.getId(), current, newPassword);
                changed[0] = true;
            } catch (IllegalArgumentException | IllegalStateException exception) {
                error.setText(exception.getMessage());
                event.consume();
            } catch (RuntimeException exception) {
                exception.printStackTrace();
                error.setText(
                        "Unable to change the password. Please try again.");
                event.consume();
            }
        });

        dialog.showAndWait();
        return changed[0];
    }

    private static PasswordField passwordField(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.getStyleClass().add("input-field");
        return field;
    }

    private static Label formLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("form-label");
        return label;
    }
}