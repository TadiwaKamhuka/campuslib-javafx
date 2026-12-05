package com.team.campuslib.controller;

import com.team.campuslib.model.Book;
import com.team.campuslib.model.User;
import com.team.campuslib.observer.DataChangePublisher;
import com.team.campuslib.observer.DataChangeType;
import com.team.campuslib.observer.FxDataChangeListener;
import com.team.campuslib.service.BookService;
import com.team.campuslib.service.LoanService;
import com.team.campuslib.util.SessionManager;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookController {

    private static final String ALL_CATEGORIES = "All Categories";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.ENGLISH);

    private final BookService bookService = new BookService();

    private final LoanService loanService = new LoanService();

    private final FxDataChangeListener booksListener =
            new FxDataChangeListener(DataChangeType.BOOKS, this::refreshBooks);

    private boolean updatingCategories;

    @FXML
    private VBox booksRoot;

    @FXML
    private Label dateLabel;

    @FXML
    private Label resultCountLabel;

    @FXML
    private Button addBookButton;

    private String demoRole;

    private Node defaultPlaceholder;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> searchTypeComboBox;

    @FXML
    private ComboBox<String> categoryComboBox;

    @FXML
    private TableView<Book> booksTable;

    @FXML
    private TableColumn<Book, String> titleColumn;

    @FXML
    private TableColumn<Book, String> authorColumn;

    @FXML
    private TableColumn<Book, String> isbnColumn;

    @FXML
    private TableColumn<Book, String> categoryColumn;

    @FXML
    private TableColumn<Book, Number> availableCopiesColumn;

    @FXML
    private TableColumn<Book, Void> actionsColumn;

    @FXML
    private void initialize() {
        defaultPlaceholder = booksTable.getPlaceholder();

        dateLabel.setText(LocalDate.now().format(DATE_FORMAT));

        configureTableColumns();

        searchTypeComboBox.getItems().setAll(
                "Title", "Author", "ISBN", "Category"
        );
        searchTypeComboBox.setValue("Title");

        categoryComboBox.getItems().setAll(ALL_CATEGORIES);
        categoryComboBox.setValue(ALL_CATEGORIES);

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> refreshBooks()
        );

        searchTypeComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> refreshBooks()
        );

        categoryComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (!updatingCategories) {
                        refreshBooks();
                    }
                }
        );

        DataChangePublisher.getInstance().subscribe(booksListener);

        booksRoot.sceneProperty().addListener(
                (observable, oldScene, newScene) -> {
                    if (newScene == null) {
                        DataChangePublisher.getInstance()
                                .unsubscribe(booksListener);
                    }
                }
        );

        refreshBooks();
    }

    @FXML
    private void handleSearch() {
        refreshBooks();
    }

    public void configureDemoRole(String role) {
        if (!"ADMIN".equals(role) && !"STUDENT".equals(role)) {
            throw new IllegalArgumentException("Unsupported demo role");
        }

        demoRole = role;

        boolean isAdmin = "ADMIN".equals(demoRole);

        addBookButton.setVisible(isAdmin);
        addBookButton.setManaged(isAdmin);
        addBookButton.setDisable(!isAdmin);
        addBookButton.setOnAction(event -> handleAddBook());

        configureActionCells();
        booksTable.refresh();
    }

    private void configureActionCells() {
        actionsColumn.setSortable(false);

        actionsColumn.setCellFactory(column ->
                new TableCell<Book, Void>() {

                    private final Button editButton =
                            createPreviewButton("Edit", "secondary-button");

                    private final Button deleteButton =
                            createPreviewButton("Delete", "danger-button");

                    private final Button borrowButton =
                            createPreviewButton("Borrow", "secondary-button");

                    private final HBox actionButtons = new HBox(8);

                    {
                        actionButtons.setAlignment(Pos.CENTER_LEFT);
                        setAlignment(Pos.CENTER_LEFT);

                        deleteButton.getStyleClass().add("outline-danger");

                        editButton.setDisable(false);
                        editButton.setOnAction(event -> {
                            Book book = getTableRow() == null
                                    ? null
                                    : getTableRow().getItem();

                            if (book != null) {
                                handleEdit(book);
                            }
                        });

                        deleteButton.setDisable(false);
                        deleteButton.setOnAction(event -> {
                            Book book = getTableRow() == null
                                    ? null
                                    : getTableRow().getItem();

                            if (book != null) {
                                handleDelete(book);
                            }
                        });

                        borrowButton.setDisable(false);
                        borrowButton.setOnAction(event -> {
                            Book book = getTableRow() == null
                                    ? null
                                    : getTableRow().getItem();

                            if (book != null) {
                                handleBorrow(book);
                            }
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);

                        setText(null);
                        setGraphic(null);
                        actionButtons.getChildren().clear();

                        if (empty || demoRole == null) {
                            return;
                        }

                        if ("ADMIN".equals(demoRole)) {
                            actionButtons.getChildren().setAll(
                                    editButton, deleteButton
                            );
                        } else if ("STUDENT".equals(demoRole)) {
                            Book book = getTableRow() == null
                                    ? null
                                    : getTableRow().getItem();

                            borrowButton.setDisable(
                                    book == null
                                            || book.getAvailableCopies() <= 0);

                            actionButtons.getChildren().setAll(borrowButton);
                        }

                        setGraphic(actionButtons);
                    }
                }
        );
    }

    private Button createPreviewButton(String text, String styleClass) {
        Button button = new Button(text);

        button.getStyleClass().addAll(
                styleClass,
                "table-action-button"
        );

        button.setDisable(true);

        return button;
    }

    private void configureTableColumns() {
        titleColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getTitle()
                )
        );

        titleColumn.setCellFactory(column -> new TableCell<Book, String>() {
            @Override
            protected void updateItem(String title, boolean empty) {
                super.updateItem(title, empty);

                if (empty || title == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                String letter = title.isBlank()
                        ? "?"
                        : title.substring(0, 1).toUpperCase(Locale.ENGLISH);

                Label letterLabel = new Label(letter);
                letterLabel.getStyleClass().add("book-cover-letter");

                StackPane cover = new StackPane(letterLabel);
                cover.getStyleClass().addAll(
                        "book-cover", "book-cover-" + (getIndex() % 5));

                Label name = new Label(title);
                name.getStyleClass().add("book-title-text");

                HBox box = new HBox(12, cover, name);
                box.setAlignment(Pos.CENTER_LEFT);

                setText(null);
                setGraphic(box);
            }
        });

        authorColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getAuthor()
                )
        );

        isbnColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getIsbn()
                )
        );

        categoryColumn.setCellValueFactory(
                cellData -> new SimpleStringProperty(
                        cellData.getValue().getCategory()
                )
        );

        availableCopiesColumn.setCellValueFactory(
                cellData -> new SimpleIntegerProperty(
                        cellData.getValue().getAvailableCopies()
                )
        );

        availableCopiesColumn.setCellFactory(
                column -> new TableCell<Book, Number>() {
                    {
                        setAlignment(Pos.CENTER_LEFT);
                    }

                    @Override
                    protected void updateItem(Number copies, boolean empty) {
                        super.updateItem(copies, empty);

                        if (empty || copies == null) {
                            setText(null);
                            setGraphic(null);
                            return;
                        }

                        int count = copies.intValue();

                        Label pill = new Label(String.valueOf(count));
                        pill.getStyleClass().addAll(
                                "copies-pill",
                                count > 0
                                        ? "copies-pill-ok"
                                        : "copies-pill-zero");

                        setText(null);
                        setGraphic(pill);
                    }
                }
        );
    }

    private void handleBorrow(Book book) {
        User user = SessionManager.getInstance().getCurrentUser();

        if (user == null || user.getMemberId() == null) {
            showAlert(Alert.AlertType.WARNING,
                    "Your account is not linked to a library member.");
            return;
        }

        try {
            loanService.borrowBook(book.getId(), user.getMemberId());
            refreshBooks();
            showAlert(Alert.AlertType.INFORMATION,
                    "You borrowed \"" + book.getTitle()
                            + "\". Please return it within 14 days.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showAlert(Alert.AlertType.WARNING, exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showAlert(Alert.AlertType.ERROR,
                    "Unable to borrow this book. Please try again.");
        }
    }

    private void handleAddBook() {
        showBookDialog(null);
    }

    private void handleEdit(Book book) {
        showBookDialog(book);
    }

    private void handleDelete(Book book) {
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Delete \"" + book.getTitle() + "\"? This cannot be undone.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText(null);
        confirm.initOwner(booksTable.getScene().getWindow());

        if (confirm.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return;
        }

        try {
            bookService.deleteBook(book.getId());
        } catch (IllegalArgumentException | IllegalStateException exception) {
            showAlert(Alert.AlertType.WARNING, exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showAlert(Alert.AlertType.ERROR,
                    "Unable to delete this book. Please try again.");
        }

        refreshBooks();
    }

    private String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private void showBookDialog(Book existing) {
        boolean editing = existing != null;

        TextField titleField = new TextField(
                editing ? textOrEmpty(existing.getTitle()) : "");
        TextField authorField = new TextField(
                editing ? textOrEmpty(existing.getAuthor()) : "");
        TextField isbnField = new TextField(
                editing ? textOrEmpty(existing.getIsbn()) : "");
        TextField categoryField = new TextField(
                editing ? textOrEmpty(existing.getCategory()) : "");
        TextField copiesField = new TextField(
                editing ? String.valueOf(existing.getTotalCopies()) : "1");

        titleField.setPrefWidth(280);

        Label dialogError = new Label();
        dialogError.setStyle("-fx-text-fill: #dc2626;");
        dialogError.setWrapText(true);
        dialogError.setMaxWidth(360);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));
        grid.addRow(0, new Label("Title"), titleField);
        grid.addRow(1, new Label("Author"), authorField);
        grid.addRow(2, new Label("ISBN"), isbnField);
        grid.addRow(3, new Label("Category"), categoryField);
        grid.addRow(4, new Label("Total copies"), copiesField);
        grid.add(dialogError, 0, 5, 2, 1);

        ButtonType saveType =
                new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(booksTable.getScene().getWindow());
        dialog.setTitle(editing ? "Edit Book" : "Add Book");
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes()
                .addAll(saveType, ButtonType.CANCEL);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveType);

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            int copies;

            try {
                copies = Integer.parseInt(copiesField.getText().trim());
            } catch (NumberFormatException exception) {
                dialogError.setText("Total copies must be a whole number.");
                event.consume();
                return;
            }

            String title = titleField.getText().trim();
            String author = authorField.getText().trim();
            String isbn = isbnField.getText().trim();
            String category = categoryField.getText().trim();

            try {
                if (editing) {
                    existing.setTitle(title);
                    existing.setAuthor(author);
                    existing.setIsbn(isbn);
                    existing.setCategory(category);
                    existing.setTotalCopies(copies);
                    bookService.updateBook(existing);
                } else {
                    bookService.addBook(
                            new Book(title, author, isbn, category, copies));
                }
            } catch (IllegalArgumentException | IllegalStateException exception) {
                dialogError.setText(exception.getMessage());
                event.consume();
            } catch (RuntimeException exception) {
                exception.printStackTrace();
                dialogError.setText(
                        "Unable to save this book. Please try again.");
                event.consume();
            }
        });

        dialog.showAndWait();
        refreshBooks();
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(null);
        alert.initOwner(booksTable.getScene().getWindow());
        alert.showAndWait();
    }

    private void updateCategories(List<Book> allBooks) {
        List<String> items = new ArrayList<>();
        items.add(ALL_CATEGORIES);

        allBooks.stream()
                .map(Book::getCategory)
                .filter(category -> category != null && !category.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(items::add);

        if (items.equals(categoryComboBox.getItems())) {
            return;
        }

        String selected = categoryComboBox.getValue();

        updatingCategories = true;
        try {
            categoryComboBox.getItems().setAll(items);
            categoryComboBox.setValue(
                    selected != null && items.contains(selected)
                            ? selected
                            : ALL_CATEGORIES);
        } finally {
            updatingCategories = false;
        }
    }

    private void refreshBooks() {
        String query = searchField.getText() == null
                ? ""
                : searchField.getText().trim();

        String selectedType = searchTypeComboBox.getValue() == null
                ? "Title"
                : searchTypeComboBox.getValue();

        try {
            List<Book> allBooks = bookService.getAllBooks();
            updateCategories(allBooks);

            List<Book> books = query.isBlank()
                    ? allBooks
                    : bookService.searchBooks(
                    selectedType.toLowerCase(Locale.ROOT), query);

            String category = categoryComboBox.getValue();

            if (category != null && !ALL_CATEGORIES.equals(category)) {
                books = books.stream()
                        .filter(book -> book.getCategory() != null
                                && book.getCategory()
                                .equalsIgnoreCase(category))
                        .toList();
            }

            booksTable.setItems(FXCollections.observableArrayList(books));
            booksTable.setPlaceholder(defaultPlaceholder);

            resultCountLabel.setText("Showing " + books.size()
                    + " of " + allBooks.size() + " books");

        } catch (RuntimeException exception) {
            exception.printStackTrace();
            booksTable.setItems(FXCollections.observableArrayList());
            booksTable.setPlaceholder(new Label("Unable to load books."));
            resultCountLabel.setText("");
        }
    }
}
