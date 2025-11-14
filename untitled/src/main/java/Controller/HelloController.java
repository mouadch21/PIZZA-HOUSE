package Controller;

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
import javafx.event.ActionEvent;
import model.Client;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import util.SessionManager;

public class HelloController implements Initializable {

    private static final Logger logger = Logger.getLogger(HelloController.class.getName());

    @FXML
    private Button loginButton;
    @FXML
    private Button cancelButton;
    @FXML
    private Button createAccountButton;
    @FXML
    private Label loginMessageLabel;
    @FXML
    private ImageView pizzaImageView;
    @FXML
    private ImageView logoImageView;
    @FXML
    private TextField usernameTextField;
    @FXML
    private PasswordField enterPasswordField;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        URL pizzaUrl = getClass().getResource("/IMAGE/pizza.jpg");
        if (pizzaUrl != null) {
            pizzaImageView.setImage(new Image(pizzaUrl.toExternalForm()));
        } else {
            logger.warning("Image pizza.jpg non trouvée !");
        }

        URL logoUrl = getClass().getResource("/IMAGE/logo.jpg");
        if (logoUrl != null) {
            logoImageView.setImage(new Image(logoUrl.toExternalForm()));
        } else {
            logger.warning("Image logo.jpg non trouvée !");
        }
    }

    public void loginButtonOnAction(ActionEvent event) {
        if (!usernameTextField.getText().isBlank() && !enterPasswordField.getText().isBlank()) {
            validateLogin();
        } else {
            loginMessageLabel.setText("Veuillez entrer votre nom d'utilisateur et mot de passe.");
        }
    }

    public void cancelButtonOnAction(ActionEvent event) {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    public void createAccountButtonOnAction(ActionEvent event) {
        try {
            Stage currentStage = (Stage) createAccountButton.getScene().getWindow();
            currentStage.close();

            Parent root = FXMLLoader.load(getClass().getResource("/signup.fxml"));
            Stage signupStage = new Stage();
            signupStage.initStyle(StageStyle.UNDECORATED);
            signupStage.setScene(new Scene(root, 520, 400));
            signupStage.show();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Erreur lors de l'ouverture de la page d'inscription", e);
            loginMessageLabel.setText("Erreur lors de l'ouverture de la page d'inscription.");
        }
    }

    public void validateLogin() {
        String username = usernameTextField.getText();
        String password = enterPasswordField.getText();

        // Vérifier si c'est l'admin
        if (username.equals("admin") && password.equals("admin")) {
            loginMessageLabel.setText("Connexion admin réussie!");
            openAdminDashboard();
            return;
        }

        // Vérifier si c'est un client - Create new connection each time
        Connection connectionDB = null;
        PreparedStatement preparedStatement = null;
        ResultSet queryResult = null;

        try {
            connectionDB = DBConnection.getConnection();

            if (connectionDB == null) {
                loginMessageLabel.setText("Connexion à la base de données échouée.");
                logger.severe("Connexion à la base de données est null.");
                return;
            }

            String verifyLogin = "SELECT * FROM client WHERE username = ? AND password = ?";
            preparedStatement = connectionDB.prepareStatement(verifyLogin);
            preparedStatement.setString(1, username);
            preparedStatement.setString(2, password);

            queryResult = preparedStatement.executeQuery();

            if (queryResult.next()) {
                // Créer un objet Client avec les informations de l'utilisateur
                Client client = new Client(
                        queryResult.getInt("id"),
                        queryResult.getString("username"),
                        queryResult.getString("password"),
                        queryResult.getString("numberPhone"),
                        queryResult.getString("adresse"),
                        queryResult.getString("email")
                );

                // Stocker l'utilisateur dans la session
                SessionManager.getInstance().setCurrentClient(client);

                loginMessageLabel.setText("Connexion réussie!");
                openClientDashboard();
            } else {
                loginMessageLabel.setText("Nom d'utilisateur ou mot de passe incorrect.");
            }

        } catch (Exception e) {
            logger.log(Level.SEVERE, "Erreur lors de la validation de la connexion", e);
            loginMessageLabel.setText("Une erreur est survenue. Veuillez réessayer.");
        } finally {
            // Close all resources properly
            try {
                if (queryResult != null) queryResult.close();
                if (preparedStatement != null) preparedStatement.close();
                if (connectionDB != null) connectionDB.close();
            } catch (Exception e) {
                logger.log(Level.WARNING, "Erreur lors de la fermeture des ressources", e);
            }
        }
    }

    private void openAdminDashboard() {
        try {
            Stage currentStage = (Stage) loginButton.getScene().getWindow();
            currentStage.close();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin/admin_dashboard.fxml"));
            Parent root = loader.load();

            Stage dashboardStage = new Stage();
            dashboardStage.setTitle("Pizza House - Admin Dashboard");
            dashboardStage.setScene(new Scene(root, 1000, 600));
            dashboardStage.show();
        } catch (IOException e) {
            logger.severe("Erreur lors de l'ouverture du tableau de bord admin: " + e.getMessage());
            loginMessageLabel.setText("Erreur lors de l'ouverture du tableau de bord admin.");
        }
    }

    private void openClientDashboard() {
        try {
            Stage currentStage = (Stage) loginButton.getScene().getWindow();
            currentStage.close();

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/client/client_dashboard.fxml"));
            Parent root = loader.load();

            Stage dashboardStage = new Stage();
            dashboardStage.setTitle("Pizza House - Client Dashboard");
            dashboardStage.setScene(new Scene(root, 1000, 600));
            dashboardStage.show();
        } catch (IOException e) {
            logger.severe("Erreur lors de l'ouverture du tableau de bord client: " + e.getMessage());
            loginMessageLabel.setText("Erreur lors de l'ouverture du tableau de bord client.");
        }
    }
}