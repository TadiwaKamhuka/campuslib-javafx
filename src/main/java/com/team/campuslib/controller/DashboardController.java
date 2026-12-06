package com.team.campuslib.controller;

import com.team.campuslib.dto.DashboardStats;
import com.team.campuslib.model.User;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.FxDataChangeListener;
import com.team.campuslib.service.DashboardService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DashboardController {

    @FXML
    private VBox dashboardRoot;

    @FXML
    private Label dateLabel;

    @FXML
    private Label greetingLabel;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label totalBooksLabel;

    @FXML
    private Label totalMembersLabel;

    @FXML
    private Label activeLoansLabel;

    @FXML
    private Label overdueLoansLabel;

    @FXML
    private Label dashboardErrorLabel;

    private final DashboardService dashboardService = new DashboardService();

    private final FxDataChangeListener dashboardListener =
            new FxDataChangeListener(null, this::refreshDashboard);

    @FXML
    private void initialize() {
        dateLabel.setText(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy",
                        Locale.ENGLISH)));

        DataChangePublisher.getInstance().subscribe(dashboardListener);

        dashboardRoot.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                DataChangePublisher.getInstance()
                        .unsubscribe(dashboardListener);
            }
        });

        refreshDashboard();
    }

    public void configureCurrentUser(User user, String role) {
        String name = user == null ? "" : user.getUsername();

        greetingLabel.setText(buildGreeting() + (name.isBlank() ? "" : ", " + name));

        welcomeLabel.setText("ADMIN".equals(role)
                ? "Here is a snapshot of your library today."
                : "Here is a snapshot of the library. Happy reading!");
    }

    private String buildGreeting() {
        int hour = LocalTime.now().getHour();

        if (hour < 12) {
            return "Good morning";
        }
        if (hour < 18) {
            return "Good afternoon";
        }
        return "Good evening";
    }

    private void refreshDashboard() {
        dashboardErrorLabel.setText("");
        dashboardErrorLabel.setVisible(false);
        dashboardErrorLabel.setManaged(false);

        try {
            DashboardStats stats = dashboardService.getStats();

            totalBooksLabel.setText(String.valueOf(stats.getTotalBooks()));
            totalMembersLabel.setText(String.valueOf(stats.getTotalMembers()));
            activeLoansLabel.setText(String.valueOf(stats.getActiveLoans()));
            overdueLoansLabel.setText(String.valueOf(stats.getOverdueLoans()));

            overdueLoansLabel.getStyleClass().remove("stat-value-danger");
            if (stats.getOverdueLoans() > 0) {
                overdueLoansLabel.getStyleClass().add("stat-value-danger");
            }
        } catch (RuntimeException exception) {
            exception.printStackTrace();

            totalBooksLabel.setText("—");
            totalMembersLabel.setText("—");
            activeLoansLabel.setText("—");
            overdueLoansLabel.setText("—");

            dashboardErrorLabel.setText(
                    "Unable to load dashboard statistics. Please try again.");
            dashboardErrorLabel.setVisible(true);
            dashboardErrorLabel.setManaged(true);
        }
    }
}