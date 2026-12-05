package com.team.campuslib.controller;

import com.team.campuslib.model.Member;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class MemberController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private ComboBox<Member> memberComboBox;

    @FXML
    private Label registrationErrorLabel;

    @FXML
    private Label registrationSuccessLabel;

    @FXML
    private ListView<Member> memberList;

    private final MemberService memberService = new MemberService();
    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        memberComboBox.setCellFactory(this::createMemberCell);
        memberComboBox.setButtonCell(createMemberCell(null));
        memberComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        registrationErrorLabel.setText(""));

        refreshMembers();
    }

    @FXML
    private void handleRegisterStudent() {
        registrationErrorLabel.setText("");
        registrationSuccessLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();
        Member member = memberComboBox.getValue();

        if (username == null || username.isBlank()) {
            registrationErrorLabel.setText("Username is required.");
            return;
        }

        if (password == null || password.isBlank()) {
            registrationErrorLabel.setText("Password is required.");
            return;
        }

        if (member == null) {
            registrationErrorLabel.setText(
                    "A student account must be linked to a member.");
            return;
        }

        try {
            authService.registerStudent(
                    username.trim(), password, member.getId());

            registrationSuccessLabel.setText(
                    "Student account created for "
                            + member.getFullName() + ".");

            usernameField.clear();
            passwordField.clear();
            memberComboBox.setValue(null);
            refreshMembers();

        } catch (RuntimeException exception) {
            registrationErrorLabel.setText(exception.getMessage());
        }
    }

    @FXML
    private TextField newNameField;

    @FXML
    private TextField newEmailField;

    @FXML
    private TextField newPhoneField;

    @FXML
    private Label addMemberErrorLabel;

    @FXML
    private Label addMemberSuccessLabel;

    @FXML
    private void handleAddMember() {
        addMemberErrorLabel.setText("");
        addMemberSuccessLabel.setText("");

        Member member = new Member(
                newNameField.getText(),
                newEmailField.getText(),
                newPhoneField.getText());

        try {
            memberService.addMember(member);

            addMemberSuccessLabel.setText(
                    "Member added: " + member.getFullName() + ".");

            newNameField.clear();
            newEmailField.clear();
            newPhoneField.clear();
            refreshMembers();

        } catch (RuntimeException exception) {
            addMemberErrorLabel.setText(exception.getMessage());
        }
    }

    private void refreshMembers() {
        try {
            memberComboBox.setItems(FXCollections
                    .observableArrayList(memberService.getAllMembers()));
            memberList.setItems(memberComboBox.getItems());
        } catch (RuntimeException exception) {
            registrationErrorLabel.setText(
                    "Unable to load members. Please try again.");
        }
    }

    private ListCell<Member> createMemberCell(ListView<Member> listView) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Member member, boolean empty) {
                super.updateItem(member, empty);
                setText(empty || member == null
                        ? null
                        : member.getFullName() + " — " + member.getEmail());
            }
        };
    }
}
