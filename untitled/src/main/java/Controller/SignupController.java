package Controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ResourceBundle;
import java.util.Timer;
import java.util.TimerTask;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SignupController implements Initializable {

    private static final Logger logger = Logger.getLogger(SignupController.class.getName());

    @FXML
    private Button signUpButton;
    @FXML
    private Button alreadyHaveAccountButton;
    @FXML
    private Label signupMessageLabel;
    @FXML
    private ImageView pizzaImageView;
    @FXML
    private ImageView logoImageView;
    @FXML
    private TextField usernameTextField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField phoneTextField;
    @FXML
    private TextField addressTextField;
    @FXML
    private TextField emailTextField;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Load pizza image
        URL pizzaUrl = getClass().getResource("/IMAGE/pizza.jpg");
        if (pizzaUrl != null) {
            Image pizzaImage = new Image(pizzaUrl.toExternalForm());
            pizzaImageView.setImage(pizzaImage);
        } else {
            logger.warning("Image pizza.jpg non trouvée !");
        }

        // Load logo image
        URL logoUrl = getClass().getResource("/IMAGE/logo.jpg");
        if (logoUrl != null) {
            Image logoImage = new Image(logoUrl.toExternalForm());
            logoImageView.setImage(logoImage);
        } else {
            logger.warning("Image logo.jpg non trouvée !");
        }
    }

    public void signUpButtonOnAction(ActionEvent event) {
        if (validateFields()) {
            registerUser();
        }
    }

    public void alreadyHaveAccountButtonOnAction(ActionEvent event) {
        try {
            Stage currentStage = (Stage) alreadyHaveAccountButton.getScene().getWindow();
            currentStage.close();

            Parent root = FXMLLoader.load(getClass().getResource("/login.fxml"));
            Stage loginStage = new Stage();
            loginStage.initStyle(StageStyle.UNDECORATED);
            loginStage.setScene(new Scene(root, 520, 400));
            loginStage.show();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Erreur lors de l'ouverture de la page de connexion", e);
            signupMessageLabel.setText("Erreur lors de l'ouverture de la page de connexion");
        }
    }

    private boolean validateFields() {
        if (usernameTextField.getText().isBlank() ||
                passwordField.getText().isBlank() ||
                phoneTextField.getText().isBlank() ||
                addressTextField.getText().isBlank() ||
                emailTextField.getText().isBlank()) {

            signupMessageLabel.setText("Veuillez remplir tous les champs");
            return false;
        }

        if (!emailTextField.getText().matches("^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$")) {
            signupMessageLabel.setText("Format d'email invalide");
            return false;
        }

        if (!phoneTextField.getText().matches("\\d+")) {
            signupMessageLabel.setText("Le numéro de téléphone doit contenir uniquement des chiffres");
            return false;
        }

        return true;
    }

    private void registerUser() {
        Connection connectionDB = null;
        PreparedStatement preparedStatement = null;

        try {
            connectionDB = DBConnection.getConnection();

            if (connectionDB == null) {
                signupMessageLabel.setText("Connexion à la base de données échouée.");
                logger.severe("Connexion à la base de données est null.");
                return;
            }

            String insertFields = "INSERT INTO client(username, password, numberPhone, adresse, email) VALUES(?, ?, ?, ?, ?)";
            preparedStatement = connectionDB.prepareStatement(insertFields);
            preparedStatement.setString(1, usernameTextField.getText());
            preparedStatement.setString(2, passwordField.getText());
            preparedStatement.setString(3, phoneTextField.getText());
            preparedStatement.setString(4, addressTextField.getText());
            preparedStatement.setString(5, emailTextField.getText());

            preparedStatement.executeUpdate();

            signupMessageLabel.setText("Inscription réussie !");

            // Redirection après 2 secondes
            new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    javafx.application.Platform.runLater(() -> {
                        try {
                            alreadyHaveAccountButtonOnAction(new ActionEvent());
                        } catch (Exception e) {
                            logger.severe("Erreur lors de la redirection: " + e.getMessage());
                        }
                    });
                }
            }, 2000);

        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Erreur lors de l'inscription", e);
            signupMessageLabel.setText("Erreur lors de l'inscription. Veuillez réessayer.");
        } finally {
            // Close resources properly
            try {
                if (preparedStatement != null) preparedStatement.close();
                if (connectionDB != null) connectionDB.close();
            } catch (SQLException e) {
                logger.log(Level.WARNING, "Erreur lors de la fermeture des ressources", e);
            }
        }
    }
}