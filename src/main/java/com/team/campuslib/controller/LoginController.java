package com.team.campuslib.controller;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

import com.team.campuslib.model.User;
import com.team.campuslib.service.AuthService;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginController {

    private static final String IMAGE_DIR = "/com/team/campuslib/images/";
    private static final String[] IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg"};
    private static final String SIDE_IMAGE_NAME = "login_side_image";
    private static final String LEFT_IMAGE_NAME = "login_side_image1";

    private static final double LEFT_PANEL_RATIO = 0.41;
    private static final double CARD_LEFT_RATIO = 0.063;
    private static final double CARD_WIDTH_RATIO = 0.404;
    private static final double CARD_MIN_WIDTH = 420;
    private static final double CARD_MAX_WIDTH = 680;

    private final AuthService authService = new AuthService();

    @FXML
    private StackPane loginRoot;

    @FXML
    private HBox loginContent;

    @FXML
    private StackPane loginLeftPane;

    @FXML
    private ImageView leftImage;

    @FXML
    private VBox loginCard;

    @FXML
    private StackPane sideImagePane;

    @FXML
    private ImageView sideImage;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordTextField;

    @FXML
    private Label errorLabel;

    @FXML
    private void initialize() {
        passwordTextField.textProperty()
                .bindBidirectional(passwordField.textProperty());

        usernameField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError()
        );

        passwordField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError()
        );

        loginLeftPane.prefWidthProperty().bind(
                loginRoot.widthProperty().multiply(LEFT_PANEL_RATIO));

        DoubleBinding cardWidth = Bindings.createDoubleBinding(
                () -> Math.max(CARD_MIN_WIDTH,
                        Math.min(CARD_MAX_WIDTH,
                                loginRoot.getWidth() * CARD_WIDTH_RATIO)),
                loginRoot.widthProperty());

        loginCard.prefWidthProperty().bind(cardWidth);
        loginCard.maxWidthProperty().bind(cardWidth);
        loginCard.translateXProperty().bind(
                loginRoot.widthProperty().multiply(CARD_LEFT_RATIO));

        leftImage.setImage(loadImage(LEFT_IMAGE_NAME));
        sideImage.setImage(loadImage(SIDE_IMAGE_NAME));

        loginLeftPane.widthProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        loginLeftPane.heightProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        sideImagePane.widthProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        sideImagePane.heightProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        loginRoot.widthProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());

        updateImages();
    }

    private Image loadImage(String baseName) {
        for (String extension : IMAGE_EXTENSIONS) {
            String path = IMAGE_DIR + baseName + extension;

            try (InputStream stream = getClass().getResourceAsStream(path)) {
                if (stream == null) {
                    continue;
                }

                Image image = new Image(stream);

                if (image.isError()) {
                    System.err.println("Image could not be decoded "
                            + "(WebP or corrupt file?): " + path);
                    return null;
                }

                return image;

            } catch (IOException | RuntimeException exception) {
                exception.printStackTrace();
                return null;
            }
        }

        System.err.println("Image not found: " + IMAGE_DIR + baseName
                + " (.png, .jpg or .jpeg)");
        return null;
    }

    private void updateImages() {
        fitCover(leftImage, 0,
                loginLeftPane.getWidth(), loginLeftPane.getHeight(),
                0.3, 0.3);

        double overhang = Math.max(0,
                (CARD_LEFT_RATIO + CARD_WIDTH_RATIO - LEFT_PANEL_RATIO)
                        * loginRoot.getWidth()) + 8;

        fitCover(sideImage, overhang,
                sideImagePane.getWidth() - overhang,
                sideImagePane.getHeight(),
                0.2, 0.2);
    }

    private void fitCover(ImageView view, double offsetX,
                          double width, double height,
                          double anchorX, double anchorY) {
        Image image = view.getImage();

        if (image == null || width <= 0 || height <= 0) {
            return;
        }

        double imageWidth = image.getWidth();
        double imageHeight = image.getHeight();

        double paneRatio = width / height;
        double imageRatio = imageWidth / imageHeight;

        double viewWidth;
        double viewHeight;

        if (paneRatio > imageRatio) {
            viewWidth = imageWidth;
            viewHeight = imageWidth / paneRatio;
        } else {
            viewHeight = imageHeight;
            viewWidth = imageHeight * paneRatio;
        }

        view.setViewport(new Rectangle2D(
                (imageWidth - viewWidth) * anchorX,
                (imageHeight - viewHeight) * anchorY,
                viewWidth,
                viewHeight));

        view.setLayoutX(offsetX);
        view.setLayoutY(0);
        view.setFitWidth(width);
        view.setFitHeight(height);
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
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isBlank() || password.isBlank()) {
            showError("Please enter your username and password.");
            return;
        }

        User user;

        try {
            user = authService.login(username, password);
        } catch (IllegalArgumentException exception) {
            passwordField.clear();
            showError(exception.getMessage());
            passwordField.requestFocus();
            return;
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError("Unable to sign in. Please try again.");
            return;
        }


        if (user.isMustChangePassword()) {
            boolean changed = ChangePasswordDialog.show(
                    usernameField.getScene().getWindow(),
                    usernameField.getScene().getStylesheets(),
                    authService, user, password, true);

            if (!changed) {
                authService.logout();
                passwordField.clear();
                showError("Set a new password to continue.");
                return;
            }
        }


        try {
            FXMLLoader loader = new FXMLLoader(
                    Objects.requireNonNull(
                            getClass().getResource(
                                    "/com/team/campuslib/view/MainView.fxml"),
                            "MainView.fxml not found"
                    )
            );

            Parent mainRoot = loader.load();

            MainController controller = loader.getController();
            controller.configureDemoUser(
                    user.getUsername(), user.getRole().name());

            Scene scene = usernameField.getScene();

            passwordField.clear();
            scene.setRoot(mainRoot);

        } catch (IOException | RuntimeException exception) {
            exception.printStackTrace();
            authService.logout();
            showError("Unable to open CampusLib. Please try again.");
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    @FXML
    private void handleShowSignUp() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        getClass().getResource(
                                "/com/team/campuslib/view/SignUpView.fxml"),
                        "SignUpView.fxml not found"
                )
        );

        Parent signUpRoot = loader.load();
        Scene scene = usernameField.getScene();
        scene.setRoot(signUpRoot);
    }
}
