package com.team.campuslib.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import javafx.geometry.Pos;

import com.team.campuslib.dto.LoanRow;
import com.team.campuslib.model.Role;

import com.team.campuslib.model.LoanStatus;
import com.team.campuslib.model.User;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.util.SessionManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;





import com.team.campuslib.model.Book;
import com.team.campuslib.model.Member;
import com.team.campuslib.service.BookService;
import com.team.campuslib.service.MemberService;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.util.StringConverter;








public class LoanController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy");

    private final LoanService loanService = new LoanService();

    private final BookService bookService = new BookService();
    private final MemberService memberService = new MemberService();

    @FXML
    private Label pageTitle;

    @FXML
    private Label pageSubtitle;

    @FXML
    private Button borrowBookButton;

    @FXML
    private TableView<LoanRow> loansTable;

    @FXML
    private TableColumn<LoanRow, String> bookTitleColumn;

    @FXML
    private TableColumn<LoanRow, String> memberNameColumn;

    @FXML
    private TableColumn<LoanRow, String> borrowDateColumn;

    @FXML
    private TableColumn<LoanRow, String> dueDateColumn;

    @FXML
    private TableColumn<LoanRow, String> returnDateColumn;

    @FXML
    private TableColumn<LoanRow, String> statusColumn;

    @FXML
    private TableColumn<LoanRow, Void> actionsColumn;

    @FXML
    private Label emptyStateLabel;

    @FXML
    private Label infoLabel;

    @FXML
    private void initialize() {
        bookTitleColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getBookTitle()));

        memberNameColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getMemberName()));

        borrowDateColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        formatDate(cellData.getValue().getBorrowDate())));

        dueDateColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        formatDate(cellData.getValue().getDueDate())));

        returnDateColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        formatDate(cellData.getValue().getReturnDate())));

        statusColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getStatus().name()));

        statusColumn.setCellFactory(column -> new TableCell<>() {
            {
                setStyle("-fx-alignment: CENTER_LEFT;");
            }

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                Label badge = new Label(status);
                badge.getStyleClass().addAll("status-badge", statusClass(status));

                setText(null);
                setGraphic(badge);
            }
        });

        actionsColumn.setCellFactory(column -> new TableCell<>() {
            private final Button returnButton = new Button("Return");

            {
                setStyle("-fx-alignment: CENTER_LEFT;");
                returnButton.getStyleClass().addAll(
                        "primary-button", "table-action-button");
                returnButton.setOnAction(event -> {
                    LoanRow loan = getTableRow() == null
                            ? null
                            : getTableRow().getItem();

                    if (loan != null) {
                        handleReturn(loan);
                    }
                });

            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || getTableRow() == null
                        || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }

                LoanRow loan = getTableRow().getItem();

                boolean canReturn =
                        SessionManager.getInstance().getCurrentUser()
                                .getRole() == Role.ADMIN
                                && loan.getStatus() != LoanStatus.RETURNED;

                returnButton.setVisible(canReturn);
                returnButton.setManaged(canReturn);
                setGraphic(canReturn ? returnButton : null);
            }
        });
        loadLoans();
    }

    public void loadLoans() {
        User user = SessionManager.getInstance().getCurrentUser();

        if (user == null) {
            loansTable.setItems(FXCollections.observableArrayList());
            infoLabel.setText("Please log in to view loans.");
            return;
        }

        boolean isAdmin = user.getRole() == Role.ADMIN;

        pageTitle.setText(isAdmin ? "Loans" : "My Loans");

        pageSubtitle.setText(isAdmin
                ? "Review all borrowing and return activity."
                : "Review your borrowing and return activity.");

        borrowBookButton.setVisible(isAdmin);
        borrowBookButton.setManaged(isAdmin);

        try {
            List<LoanRow> loans = isAdmin
                    ? loanService.getAllLoans()
                    : loanService.getLoansByMember(user.getMemberId());

            loansTable.setItems(FXCollections.observableArrayList(loans));

            infoLabel.setText(isAdmin
                    ? "All loans in the CampusLib library."
                    : "Your loans in the CampusLib library.");

        }  catch (RuntimeException exception) {
            exception.printStackTrace();

            loansTable.setItems(FXCollections.observableArrayList());

            infoLabel.setText(
                    "Unable to load loans. Please try again.");
        }
    }

    @FXML
    private void handleBorrowBook() {
        List<Book> books;
        List<Member> members;

        try {
            books = bookService.getAllBooks();
            members = memberService.getAllMembers();
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            infoLabel.setText("Unable to load books and members.");
            return;
        }

        ComboBox<Book> bookBox =
                new ComboBox<>(FXCollections.observableArrayList(books));
        bookBox.setPromptText("Select a book");
        bookBox.setMaxWidth(Double.MAX_VALUE);
        bookBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Book book) {
                return book == null ? "" : book.getTitle();
            }

            @Override
            public Book fromString(String text) {
                return null;
            }
        });

        ComboBox<Member> memberBox =
                new ComboBox<>(FXCollections.observableArrayList(members));
        memberBox.setPromptText("Select a member");
        memberBox.setMaxWidth(Double.MAX_VALUE);
        memberBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Member member) {
                return member == null ? "" : member.getFullName();
            }

            @Override
            public Member fromString(String text) {
                return null;
            }
        });

        Label dialogError = new Label();
        dialogError.setStyle("-fx-text-fill: #dc2626;");
        dialogError.setWrapText(true);

        VBox content = new VBox(10,
                new Label("Book"), bookBox,
                new Label("Member"), memberBox,
                dialogError);
        content.setPadding(new Insets(10));

        ButtonType borrowType =
                new ButtonType("Borrow", ButtonBar.ButtonData.OK_DONE);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(loansTable.getScene().getWindow());
        dialog.setTitle("Borrow Book");
        dialog.setHeaderText("Create a new loan.");
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes()
                .addAll(borrowType, ButtonType.CANCEL);

        Button borrowButton = (Button) dialog.getDialogPane()
                .lookupButton(borrowType);

        borrowButton.addEventFilter(ActionEvent.ACTION, event -> {
            Book book = bookBox.getValue();
            Member member = memberBox.getValue();

            if (book == null || member == null) {
                dialogError.setText("Select a book and a member.");
                event.consume();
                return;
            }

            try {
                loanService.borrowBook(book.getId(), member.getId());
            } catch (IllegalArgumentException | IllegalStateException exception) {
                dialogError.setText(exception.getMessage());
                event.consume();
            } catch (RuntimeException exception) {
                exception.printStackTrace();
                dialogError.setText(
                        "Unable to borrow this book. Please try again.");
                event.consume();
            }
        });

        dialog.showAndWait();
        loadLoans();
    }

    private void handleReturn(LoanRow loan) {
        try {
            loanService.returnBook(loan.getId());
            loadLoans();

        }  catch (RuntimeException exception)  {
            exception.printStackTrace();

            infoLabel.setText(
                    "Unable to return this book. Please try again.");
        }
    }

    private String formatDate(LocalDate date) {
        return date == null ? "" : date.format(DATE_FORMAT);
    }

    private String statusClass(String status) {
        return switch (status) {
            case "ACTIVE" -> "status-badge-active";
            case "OVERDUE" -> "status-badge-overdue";
            default -> "status-badge-returned";
        };
    }



}