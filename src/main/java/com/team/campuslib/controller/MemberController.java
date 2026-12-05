package com.team.campuslib.controller;

import com.team.campuslib.model.Member;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.observer.FxDataChangeListener;
import com.team.campuslib.repository.RepositoryFactory;
import com.team.campuslib.repository.UserRepository;
import com.team.campuslib.service.AuthService;
import com.team.campuslib.service.MemberService;
import com.team.campuslib.util.Transactions;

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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class MemberController {

    private static final int PAGE_SIZE = 7;
    private static final int PAGE_WINDOW = 5;

    private static final String HAS_ACCOUNT = "Has account";
    private static final String NO_ACCOUNT = "No account";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.ENGLISH);

    @FXML
    private VBox membersRoot;

    @FXML
    private Label dateLabel;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordTextField;

    @FXML
    private ComboBox<Member> memberComboBox;

    @FXML
    private Label registrationErrorLabel;

    @FXML
    private Label registrationSuccessLabel;

    @FXML
    private TextField memberSearchField;

    @FXML
    private TableView<Member> membersTable;

    @FXML
    private TableColumn<Member, String> memberNameColumn;

    @FXML
    private TableColumn<Member, String> memberEmailColumn;

    @FXML
    private TableColumn<Member, String> memberAccountColumn;

    @FXML
    private TableColumn<Member, String> memberStatusColumn;

    @FXML
    private TableColumn<Member, Member> memberActionsColumn;

    @FXML
    private Label actionMessageLabel;

    @FXML
    private HBox pagerBox;

    @FXML
    private Label resultCountLabel;

    private final MemberService memberService = new MemberService();
    private final AuthService authService = new AuthService();

    private final FxDataChangeListener membersListener =
            new FxDataChangeListener(
                    DataChangeType.MEMBERS, this::refreshMembers);

    private List<Member> allMembers = List.of();
    private List<Member> filteredMembers = List.of();
    private Set<Long> linkedMemberIds = Set.of();
    private int currentPage;

    @FXML
    private void initialize() {
        dateLabel.setText(LocalDate.now().format(DATE_FORMAT));

        hideWhenEmpty(registrationErrorLabel);
        hideWhenEmpty(registrationSuccessLabel);
        hideWhenEmpty(actionMessageLabel);

        passwordTextField.textProperty()
                .bindBidirectional(passwordField.textProperty());

        memberComboBox.setCellFactory(listView -> createMemberCell(false));
        memberComboBox.setButtonCell(createMemberCell(true));
        memberComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        registrationErrorLabel.setText(""));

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
    private void handleTogglePassword() {
        boolean show = !passwordTextField.isVisible();

        passwordTextField.setVisible(show);
        passwordTextField.setManaged(show);
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);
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
            registrationErrorLabel.setText(messageOf(exception));
        }
    }

    @FXML
<<<<<<< HEAD
    private void handleAddMember() {
        showMemberForm(null);
    }

    private void handleEditMember(Member member) {
        showMemberForm(member);
    }

    private void handleToggleActive(Member member) {
        try {
            if (member.isActive()) {
                boolean confirmed = confirm(
                        "Deactivate member",
                        "Deactivate " + member.getFullName() + "?",
                        "Inactive members cannot be selected when "
                                + "registering student accounts. "
                                + "You can activate them again later.",
                        "Deactivate");

                if (!confirmed) {
                    return;
                }

                memberService.deactivateMember(member.getId());
                refreshMembers();
                showActionMessage(
                        member.getFullName() + " was deactivated.", false);
            } else {
                memberService.activateMember(member.getId());
                refreshMembers();
                showActionMessage(
                        member.getFullName() + " was activated.", false);
            }
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
    }

    private void handleDeleteMember(Member member) {
        boolean confirmed = confirm(
                "Delete member",
                "Delete " + member.getFullName() + "?",
                "This cannot be undone. Members with loans or a linked "
                        + "account cannot be deleted; deactivate them instead.",
                "Delete");

        if (!confirmed) {
            return;
        }

        try {
            memberService.deleteMember(member.getId());
            refreshMembers();
            showActionMessage(member.getFullName() + " was deleted.", false);
        } catch (RuntimeException exception) {
            showActionMessage(messageOf(exception), true);
        }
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

        Label dialogError = new Label();
        dialogError.getStyleClass().add("error-label");
        dialogError.setWrapText(true);
        hideWhenEmpty(dialogError);

        VBox content = new VBox(10,
                formLabel("Full name"), nameField,
                formLabel("Email"), emailInput,
                formLabel("Phone (optional)"), phoneInput,
                dialogError);
        content.setPadding(new Insets(10));
        content.setPrefWidth(380);

        ButtonType saveType = new ButtonType(
                editing ? "Save changes" : "Add member",
                ButtonBar.ButtonData.OK_DONE);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(membersTable.getScene().getWindow());
        dialog.setTitle(editing ? "Edit Member" : "Add Member");
        dialog.setHeaderText(editing
                ? "Update this member's details."
                : "Create a new library member.");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveType, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets()
                .addAll(membersTable.getScene().getStylesheets());

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveType);
        saveButton.getStyleClass().add("primary-button");

        boolean[] saved = {false};

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String fullName = nameField.getText().trim();
            String email = emailInput.getText().trim();
            String phone = phoneInput.getText().trim();

            try {
                if (editing) {
                    String oldName = existing.getFullName();
                    String oldEmail = existing.getEmail();
                    String oldPhone = existing.getPhone();

                    existing.setFullName(fullName);
                    existing.setEmail(email);
                    existing.setPhone(phone);

                    try {
                        memberService.updateMember(existing);
                    } catch (RuntimeException exception) {
                        existing.setFullName(oldName);
                        existing.setEmail(oldEmail);
                        existing.setPhone(oldPhone);
                        throw exception;
                    }
                } else {
                    memberService.addMember(
                            new Member(fullName, email, phone));
                }

                saved[0] = true;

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

        if (saved[0]) {
            refreshMembers();
            showActionMessage(
                    editing ? "Member updated." : "Member added.", false);
        }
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
        memberAccountColumn.setSortable(false);
        memberStatusColumn.setSortable(false);
        memberActionsColumn.setSortable(false);

        memberNameColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getFullName()));

        memberNameColumn.setCellFactory(
                column -> new TableCell<Member, String>() {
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
                        cellData.getValue().getEmail()));

        memberAccountColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        linkedMemberIds.contains(cellData.getValue().getId())
                                ? HAS_ACCOUNT
                                : NO_ACCOUNT));

        memberAccountColumn.setCellFactory(
                column -> new TableCell<Member, String>() {
                    @Override
                    protected void updateItem(String status, boolean empty) {
                        super.updateItem(status, empty);

                        if (empty || status == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        Label pill = new Label(status);
                        pill.getStyleClass().addAll(
                                "member-account",
                                HAS_ACCOUNT.equals(status)
                                        ? "member-account-linked"
                                        : "member-account-none");

                        setText(null);
                        setGraphic(pill);
                    }
                });

        memberStatusColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().isActive()
                                ? "Active"
                                : "Inactive"));

        memberStatusColumn.setCellFactory(
                column -> new TableCell<Member, String>() {
                    @Override
                    protected void updateItem(String status, boolean empty) {
                        super.updateItem(status, empty);

                        if (empty || status == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        boolean active = "Active".equals(status);

                        Label pill = new Label("\u25CF  " + status);
                        pill.getStyleClass().addAll(
                                "member-status",
                                active
                                        ? "member-status-active"
                                        : "member-status-inactive");

                        setText(null);
                        setGraphic(pill);
                    }
                });

        memberActionsColumn.setCellValueFactory(
                cellData -> new ReadOnlyObjectWrapper<>(cellData.getValue()));

        memberActionsColumn.setCellFactory(
                column -> new TableCell<Member, Member>() {
                    private final MenuButton menu =
                            new MenuButton("\u2022\u2022\u2022");
                    private final MenuItem editItem = new MenuItem("Edit");
                    private final MenuItem toggleItem = new MenuItem();
                    private final MenuItem deleteItem = new MenuItem("Delete");

                    {
                        menu.getStyleClass().add("row-menu-button");
                        deleteItem.getStyleClass().add("danger-item");
                        menu.getItems().addAll(
                                editItem,
                                toggleItem,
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

                        deleteItem.setOnAction(event -> {
                            if (getItem() != null) {
                                handleDeleteMember(getItem());
                            }
                        });

                        setAlignment(Pos.CENTER_LEFT);
                    }

                    @Override
                    protected void updateItem(Member member, boolean empty) {
                        super.updateItem(member, empty);

                        if (empty || member == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        toggleItem.setText(
                                member.isActive() ? "Deactivate" : "Activate");

                        setText(null);
                        setGraphic(menu);
                    }
                });
    }

=======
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

>>>>>>> origin/develop
    private void refreshMembers() {
        try {
            List<Member> members = memberService.getAllMembers();

            // TODO: replace with a service method (e.g. AuthService
            // .getMemberIdsWithAccounts()) once the backend provides one.
            Set<Long> linked = loadLinkedMemberIds(members);

            List<Member> eligibleMembers = members.stream()
                    .filter(Member::isActive)
                    .filter(member -> !linked.contains(member.getId()))
                    .collect(Collectors.toList());

            Member selected = memberComboBox.getValue();

            memberComboBox.setItems(
                    FXCollections.observableArrayList(eligibleMembers));

            if (selected != null && eligibleMembers.stream().noneMatch(
                    member -> Objects.equals(
                            member.getId(), selected.getId()))) {
                memberComboBox.setValue(null);
            }

            linkedMemberIds = linked;
            allMembers = members;
            filterMembers(false);
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            registrationErrorLabel.setText(
                    "Unable to load members. Please try again.");
        }
    }

    private Set<Long> loadLinkedMemberIds(List<Member> members) {
        return Transactions.read(em -> {
            UserRepository users = RepositoryFactory.createUserRepository(em);
            Set<Long> ids = new HashSet<>();

            for (Member member : members) {
                if (users.existsByMemberId(member.getId())) {
                    ids.add(member.getId());
                }
            }

            return ids;
        });
    }

    private void filterMembers(boolean resetPage) {
        String query = memberSearchField.getText() == null
                ? ""
                : memberSearchField.getText().trim()
                .toLowerCase(Locale.ROOT);

        filteredMembers = allMembers.stream()
                .filter(member -> query.isEmpty()
                        || contains(member.getFullName(), query)
                        || contains(member.getEmail(), query))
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
        int total = filteredMembers.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));

        if (currentPage >= pages) {
            currentPage = pages - 1;
        }

        int from = currentPage * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);

        membersTable.setItems(FXCollections.observableArrayList(
                filteredMembers.subList(from, to)));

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

    private ListCell<Member> createMemberCell(boolean buttonCell) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Member member, boolean empty) {
                super.updateItem(member, empty);

                getStyleClass().remove("member-prompt");

                if (empty || member == null) {
                    if (buttonCell) {
                        setText("Select a member");
                        getStyleClass().add("member-prompt");
                    } else {
                        setText(null);
                    }
                    return;
                }

                setText(member.getFullName() + " \u2014 " + member.getEmail());
            }
        };
    }
}
