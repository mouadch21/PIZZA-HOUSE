package Controller.client;

import Controller.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import model.OrderDetail;
import model.Product;
import util.AlertUtils;
import util.ImageManager;
import util.SessionManager;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class MenuController implements Initializable {

    private static final Logger logger = Logger.getLogger(MenuController.class.getName());

    @FXML
    private GridPane pizzaGrid;
    @FXML
    private Label cartCountLabel;

    private List<Product> products = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        try {
            logger.info("Initialisation du MenuController...");
            setupGridPane();
            loadProducts();
            displayProducts();
            updateCartCount();
            logger.info("MenuController initialisé avec succès");
        } catch (Exception e) {
            logger.severe("Erreur lors de l'initialisation du MenuController: " + e.getMessage());
            e.printStackTrace();
            AlertUtils.showErrorAlert("Erreur", "Erreur d'initialisation", e.getMessage());
        }
    }

    private void setupGridPane() {
        pizzaGrid.setAlignment(Pos.TOP_CENTER);
        pizzaGrid.setStyle("-fx-background-color: white;");
    }

    private void loadProducts() {
        products.clear();

        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "SELECT * FROM product ORDER BY prod_name";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                Product product = new Product(
                        resultSet.getInt("id"),
                        resultSet.getString("prod_id"),
                        resultSet.getString("prod_name"),
                        resultSet.getString("prod_ingredients"),
                        resultSet.getDouble("prod_price"),
                        resultSet.getInt("prod_nbr_demands"),
                        resultSet.getString("image") // Maintenant c'est juste le nom du fichier
                );
                products.add(product);
                logger.info("Produit chargé: " + product.getName() + " avec image: " + product.getImagePath());
            }

            logger.info("Total produits chargés: " + products.size());

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des produits: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger les produits", e.getMessage());
        } finally {
            try {
                if (connectionDB != null) {
                    connectionDB.close();
                }
            } catch (SQLException e) {
                logger.severe("Erreur lors de la fermeture de la connexion: " + e.getMessage());
            }
        }
    }

    private void displayProducts() {
        // Nettoyer le grid avant d'ajouter les nouveaux éléments
        pizzaGrid.getChildren().clear();
        pizzaGrid.getRowConstraints().clear();

        int row = 0;
        int col = 0;
        int maxCol = 3; // 3 pizzas par ligne

        for (Product product : products) {
            VBox pizzaBox = createPizzaBox(product);

            // Ajouter la contrainte de ligne si nécessaire
            if (row >= pizzaGrid.getRowConstraints().size()) {
                RowConstraints rowConstraint = new RowConstraints();
                rowConstraint.setMinHeight(350.0);
                rowConstraint.setPrefHeight(350.0);
                rowConstraint.setVgrow(Priority.SOMETIMES);
                pizzaGrid.getRowConstraints().add(rowConstraint);
            }

            pizzaGrid.add(pizzaBox, col, row);

            col++;
            if (col >= maxCol) {
                col = 0;
                row++;
            }
        }

        // Forcer la mise à jour du layout
        pizzaGrid.autosize();
    }

    private VBox createPizzaBox(Product product) {
        VBox pizzaBox = new VBox(12);
        pizzaBox.setAlignment(Pos.CENTER);
        pizzaBox.setPadding(new Insets(15));
        pizzaBox.setStyle(
                "-fx-border-color: #e0e0e0; " +
                        "-fx-border-radius: 10; " +
                        "-fx-background-color: white; " +
                        "-fx-background-radius: 10; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"
        );
        pizzaBox.setPrefWidth(230);
        pizzaBox.setMinHeight(320);
        pizzaBox.setMaxHeight(320);

        // Nom de la pizza
        Label nameLabel = new Label(product.getName());
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        nameLabel.setTextFill(Color.web("#E41E2B"));
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(200);
        nameLabel.setAlignment(Pos.CENTER);

        // Image avec conteneur fixe et ImageManager
        VBox imageContainer = new VBox();
        imageContainer.setAlignment(Pos.CENTER);
        imageContainer.setPrefHeight(120);
        imageContainer.setMinHeight(120);
        imageContainer.setMaxHeight(120);
        imageContainer.setStyle("-fx-background-color: #f9f9f9; -fx-background-radius: 8;");

        ImageView imageView = new ImageView();
        imageView.setFitWidth(180);
        imageView.setFitHeight(110);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);

        // Utiliser ImageManager pour charger l'image
        try {
            Image productImage = product.getImage();
            imageView.setImage(productImage);
            logger.info("Image affichée pour " + product.getName() + ": " + product.getImagePath());
        } catch (Exception e) {
            logger.warning("Erreur lors du chargement de l'image pour " + product.getName() + ": " + e.getMessage());
            imageView.setImage(ImageManager.loadDefaultImage());
        }

        imageContainer.getChildren().add(imageView);

        // Prix avec style amélioré
        Label priceLabel = new Label(String.format("%.2f DH", product.getPrice()));
        priceLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        priceLabel.setTextFill(Color.web("#2E7D32"));

        // Ingrédients avec limitation de hauteur
        String ingredientsText = product.getIngredients();
        if (ingredientsText != null && ingredientsText.length() > 50) {
            ingredientsText = ingredientsText.substring(0, 47) + "...";
        }

        Label ingredientsLabel = new Label("Ingrédients: " + (ingredientsText != null ? ingredientsText : "Non spécifiés"));
        ingredientsLabel.setWrapText(true);
        ingredientsLabel.setMaxWidth(200);
        ingredientsLabel.setMaxHeight(40);
        ingredientsLabel.setFont(Font.font("System", 11));
        ingredientsLabel.setTextFill(Color.web("#666666"));

        // Container pour les contrôles
        HBox controlsBox = new HBox(10);
        controlsBox.setAlignment(Pos.CENTER);

        // Spinner pour la quantité
        Spinner<Integer> quantitySpinner = new Spinner<>(0, 10, 0);
        quantitySpinner.setEditable(true);
        quantitySpinner.setPrefWidth(70);
        quantitySpinner.setStyle("-fx-font-size: 12px;");

        // Bouton Ajouter avec style moderne
        Button addButton = new Button("Ajouter");
        addButton.setStyle(
                "-fx-background-color: #E41E2B; " +
                        "-fx-text-fill: white; " +
                        "-fx-font-weight: bold; " +
                        "-fx-background-radius: 5; " +
                        "-fx-padding: 8 16 8 16;"
        );
        addButton.setPrefWidth(90);

        // Effet hover
        addButton.setOnMouseEntered(e -> addButton.setStyle(
                "-fx-background-color: #C41E2B; " +
                        "-fx-text-fill: white; " +
                        "-fx-font-weight: bold; " +
                        "-fx-background-radius: 5; " +
                        "-fx-padding: 8 16 8 16;"
        ));
        addButton.setOnMouseExited(e -> addButton.setStyle(
                "-fx-background-color: #E41E2B; " +
                        "-fx-text-fill: white; " +
                        "-fx-font-weight: bold; " +
                        "-fx-background-radius: 5; " +
                        "-fx-padding: 8 16 8 16;"
        ));

        addButton.setOnAction(e -> {
            int quantity = quantitySpinner.getValue();
            if (quantity > 0) {
                OrderDetail orderDetail = new OrderDetail(
                        product.getId(),
                        quantity,
                        product.getName(),
                        product.getPrice()
                );
                SessionManager.getInstance().addToCart(orderDetail);
                AlertUtils.showInfoAlert("Ajouté au panier",
                        product.getName() + " ajouté au panier",
                        "Quantité: " + quantity);
                updateCartCount();
                quantitySpinner.getValueFactory().setValue(0);

                logger.info("Produit ajouté au panier: " + product.getName() + " x" + quantity);
            } else {
                AlertUtils.showWarningAlert("Quantité invalide",
                        "Veuillez sélectionner une quantité",
                        "La quantité doit être supérieure à 0");
            }
        });

        controlsBox.getChildren().addAll(quantitySpinner, addButton);

        pizzaBox.getChildren().addAll(nameLabel, imageContainer, priceLabel, ingredientsLabel, controlsBox);
        return pizzaBox;
    }

    private void updateCartCount() {
        int count = 0;
        for (OrderDetail item : SessionManager.getInstance().getCart()) {
            count += item.getQuantity();
        }
        cartCountLabel.setText("Panier: " + count + " article(s)");
    }

    public void refreshMenu() {
        loadProducts();
        displayProducts();
        updateCartCount();
        logger.info("Menu actualisé");
    }
}