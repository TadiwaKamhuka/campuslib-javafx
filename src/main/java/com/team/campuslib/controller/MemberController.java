package com.team.campuslib.controller;

import com.team.campuslib.dto.MemberRow;
import com.team.campuslib.dto.NewMemberRequest;
import com.team.campuslib.dto.RegisteredMember;
import com.team.campuslib.model.Member;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.observer.FxDataChangeListener;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberRegistrationService;
import com.team.campuslib.service.MemberService;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class MemberController {

    private static final int PAGE_SIZE = 7;
    private static final int PAGE_WINDOW = 5;

    private static final String PENDING = "Pending approval";
    private static final String ACTIVE = "Active";
    private static final String INACTIVE = "Inactive";

    private static final String PASSWORD_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.ENGLISH);

    private record Row(MemberRow data, boolean pending) {
        Long id() {
            return data.memberId();
        }

        String status() {
            if (pending) {
                return PENDING;
            }
            return data.memberActive() ? ACTIVE : INACTIVE;
        }
    }

    @FXML
    private VBox membersRoot;

    @FXML
    private Label dateLabel;

    @FXML
    private TextField memberSearchField;

    @FXML
    private TableView<Row> membersTable;

    @FXML
    private TableColumn<Row, String> memberNameColumn;

    @FXML
    private TableColumn<Row, String> memberEmailColumn;

    @FXML
    private TableColumn<Row, String> memberUsernameColumn;

    @FXML
    private TableColumn<Row, String> memberStatusColumn;

    @FXML
    private TableColumn<Row, Row> memberActionsColumn;

    @FXML
    private Label actionMessageLabel;

    @FXML
    private HBox pagerBox;

    @FXML
    private Label resultCountLabel;

    private final MemberService memberService = new MemberService();
    private final MemberRegistrationService registrationService =
            new MemberRegistrationService();
    private final AuthService authService = new AuthService();

    private final FxDataChangeListener membersListener =
            new FxDataChangeListener(
                    DataChangeType.MEMBERS, this::refreshMembers);

    private List<Row> allRows = List.of();
    private List<Row> filteredRows = List.of();
    private int currentPage;

    @FXML
    private void initialize() {
        dateLabel.setText(LocalDate.now().format(DATE_FORMAT));

        hideWhenEmpty(actionMessageLabel);
        configureTable();

        memberSearchField.textProperty().addListener(
                (observable, oldValue, newValue) -> filterMembers(true));

        DataChangePublisher.getInstance().subscribe(membersListener);

        membersRoot.sceneProperty().addListener(
                (observable, oldScene, newScene) -> {
                    if (newScene == null) {
                        DataChangePublisher.getInstance()
                                .unsubscribe(membersListener);
                    }
                });

        refreshMembers();
    }

    private void hideWhenEmpty(Label label) {
        label.managedProperty().bind(label.textProperty().isNotEmpty());
        label.visibleProperty().bind(label.textProperty().isNotEmpty());
    }

    @FXML
    private void handleAddMember() {
        showMemberForm(null);
    }

    private void handleEditMember(Row row) {
        try {
            Member member = memberService.getMemberById(row.id())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Member not found."));
            showMemberForm(member);
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
    }

    private void handleToggleActive(Row row) {
        MemberRow member = row.data();

        try {
            if (row.pending()) {
                memberService.activateMember(row.id());
                refreshMembers();
                showActionMessage(member.fullName()
                        + " was approved and can now sign in.", false);

            } else if (member.memberActive()) {
                if (member.activeLoanCount() > 0) {
                    showActionMessage(member.fullName() + " still has "
                            + member.activeLoanCount()
                            + " book(s) on loan, so they can't be deactivated "
                            + "yet. Once every book is returned, you can "
                            + "deactivate them.", true);
                    return;
                }

                boolean confirmed = confirm(
                        "Deactivate member",
                        "Deactivate " + member.fullName() + "?",
                        "Their login will be blocked and they cannot borrow "
                                + "books until you activate them again.",
                        "Deactivate");

                if (!confirmed) {
                    return;
                }

                memberService.deactivateMember(row.id());


                refreshMembers();
                showActionMessage(
                        member.fullName() + " was deactivated.", false);
            } else {
                memberService.activateMember(row.id());
                refreshMembers();
                showActionMessage(
                        member.fullName() + " was activated.", false);
            }
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
    }

    private void handleResetPassword(Row row) {
        MemberRow member = row.data();

        boolean confirmed = confirm(
                "Reset password",
                "Reset the password for " + member.fullName() + "?",
                "A new temporary password is generated. Their current "
                        + "password stops working immediately.",
                "Reset password");

        if (!confirmed) {
            return;
        }

        try {
            String temporary = authService.resetPassword(row.id());
            showTemporaryPassword(member, temporary);
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
    }

    private void handleDeleteMember(Row row) {
        MemberRow member = row.data();

        boolean confirmed = confirm(
                "Delete member",
                "Delete " + member.fullName() + "?",
                "Their student login is removed too. Members with active "
                        + "loans cannot be deleted. If the member has loan "
                        + "history, the record is kept anonymised so past "
                        + "loans stay accurate. This cannot be undone.",
                "Delete");

        if (!confirmed) {
            return;
        }

        try {
            memberService.deleteMember(row.id());
            refreshMembers();
            showActionMessage(member.fullName() + " was deleted.", false);
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
    }

    private void showTemporaryPassword(MemberRow member, String temporary) {
        TextField field = new TextField(temporary);
        field.setEditable(false);
        field.getStyleClass().add("input-field");

        Button copy = new Button("Copy");
        copy.getStyleClass().add("primary-button");
        copy.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(temporary);
            Clipboard.getSystemClipboard().setContent(content);
            copy.setText("Copied");
        });

        HBox line = new HBox(8, field, copy);
        line.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(field, Priority.ALWAYS);

        Label note = new Label("Share this password with the member "
                + "securely. It cannot be shown again.");
        note.setWrapText(true);

        VBox content = new VBox(10, note, line);
        content.setPadding(new Insets(10));
        content.setPrefWidth(400);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(membersTable.getScene().getWindow());
        dialog.setTitle("Temporary password");
        dialog.setHeaderText("New password for "
                + member.fullName() + " (" + member.username() + ")");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets()
                .addAll(membersTable.getScene().getStylesheets());
        dialog.showAndWait();
    }

    private void showMemberForm(Member existing) {
        boolean editing = existing != null;

        TextField nameField = new TextField(
                editing ? existing.getFullName() : "");
        nameField.setPromptText("Enter full name");
        nameField.getStyleClass().add("input-field");

        TextField emailInput = new TextField(
                editing && existing.getEmail() != null
                        ? existing.getEmail() : "");
        emailInput.setPromptText("Enter email");
        emailInput.getStyleClass().add("input-field");

        TextField phoneInput = new TextField(
                editing && existing.getPhone() != null
                        ? existing.getPhone() : "");
        phoneInput.setPromptText("Enter phone number");
        phoneInput.getStyleClass().add("input-field");

        TextField usernameInput = null;
        TextField passwordInput = null;

        Label dialogError = new Label();
        dialogError.getStyleClass().add("error-label");
        dialogError.setWrapText(true);
        hideWhenEmpty(dialogError);

        VBox content = new VBox(10,
                formLabel("Full name"), nameField,
                formLabel("Email"), emailInput,
                formLabel("Phone (optional)"), phoneInput);

        if (!editing) {
            usernameInput = new TextField();
            usernameInput.setPromptText("Enter username");
            usernameInput.getStyleClass().add("input-field");

            passwordInput = new TextField();
            passwordInput.setPromptText("At least 8 characters");
            passwordInput.getStyleClass().add("input-field");

            final TextField passwordTarget = passwordInput;
            Button generate = new Button("Generate");
            generate.getStyleClass().add("primary-button");
            generate.setOnAction(event ->
                    passwordTarget.setText(generatePassword()));

            HBox passwordLine = new HBox(8, passwordInput, generate);
            passwordLine.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(passwordInput, Priority.ALWAYS);

            content.getChildren().addAll(
                    formLabel("Username"), usernameInput,
                    formLabel("Initial password"), passwordLine);
        }

        content.getChildren().add(dialogError);
        content.setPadding(new Insets(10));
        content.setPrefWidth(420);

        final TextField usernameField = usernameInput;
        final TextField passwordField = passwordInput;

        ButtonType saveType = new ButtonType(
                editing ? "Save changes" : "Register member",
                ButtonBar.ButtonData.OK_DONE);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(membersTable.getScene().getWindow());
        dialog.setTitle(editing ? "Edit Member" : "Register Member");
        dialog.setHeaderText(editing
                ? "Update this member's details."
                : "Create a member together with their student login.");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets()
                .addAll(membersTable.getScene().getStylesheets());

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveType);
        saveButton.getStyleClass().add("primary-button");

        String[] resultMessage = {null};

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String fullName = nameField.getText().trim();
            String email = emailInput.getText().trim();
            String phone = phoneInput.getText().trim();

            try {
                if (editing) {
                    existing.setFullName(fullName);
                    existing.setEmail(email);
                    existing.setPhone(phone);
                    memberService.updateMember(existing);
                    resultMessage[0] = "Member updated.";
                } else {
                    RegisteredMember created =
                            registrationService.registerMember(
                                    new NewMemberRequest(
                                            fullName, email, phone,
                                            usernameField.getText(),
                                            passwordField.getText()));

                    resultMessage[0] = "Member registered: "
                            + created.member().getFullName()
                            + " (username: "
                            + created.user().getUsername() + ").";
                }

            } catch (IllegalArgumentException | IllegalStateException exception) {
                dialogError.setText(exception.getMessage());
                event.consume();
            } catch (RuntimeException exception) {
                exception.printStackTrace();
                dialogError.setText(
                        "Unable to save the member. Please try again.");
                event.consume();
            }
        });

        dialog.showAndWait();

        if (resultMessage[0] != null) {
            refreshMembers();
            showActionMessage(resultMessage[0], false);
        }
    }

    private static String generatePassword() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            builder.append(PASSWORD_ALPHABET.charAt(
                    RANDOM.nextInt(PASSWORD_ALPHABET.length())));
        }
        return builder.toString();
    }

    private Label formLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("form-label");
        return label;
    }

    private boolean confirm(String title, String header,
                            String content, String confirmText) {
        ButtonType confirmType = new ButtonType(
                confirmText, ButtonBar.ButtonData.OK_DONE);

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                content,
                confirmType,
                ButtonType.CANCEL);
        alert.initOwner(membersTable.getScene().getWindow());
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.getDialogPane().getStylesheets()
                .addAll(membersTable.getScene().getStylesheets());

        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == confirmType;
    }

    private void showActionMessage(String message, boolean error) {
        actionMessageLabel.getStyleClass()
                .removeAll("error-label", "success-label");
        actionMessageLabel.getStyleClass()
                .add(error ? "error-label" : "success-label");
        actionMessageLabel.setText(message);
    }

    private String messageOf(RuntimeException exception) {
        if (exception instanceof IllegalArgumentException
                || exception instanceof IllegalStateException) {
            String message = exception.getMessage();

            if (message != null && !message.isBlank()) {
                return message;
            }
        }

        exception.printStackTrace();
        return "Something went wrong. Please try again.";
    }

    private void configureTable() {
        memberNameColumn.setSortable(false);
        memberEmailColumn.setSortable(false);
        memberUsernameColumn.setSortable(false);
        memberStatusColumn.setSortable(false);
        memberActionsColumn.setSortable(false);

        memberNameColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().data().fullName()));

        memberNameColumn.setCellFactory(
                column -> new TableCell<Row, String>() {
                    @Override
                    protected void updateItem(String name, boolean empty) {
                        super.updateItem(name, empty);

                        if (empty || name == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        Label initialsLabel = new Label(initials(name));
                        initialsLabel.getStyleClass().add("member-avatar-text");

                        StackPane avatar = new StackPane(initialsLabel);
                        avatar.getStyleClass().addAll(
                                "member-avatar",
                                "member-avatar-"
                                        + Math.floorMod(name.hashCode(), 6));

                        Label nameLabel = new Label(name);
                        nameLabel.getStyleClass().add("member-name-text");

                        HBox box = new HBox(12, avatar, nameLabel);
                        box.setAlignment(Pos.CENTER_LEFT);

                        setText(null);
                        setGraphic(box);
                    }
                });

        memberEmailColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().data().email()));

        memberUsernameColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().data().username() == null
                                ? "\u2014"
                                : cellData.getValue().data().username()));

        memberStatusColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().status()));

        memberStatusColumn.setCellFactory(
                column -> new TableCell<Row, String>() {
                    @Override
                    protected void updateItem(String status, boolean empty) {
                        super.updateItem(status, empty);

                        if (empty || status == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        String variant = PENDING.equals(status)
                                ? "member-status-pending"
                                : ACTIVE.equals(status)
                                ? "member-status-active"
                                : "member-status-inactive";

                        Label pill = new Label("\u25CF  " + status);
                        pill.getStyleClass().addAll("member-status", variant);

                        setText(null);
                        setGraphic(pill);
                    }
                });

        memberActionsColumn.setCellValueFactory(
                cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue()));

        memberActionsColumn.setCellFactory(
                column -> new TableCell<Row, Row>() {
                    private final MenuButton menu =
                            new MenuButton("\u2022\u2022\u2022");
                    private final MenuItem editItem = new MenuItem("Edit");
                    private final MenuItem toggleItem = new MenuItem();
                    private final MenuItem resetItem =
                            new MenuItem("Reset password");
                    private final MenuItem deleteItem = new MenuItem("Delete");

                    {
                        menu.getStyleClass().add("row-menu-button");
                        deleteItem.getStyleClass().add("danger-item");
                        menu.getItems().addAll(
                                editItem,
                                toggleItem,
                                resetItem,
                                new SeparatorMenuItem(),
                                deleteItem);

                        editItem.setOnAction(event -> {
                            if (getItem() != null) {
                                handleEditMember(getItem());
                            }
                        });

                        toggleItem.setOnAction(event -> {
                            if (getItem() != null) {
                                handleToggleActive(getItem());
                            }
                        });

                        resetItem.setOnAction(event -> {
                            if (getItem() != null) {
                                handleResetPassword(getItem());
                            }
                        });

                        deleteItem.setOnAction(event -> {
                            if (getItem() != null) {
                                handleDeleteMember(getItem());
                            }
                        });

                        setAlignment(Pos.CENTER_LEFT);
                    }

                    @Override
                    protected void updateItem(Row row, boolean empty) {
                        super.updateItem(row, empty);

                        if (empty || row == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        toggleItem.setText(row.pending()
                                ? "Approve"
                                : row.data().memberActive()
                                ? "Deactivate"
                                : "Activate");
                        resetItem.setDisable(row.data().username() == null);

                        setText(null);
                        setGraphic(menu);
                    }
                });
    }

    private void refreshMembers() {
        try {
            List<MemberRow> rows = registrationService.listMembers();

            // Pending status comes from the entity until MemberRow carries it.
            Set<Long> pendingIds = memberService.getAllMembers().stream()
                    .filter(Member::isPending)
                    .map(Member::getId)
                    .collect(Collectors.toSet());

            allRows = rows.stream()
                    .map(row -> new Row(row, pendingIds.contains(row.memberId())))
                    .collect(Collectors.toList());

            filterMembers(false);
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showActionMessage("Unable to load members. Please try again.", true);
        }
    }

    private void filterMembers(boolean resetPage) {
        String query = memberSearchField.getText() == null
                ? ""
                : memberSearchField.getText().trim()
                .toLowerCase(Locale.ROOT);

        filteredRows = allRows.stream()
                .filter(row -> query.isEmpty()
                        || contains(row.data().fullName(), query)
                        || contains(row.data().email(), query)
                        || contains(row.data().username(), query))
                .collect(Collectors.toList());

        if (resetPage) {
            currentPage = 0;
        }

        showPage();
    }

    private boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void showPage() {
        int total = filteredRows.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));

        if (currentPage >= pages) {
            currentPage = pages - 1;
        }

        int from = currentPage * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);

        membersTable.setItems(FXCollections.observableArrayList(
                filteredRows.subList(from, to)));

        resultCountLabel.setText(total == 0
                ? "No members to show"
                : "Showing " + (from + 1) + " to " + to
                + " of " + total + " members");

        buildPager(pages);
    }

    private void buildPager(int pages) {
        pagerBox.getChildren().clear();

        Button previous = createPagerButton("\u2039");
        previous.setDisable(currentPage == 0);
        previous.setOnAction(event -> goToPage(currentPage - 1));
        pagerBox.getChildren().add(previous);

        int end = Math.min(pages - 1, Math.max(0, currentPage - 2)
                + PAGE_WINDOW - 1);
        int start = Math.max(0, end - PAGE_WINDOW + 1);

        for (int page = start; page <= end; page++) {
            final int target = page;

            Button button = createPagerButton(String.valueOf(page + 1));

            if (page == currentPage) {
                button.getStyleClass().add("pager-button-selected");
            }

            button.setOnAction(event -> goToPage(target));
            pagerBox.getChildren().add(button);
        }

        Button next = createPagerButton("\u203A");
        next.setDisable(currentPage >= pages - 1);
        next.setOnAction(event -> goToPage(currentPage + 1));
        pagerBox.getChildren().add(next);
    }

    private Button createPagerButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("pager-button");
        return button;
    }

    private void goToPage(int page) {
        currentPage = page;
        showPage();
    }

    private String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1
                ? parts[parts.length - 1].substring(0, 1)
                : "";

        return (first + last).toUpperCase(Locale.ENGLISH);
    }
}