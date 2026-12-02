package com.team.campuslib.controller;

import com.team.campuslib.dto.DashboardStats;
import com.team.campuslib.model.User;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.observer.FxDataChangeListener;
import com.team.campuslib.service.DashboardService;
import com.team.campuslib.util.SessionManager;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class DashboardController {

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
        DataChangePublisher.getInstance().subscribe(dashboardListener);
        refreshDashboard();
    }

    public void configureCurrentUser(User user) {
        if (user == null) {
            welcomeLabel.setText("Welcome back");
            return;
        }

        welcomeLabel.setText("Welcome back, " + user.getUsername() + ".");
    }

    private void refreshDashboard() {
        dashboardErrorLabel.setText("");

        try {
            DashboardStats stats = dashboardService.getStats();

            totalBooksLabel.setText(String.valueOf(stats.getTotalBooks()));
            totalMembersLabel.setText(String.valueOf(stats.getTotalMembers()));
            activeLoansLabel.setText(String.valueOf(stats.getActiveLoans()));
            overdueLoansLabel.setText(
                    String.valueOf(stats.getOverdueLoans()));
        } catch (RuntimeException exception) {
            totalBooksLabel.setText("—");
            totalMembersLabel.setText("—");
            activeLoansLabel.setText("—");
            overdueLoansLabel.setText("—");
            dashboardErrorLabel.setText(
                    "Unable to load dashboard statistics. Please try again.");
        }
    }
}