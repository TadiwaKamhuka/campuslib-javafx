package com.team.campuslib.controller;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import com.team.campuslib.service.AuthService;

import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import com.team.campuslib.model.User;
import com.team.campuslib.util.SessionManager;

public class MainController {

    private static final String DASHBOARD_PAGE = "DashboardModernView.fxml";

    @FXML
    private StackPane contentArea;

    @FXML
    private Label portalLabel;

    @FXML
    private Label userInitialsLabel;

    @FXML
    private Label userNameLabel;

    @FXML
    private Label userRoleLabel;


    @FXML
    private Label navigationErrorLabel;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button booksButton;

    @FXML
    private Button membersButton;

    @FXML
    private Button loansButton;

    private String demoUsername;
    private String demoRole;
    private final AuthService authService = new AuthService();

    public void configureDemoUser(String username, String role)
            throws IOException {

        if (!"ADMIN".equals(role) && !"STUDENT".equals(role)) {
            throw new IllegalArgumentException("Unsupported demo role");
        }





        // TODO: Replace temporary demo identity with the approved
        // current-user contract after backend integration.
        demoUsername = username;
        demoRole = role;

        boolean isAdmin = "ADMIN".equals(demoRole);

        portalLabel.setText(isAdmin ? "Admin Portal" : "Student Portal");
        userNameLabel.setText(demoUsername);
        userRoleLabel.setText(isAdmin ? "Administrator" : "Student");
        userInitialsLabel.setText(initials(demoUsername));

        installAccountMenu(userNameLabel, userRoleLabel, userInitialsLabel);

        membersButton.setVisible(isAdmin);
        membersButton.setManaged(isAdmin);

        loansButton.setText(isAdmin ? "Loans" : "My Loans");

        loadPage(DASHBOARD_PAGE, dashboardButton);





    }


    private void installAccountMenu(Label... triggers) {
        MenuItem changePassword = new MenuItem("Change password");

        changePassword.setOnAction(event -> {
            User current = SessionManager.getInstance().getCurrentUser();

            if (current == null) {
                return;
            }

            boolean changed = ChangePasswordDialog.show(
                    contentArea.getScene().getWindow(),
                    contentArea.getScene().getStylesheets(),
                    authService, current, null, false);

            if (changed) {
                Alert alert = new Alert(Alert.AlertType.INFORMATION,
                        "Your password was changed.");
                alert.initOwner(contentArea.getScene().getWindow());
                alert.setHeaderText("Password updated");
                alert.getDialogPane().getStylesheets()
                        .addAll(contentArea.getScene().getStylesheets());
                alert.showAndWait();
            }
        });

        ContextMenu menu = new ContextMenu(changePassword);
        Tooltip hint = new Tooltip("Account options");

        for (Label trigger : triggers) {
            trigger.setCursor(Cursor.HAND);
            Tooltip.install(trigger, hint);
            trigger.setOnMouseClicked(event ->
                    menu.show(trigger, event.getScreenX(), event.getScreenY()));
        }
    }


    private String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1
                ? parts[1].substring(0, 1)
                : (parts[0].length() > 1 ? parts[0].substring(1, 2) : "");

        return (first + second).toUpperCase();
    }



    @FXML
    private void handleDashboard() {
        navigate(DASHBOARD_PAGE, dashboardButton);
    }

    @FXML
    private void handleBooks() {
        navigate("BookView.fxml", booksButton);
    }

    @FXML
    private void handleMembers() {
        if ("ADMIN".equals(demoRole)) {
            navigate("MemberView.fxml", membersButton);
        }
    }

    @FXML
    private void handleLoans() {
        navigate("LoanView.fxml", loansButton);
    }

    @FXML
    private void handleLogout() {
        try {
            authService.logout();

            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com/team/campuslib/view/LoginView.fxml"),
                            "LoginView.fxml not found"
                    )
            );

            Parent loginRoot = loader.load();

            contentArea.getScene().setRoot(loginRoot);

            demoUsername = null;
            demoRole = null;

        } catch (IOException | RuntimeException exception) {
            showNavigationError(exception);
        }
    }

    private void navigate(String filename, Button selectedButton) {
        try {
            loadPage(filename, selectedButton);
        } catch (IOException | RuntimeException exception) {
            showNavigationError(exception);
        }
    }

    private void loadPage(String filename, Button selectedButton)
            throws IOException {

        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        getClass().getResource(
                                "/com/team/campuslib/view/" + filename),
                        filename + " not found"
                )
        );

        Parent page = loader.load();

        if ("BookView.fxml".equals(filename)) {
            BookController bookController = loader.getController();
            bookController.configureDemoRole(demoRole);
        }




        if (DASHBOARD_PAGE.equals(filename)) {
            User currentUser = SessionManager.getInstance().getCurrentUser();
            Object controller = loader.getController();

            if (controller instanceof DashboardModernController modern) {
                modern.configureCurrentUser(currentUser, demoRole);
            } else if (controller instanceof DashboardController classic) {
                classic.configureCurrentUser(currentUser, demoRole);
            }
        }

        contentArea.getChildren().setAll(page);

        for (Button button : List.of(
                dashboardButton,
                booksButton,
                membersButton,
                loansButton)) {

            button.getStyleClass().remove("nav-button-selected");
        }

        selectedButton.getStyleClass().add("nav-button-selected");

        navigationErrorLabel.setText("");
        navigationErrorLabel.setVisible(false);
        navigationErrorLabel.setManaged(false);
    }

    private void showNavigationError(Exception exception) {
        exception.printStackTrace();

        navigationErrorLabel.setText(
                "Unable to open this page. Please try again."
        );

        navigationErrorLabel.setVisible(true);
        navigationErrorLabel.setManaged(true);
    }
}