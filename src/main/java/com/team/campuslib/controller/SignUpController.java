package com.team.campuslib.controller;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

import com.team.campuslib.model.User;
import com.team.campuslib.service.AuthService;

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
import javafx.scene.layout.StackPane;

public class SignUpController {

    private static final String IMAGE_DIR = "/com/team/campuslib/images/";
    private static final String[] IMAGE_EXTENSIONS = {".png", ".jpg", ".jpeg"};
    private static final String LEFT_IMAGE_NAME = "signup_left_image";
    private static final String RIGHT_IMAGE_NAME = "login_side_image1";
    private static final double MAX_IMAGE_WIDTH = 1800;

    private static final double LEFT_PANEL_RATIO = 0.47;

    private final AuthService authService = new AuthService();

    @FXML
    private StackPane signupRoot;

    @FXML
    private StackPane signupLeftPane;

    @FXML
    private StackPane signupRightPane;

    @FXML
    private ImageView signupLeftImage;

    @FXML
    private ImageView signupRightImage;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField phoneField;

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

        fullNameField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError());
        emailField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError());
        phoneField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError());
        usernameField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError());
        passwordField.textProperty().addListener(
                (observable, oldValue, newValue) -> hideError());

        signupLeftPane.prefWidthProperty().bind(
                signupRoot.widthProperty().multiply(LEFT_PANEL_RATIO));

        signupLeftImage.setImage(loadImage(LEFT_IMAGE_NAME));
        signupRightImage.setImage(loadImage(RIGHT_IMAGE_NAME));

        signupLeftPane.widthProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        signupLeftPane.heightProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        signupRightPane.widthProperty().addListener(
                (observable, oldValue, newValue) -> updateImages());
        signupRightPane.heightProperty().addListener(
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

                Image image = new Image(stream, MAX_IMAGE_WIDTH, 0, true, true);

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
        fitCover(signupLeftImage,
                signupLeftPane.getWidth(), signupLeftPane.getHeight(),
                0.5, 0.5);

        fitCover(signupRightImage,
                signupRightPane.getWidth(), signupRightPane.getHeight(),
                0.0, 0.0);
    }

    private void fitCover(ImageView view, double width, double height,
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

        view.setLayoutX(0);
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
    private void handleSignUp() {
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (fullName.isBlank() || email.isBlank() || username.isBlank()
                || password.isBlank()) {
            showError("Please fill in all required fields.");
            return;
        }

        User user;

        try {
            user = authService.signUp(
                    fullName, email, phone, username, password);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            passwordField.clear();
            showError(exception.getMessage());
            return;
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError("Unable to create your account. Please try again.");
            return;
        }

        try {
            user = authService.login(username, password);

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
            scene.setRoot(mainRoot);

        } catch (IOException | RuntimeException exception) {
            exception.printStackTrace();
            authService.logout();
            showError("Account created, but unable to open CampusLib.");
        }
    }

    @FXML
    private void handleBackToLogin() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                Objects.requireNonNull(
                        getClass().getResource(
                                "/com/team/campuslib/view/LoginView.fxml"),
                        "LoginView.fxml not found"
                )
        );

        Parent loginRoot = loader.load();
        Scene scene = fullNameField.getScene();
        scene.setRoot(loginRoot);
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
}
