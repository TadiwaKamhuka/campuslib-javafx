package com.team.campuslib.controller;

import com.team.campuslib.dto.DashboardStats;
import com.team.campuslib.dto.LoanRow;
import com.team.campuslib.model.Book;
import com.team.campuslib.model.User;
import com.team.campuslib.service.BookService;
import com.team.campuslib.service.DashboardService;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.util.SessionManager;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.FxDataChangeListener;



public class DashboardModernController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DUE_FORMAT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final int DUE_SOON_DAYS = 7;
    private static final int LIST_LIMIT = 5;

    private final DashboardService dashboardService = new DashboardService();
    private final LoanService loanService = new LoanService();
    private final BookService bookService = new BookService();

    private final FxDataChangeListener dashboardListener =
            new FxDataChangeListener(null, this::refresh);

    @FXML private VBox dashboardRoot;
    @FXML private Label greetingLabel;
    @FXML private Label welcomeLabel;
    @FXML private Label dateLabel;
    @FXML private Label dashboardErrorLabel;

    @FXML private Label totalBooksLabel;
    @FXML private Label totalMembersLabel;
    @FXML private Label statThreeCaption;
    @FXML private Label statThreeValue;
    @FXML private Label statThreeHint;
    @FXML private Label statFourCaption;
    @FXML private Label statFourValue;
    @FXML private Label statFourHint;

    @FXML private Label loansTitle;
    @FXML private Label booksTitle;
    @FXML private VBox loansList;
    @FXML private VBox booksList;

    @FXML
    private void initialize() {
        dateLabel.setText(LocalDate.now().format(DATE_FORMAT));

        DataChangePublisher.getInstance().subscribe(dashboardListener);

        dashboardRoot.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                DataChangePublisher.getInstance()
                        .unsubscribe(dashboardListener);
            }
        });
    }


    public void configureCurrentUser(User user, String role) {
        String name = user == null || user.getUsername() == null
                ? "" : user.getUsername();

        greetingLabel.setText(buildGreeting()
                + (name.isBlank() ? "" : ", " + name));

        welcomeLabel.setText("ADMIN".equals(role)
                ? "Here is a snapshot of your library today."
                : "Welcome back! Here is what is happening in your library.");

        refresh();
    }



    public void refresh() {
        hideError();
        SessionManager session = SessionManager.getInstance();

        try {
            DashboardStats stats = dashboardService.getStats();
            totalBooksLabel.setText(String.valueOf(stats.getTotalBooks()));
            totalMembersLabel.setText(String.valueOf(stats.getTotalMembers()));

            List<Book> books = bookService.getAllBooks();

            if (session.isAdmin()) {
                showAdmin(stats, books);
            } else {
                showStudent(session.getCurrentUser(), books);
            }
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError("Unable to load the dashboard. Please try again.");
        }
    }

    private void showAdmin(DashboardStats stats, List<Book> books) {
        statThreeCaption.setText("ACTIVE LOANS");
        statThreeValue.setText(String.valueOf(stats.getActiveLoans()));
        statThreeHint.setText("Books currently on loan");

        statFourCaption.setText("OVERDUE LOANS");
        statFourValue.setText(String.valueOf(stats.getOverdueLoans()));
        statFourHint.setText("Past their due date");
        markDanger(stats.getOverdueLoans() > 0);

        loansTitle.setText("Active Loans");
        booksTitle.setText("Available Books");

        List<LoanRow> loans = loanService.getActiveLoans().stream()
                .sorted(Comparator.comparing(LoanRow::getDueDate))
                .limit(LIST_LIMIT)
                .toList();

        fillLoans(loans, true);
        fillBooks(books, false);
    }

    private void showStudent(User user, List<Book> books) {
        Long memberId = user == null ? null : user.getMemberId();

        List<LoanRow> loans = memberId == null
                ? List.of()
                : loanService.getLoansByMember(memberId).stream()
                        .filter(loan -> loan.getReturnDate() == null)
                        .sorted(Comparator.comparing(LoanRow::getDueDate))
                        .toList();

        LocalDate limit = LocalDate.now().plusDays(DUE_SOON_DAYS);
        long dueSoon = loans.stream()
                .filter(loan -> !loan.getDueDate().isAfter(limit))
                .count();

        statThreeCaption.setText("MY LOANS");
        statThreeValue.setText(String.valueOf(loans.size()));
        statThreeHint.setText("Books currently borrowed");

        statFourCaption.setText("DUE SOON");
        statFourValue.setText(String.valueOf(dueSoon));
        statFourHint.setText("Due within " + DUE_SOON_DAYS + " days");
        markDanger(false);

        loansTitle.setText("My Active Loans");
        booksTitle.setText("Available Books");

        fillLoans(loans.stream().limit(LIST_LIMIT).toList(), false);
        fillBooks(books, true);
    }

    private void markDanger(boolean danger) {
        statFourValue.getStyleClass().remove("stat-value-danger");
        if (danger) {
            statFourValue.getStyleClass().add("stat-value-danger");
        }
    }

    private void fillLoans(List<LoanRow> loans, boolean admin) {
        loansList.getChildren().clear();

        if (loans.isEmpty()) {
            loansList.getChildren().add(emptyLabel(admin
                    ? "No active loans." : "You have no active loans."));
            return;
        }

        for (int i = 0; i < loans.size(); i++) {
            loansList.getChildren().add(buildLoanRow(loans.get(i), admin, i));
        }
    }

    private void fillBooks(List<Book> books, boolean canBorrow) {
        booksList.getChildren().clear();

        List<Book> available = books.stream()
                .filter(book -> book.getAvailableCopies() > 0)
                .sorted(Comparator.comparingInt(Book::getAvailableCopies)
                        .reversed()
                        .thenComparing(Book::getTitle))
                .limit(LIST_LIMIT)
                .toList();

        if (available.isEmpty()) {
            booksList.getChildren().add(emptyLabel("No books are available."));
            return;
        }

        for (int i = 0; i < available.size(); i++) {
            booksList.getChildren().add(
                    buildBookRow(available.get(i), canBorrow, i));
        }
    }

    private HBox buildLoanRow(LoanRow loan, boolean admin, int index) {
        String due = "Due " + loan.getDueDate().format(DUE_FORMAT);
        String subtitle = admin ? loan.getMemberName() + " \u00b7 " + due : due;

        HBox row = baseRow(cover(loan.getBookTitle(), index),
                loan.getBookTitle(), subtitle);
        row.getChildren().add(dueBadge(loan));

        if (admin) {
            Button returnButton = new Button("Return");
            returnButton.getStyleClass().addAll(
                    "primary-button", "table-action-button");
            returnButton.setOnAction(event -> handleReturn(loan));
            row.getChildren().add(returnButton);
        }

        return row;
    }

    private HBox buildBookRow(Book book, boolean canBorrow, int index) {
        int copies = book.getAvailableCopies();
        String subtitle = book.getAuthor() == null ? "" : book.getAuthor();

        HBox row = baseRow(cover(book.getTitle(), index),
                book.getTitle(), subtitle);

        Label availability = new Label(copies + (copies == 1
                ? " copy available" : " copies available"));
        availability.getStyleClass().add("dash-available");
        row.getChildren().add(availability);

        if (canBorrow) {
            Button borrowButton = new Button("Borrow");
            borrowButton.getStyleClass().addAll(
                    "secondary-button", "table-action-button");
            borrowButton.setOnAction(event -> handleBorrow(book));
            row.getChildren().add(borrowButton);
        }

        return row;
    }

    private HBox baseRow(StackPane cover, String title, String subtitle) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("dash-row-title");

        Label subLabel = new Label(subtitle);
        subLabel.getStyleClass().add("dash-row-sub");

        VBox text = new VBox(3, titleLabel, subLabel);
        text.setMinWidth(0);
        text.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox row = new HBox(14, cover, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("dash-row");
        return row;
    }

    private StackPane cover(String title, int index) {
        String letter = title == null || title.isBlank()
                ? "?" : title.substring(0, 1).toUpperCase(Locale.ENGLISH);

        Label letterLabel = new Label(letter);
        letterLabel.getStyleClass().add("dash-cover-letter");

        StackPane cover = new StackPane(letterLabel);
        cover.getStyleClass().addAll("dash-cover", "dash-cover-" + (index % 5));
        return cover;
    }

    private Label dueBadge(LoanRow loan) {
        LocalDate today = LocalDate.now();
        Label badge;

        if (loan.isOverdue() || loan.getDueDate().isBefore(today)) {
            badge = new Label("OVERDUE");
            badge.getStyleClass().addAll("status-badge", "status-badge-overdue");
        } else if (!loan.getDueDate().isAfter(today.plusDays(DUE_SOON_DAYS))) {
            badge = new Label("DUE SOON");
            badge.getStyleClass().addAll("status-badge", "status-badge-soon");
        } else {
            badge = new Label("ON TIME");
            badge.getStyleClass().addAll("status-badge", "status-badge-active");
        }

        return badge;
    }

    private Label emptyLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("empty-state");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    private void handleReturn(LoanRow loan) {
        hideError();

        try {
            loanService.returnBook(loan.getId());
            refresh();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError("Unable to return this book. Please try again.");
        }
    }

    private void handleBorrow(Book book) {
        hideError();
        User user = SessionManager.getInstance().getCurrentUser();

        try {
            loanService.borrowBook(book.getId(),
                    user == null ? null : user.getMemberId());
            refresh();
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError("Unable to borrow this book. Please try again.");
        }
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

    private void showError(String message) {
        dashboardErrorLabel.setText(message);
        dashboardErrorLabel.setVisible(true);
        dashboardErrorLabel.setManaged(true);
    }

    private void hideError() {
        dashboardErrorLabel.setText("");
        dashboardErrorLabel.setVisible(false);
        dashboardErrorLabel.setManaged(false);
    }
}
