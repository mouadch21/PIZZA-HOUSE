package Controller.client;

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

public class ClientDashboardController implements Initializable {

    private static final Logger logger = Logger.getLogger(ClientDashboardController.class.getName());

    @FXML
    private Button menuButton;
    @FXML
    private Button ordersButton;
    @FXML
    private Button cartButton;
    @FXML
    private Button logoutButton;
    @FXML
    private ImageView logoImageView;
    @FXML
    private StackPane contentArea;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            // Charger la page menu par défaut
            loadPage("/client/menu.fxml");

            // Charger le logo si disponible
            URL logoUrl = getClass().getResource("/IMAGE/logo.png");
            if (logoUrl != null) {
                Image logoImage = new Image(logoUrl.toExternalForm());
                logoImageView.setImage(logoImage);
            } else {
                logger.warning("Image logo.png non trouvée !");
            }
        } catch (Exception e) {
            logger.severe("Erreur lors de l'initialisation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void menuButtonOnAction() {
        loadPage("/client/menu.fxml");
    }

    @FXML
    private void ordersButtonOnAction() {
        loadPage("/client/order_history.fxml");
    }

    @FXML
    private void cartButtonOnAction() {
        loadPage("/client/cart.fxml");
    }

    @FXML
    private void logoutButtonOnAction() {
        boolean confirm = AlertUtils.showConfirmationAlert(
                "Déconnexion",
                "Êtes-vous sûr de vouloir vous déconnecter ?",
                "Votre panier sera vidé."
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
            logger.info("Tentative de chargement de la page: " + page);

            // Vérifier si la ressource existe
            URL resourceUrl = getClass().getResource(page);
            if (resourceUrl == null) {
                logger.severe("Ressource non trouvée: " + page);
                AlertUtils.showErrorAlert("Erreur", "Page non trouvée",
                        "Le fichier " + page + " n'existe pas dans les ressources.");
                return;
            }

            logger.info("Ressource trouvée à: " + resourceUrl.toString());

            // Charger le FXML
            FXMLLoader loader = new FXMLLoader(resourceUrl);
            Parent root = loader.load();

            // Nettoyer et ajouter le nouveau contenu
            contentArea.getChildren().clear();
            contentArea.getChildren().add(root);

            logger.info("Page chargée avec succès: " + page);

        } catch (IOException e) {
            logger.severe("Erreur lors du chargement de la page " + page + ": " + e.getMessage());
            e.printStackTrace();

            AlertUtils.showErrorAlert("Erreur", "Impossible de charger la page",
                    "Erreur: " + e.getMessage() + "\nPage: " + page);
        } catch (Exception e) {
            logger.severe("Erreur inattendue lors du chargement de la page " + page + ": " + e.getMessage());
            e.printStackTrace();

            AlertUtils.showErrorAlert("Erreur", "Erreur inattendue",
                    "Une erreur inattendue s'est produite: " + e.getMessage());
        }
    }
}