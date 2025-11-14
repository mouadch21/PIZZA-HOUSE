package Controller.admin;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import util.AlertUtils;
import util.SessionManager;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class AdminDashboardController implements Initializable {

    private static final Logger logger = Logger.getLogger(AdminDashboardController.class.getName());

    @FXML
    private Button manageProductsButton;
    @FXML
    private Button manageUsersButton;
    @FXML
    private Button viewOrdersButton;
    @FXML
    private Button logoutButton;
    @FXML
    private ImageView logoImageView;
    @FXML
    private StackPane contentArea;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            // Charger la page de gestion des produits par défaut
            loadPage("/admin/manage_products.fxml");

            // Charger le logo
            URL logoUrl = getClass().getResource("/IMAGE/logo.png");
            if (logoUrl != null) {
                Image logoImage = new Image(logoUrl.toExternalForm());
                logoImageView.setImage(logoImage);
            } else {
                logger.warning("Image logo.png non trouvée !");
            }
        } catch (Exception e) {
            logger.severe("Erreur lors de l'initialisation: " + e.getMessage());
        }
    }

    @FXML
    private void manageProductsButtonOnAction() {
        loadPage("/admin/manage_products.fxml");
    }

    @FXML
    private void manageUsersButtonOnAction() {
        loadPage("/admin/manage_users.fxml");
    }

    @FXML
    private void viewOrdersButtonOnAction() {
        loadPage("/admin/view_orders.fxml");
    }

    @FXML
    private void logoutButtonOnAction() {
        boolean confirm = AlertUtils.showConfirmationAlert(
                "Déconnexion",
                "Êtes-vous sûr de vouloir vous déconnecter ?",
                "Toutes les données non enregistrées seront perdues."
        );

        if (confirm) {
            SessionManager.getInstance().logout();

            try {
                // Fermer la fenêtre actuelle
                Stage currentStage = (Stage) logoutButton.getScene().getWindow();
                currentStage.close();

                // Ouvrir la page de connexion
                Parent root = FXMLLoader.load(getClass().getResource("/login.fxml"));
                Stage loginStage = new Stage();
                loginStage.initStyle(StageStyle.UNDECORATED);
                loginStage.setScene(new Scene(root, 520, 400));
                loginStage.show();
            } catch (IOException e) {
                logger.severe("Erreur lors de l'ouverture de la page de connexion: " + e.getMessage());
                AlertUtils.showErrorAlert("Erreur", "Impossible d'ouvrir la page de connexion", e.getMessage());
            }
        }
    }

    private void loadPage(String page) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(page));
            contentArea.getChildren().clear();
            contentArea.getChildren().add(root);
        } catch (IOException e) {
            logger.severe("Erreur lors du chargement de la page " + page + ": " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger la page", e.getMessage());
        }
    }
}