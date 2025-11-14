package Controller.admin;

import Controller.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import model.Product;
import util.AlertUtils;
import util.ImageManager;

import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class ManageProductsController implements Initializable {

    private static final Logger logger = Logger.getLogger(ManageProductsController.class.getName());

    @FXML
    private TableView<Product> productsTable;
    @FXML
    private TableColumn<Product, Integer> idColumn;
    @FXML
    private TableColumn<Product, String> prodIdColumn;
    @FXML
    private TableColumn<Product, String> nameColumn;
    @FXML
    private TableColumn<Product, String> ingredientsColumn;
    @FXML
    private TableColumn<Product, Double> priceColumn;
    @FXML
    private TableColumn<Product, Integer> demandsColumn;
    @FXML
    private TableColumn<Product, Void> actionsColumn;
    @FXML
    private Button addProductButton;

    private ObservableList<Product> productsList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableColumns();
        loadProducts();
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        prodIdColumn.setCellValueFactory(new PropertyValueFactory<>("prodId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        ingredientsColumn.setCellValueFactory(new PropertyValueFactory<>("ingredients"));

        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        priceColumn.setCellFactory(column -> new TableCell<Product, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f DH", item));
                }
            }
        });

        demandsColumn.setCellValueFactory(new PropertyValueFactory<>("nbDemands"));

        actionsColumn.setCellFactory(param -> new TableCell<>() {
            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");
            private final Button viewImageButton = new Button("Image");
            private final HBox pane = new HBox(5, editButton, deleteButton, viewImageButton);

            {
                editButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 10px;");
                deleteButton.setStyle("-fx-background-color: #E96151; -fx-text-fill: white; -fx-font-size: 10px;");
                viewImageButton.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 10px;");

                editButton.setOnAction(event -> {
                    Product product = getTableView().getItems().get(getIndex());
                    showEditDialog(product);
                });

                deleteButton.setOnAction(event -> {
                    Product product = getTableView().getItems().get(getIndex());
                    showDeleteConfirmation(product);
                });

                viewImageButton.setOnAction(event -> {
                    Product product = getTableView().getItems().get(getIndex());
                    showImageDialog(product);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(pane);
                }
            }
        });
    }

    private void loadProducts() {
        productsList.clear();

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
                productsList.add(product);
            }

            productsTable.setItems(productsList);
            logger.info("Produits chargés: " + productsList.size());

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des produits: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger les produits", e.getMessage());
        }
    }

    @FXML
    private void addProductButtonOnAction() {
        showAddDialog();
    }

    private void showAddDialog() {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Ajouter un Produit");
        dialog.setHeaderText("Entrez les détails du produit");

        ButtonType saveButtonType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField prodIdField = new TextField();
        prodIdField.setPromptText("Code du produit");
        TextField nameField = new TextField();
        nameField.setPromptText("Nom du produit");
        TextArea ingredientsArea = new TextArea();
        ingredientsArea.setPromptText("Ingrédients");
        ingredientsArea.setPrefRowCount(3);
        TextField priceField = new TextField();
        priceField.setPromptText("Prix");

        Button chooseImageButton = new Button("Choisir une image");
        Label imagePathLabel = new Label("Aucune image sélectionnée");
        ImageView previewImageView = new ImageView();
        previewImageView.setFitWidth(100);
        previewImageView.setFitHeight(80);
        previewImageView.setPreserveRatio(true);

        chooseImageButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Sélectionner une image");
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp")
            );

            File selectedFile = fileChooser.showOpenDialog(dialog.getOwner());
            if (selectedFile != null) {
                if (ImageManager.isValidImageFile(selectedFile)) {
                    imagePathLabel.setText(selectedFile.getName() + " (" + ImageManager.getFileSize(selectedFile) + ")");
                    imagePathLabel.setUserData(selectedFile.getAbsolutePath());

                    // Prévisualisation
                    try {
                        Image previewImage = new Image(selectedFile.toURI().toString());
                        previewImageView.setImage(previewImage);
                    } catch (Exception ex) {
                        logger.warning("Erreur lors de la prévisualisation: " + ex.getMessage());
                    }
                } else {
                    AlertUtils.showWarningAlert("Format invalide", "Fichier image invalide",
                            "Veuillez sélectionner un fichier image valide (PNG, JPG, JPEG, GIF, BMP).");
                }
            }
        });

        grid.add(new Label("Code:"), 0, 0);
        grid.add(prodIdField, 1, 0);
        grid.add(new Label("Nom:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Ingrédients:"), 0, 2);
        grid.add(ingredientsArea, 1, 2);
        grid.add(new Label("Prix (DH):"), 0, 3);
        grid.add(priceField, 1, 3);
        grid.add(new Label("Image:"), 0, 4);
        grid.add(chooseImageButton, 1, 4);
        grid.add(imagePathLabel, 1, 5);
        grid.add(previewImageView, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    String prodId = prodIdField.getText().trim();
                    String name = nameField.getText().trim();
                    String ingredients = ingredientsArea.getText().trim();
                    double price = Double.parseDouble(priceField.getText().trim());

                    if (prodId.isEmpty() || name.isEmpty()) {
                        AlertUtils.showWarningAlert("Champs obligatoires", "Veuillez remplir tous les champs obligatoires", "Le code et le nom sont obligatoires.");
                        return null;
                    }

                    String imagePath = null;
                    if (imagePathLabel.getUserData() != null) {
                        File sourceFile = new File((String) imagePathLabel.getUserData());
                        imagePath = ImageManager.saveProductImage(sourceFile, prodId);

                        if (imagePath == null) {
                            AlertUtils.showWarningAlert("Erreur image", "Impossible de sauvegarder l'image",
                                    "L'image n'a pas pu être sauvegardée. Le produit sera créé sans image.");
                        }
                    }

                    Product product = new Product(0, prodId, name, ingredients, price, 0, imagePath);
                    saveProduct(product);
                    return product;
                } catch (NumberFormatException e) {
                    AlertUtils.showWarningAlert("Format invalide", "Le prix doit être un nombre", "Exemple: 45.50");
                    return null;
                } catch (Exception e) {
                    AlertUtils.showErrorAlert("Erreur", "Erreur lors de l'ajout du produit", e.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(product -> loadProducts());
    }

    private void showEditDialog(Product product) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle("Modifier un Produit");
        dialog.setHeaderText("Modifier les détails du produit");

        ButtonType saveButtonType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField prodIdField = new TextField(product.getProdId());
        TextField nameField = new TextField(product.getName());
        TextArea ingredientsArea = new TextArea(product.getIngredients());
        ingredientsArea.setPrefRowCount(3);
        TextField priceField = new TextField(String.format("%.2f", product.getPrice()));

        Button chooseImageButton = new Button("Changer l'image");
        Label imagePathLabel = new Label(product.hasImage() ? product.getImagePath() : "Aucune image");
        ImageView previewImageView = new ImageView();
        previewImageView.setFitWidth(100);
        previewImageView.setFitHeight(80);
        previewImageView.setPreserveRatio(true);

        // Afficher l'image actuelle
        if (product.hasImage()) {
            try {
                previewImageView.setImage(product.getImage());
            } catch (Exception e) {
                logger.warning("Erreur lors du chargement de l'image actuelle: " + e.getMessage());
            }
        }

        chooseImageButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Sélectionner une nouvelle image");
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp")
            );

            File selectedFile = fileChooser.showOpenDialog(dialog.getOwner());
            if (selectedFile != null) {
                if (ImageManager.isValidImageFile(selectedFile)) {
                    imagePathLabel.setText(selectedFile.getName() + " (" + ImageManager.getFileSize(selectedFile) + ")");
                    imagePathLabel.setUserData(selectedFile.getAbsolutePath());

                    // Prévisualisation
                    try {
                        Image previewImage = new Image(selectedFile.toURI().toString());
                        previewImageView.setImage(previewImage);
                    } catch (Exception ex) {
                        logger.warning("Erreur lors de la prévisualisation: " + ex.getMessage());
                    }
                } else {
                    AlertUtils.showWarningAlert("Format invalide", "Fichier image invalide",
                            "Veuillez sélectionner un fichier image valide (PNG, JPG, JPEG, GIF, BMP).");
                }
            }
        });

        grid.add(new Label("Code:"), 0, 0);
        grid.add(prodIdField, 1, 0);
        grid.add(new Label("Nom:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Ingrédients:"), 0, 2);
        grid.add(ingredientsArea, 1, 2);
        grid.add(new Label("Prix (DH):"), 0, 3);
        grid.add(priceField, 1, 3);
        grid.add(new Label("Image:"), 0, 4);
        grid.add(chooseImageButton, 1, 4);
        grid.add(imagePathLabel, 1, 5);
        grid.add(previewImageView, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    String prodId = prodIdField.getText().trim();
                    String name = nameField.getText().trim();
                    String ingredients = ingredientsArea.getText().trim();
                    double price = Double.parseDouble(priceField.getText().trim());

                    if (prodId.isEmpty() || name.isEmpty()) {
                        AlertUtils.showWarningAlert("Champs obligatoires", "Veuillez remplir tous les champs obligatoires", "Le code et le nom sont obligatoires.");
                        return null;
                    }

                    String imagePath = product.getImagePath();
                    if (imagePathLabel.getUserData() != null) {
                        // Supprimer l'ancienne image si elle existe
                        if (product.hasImage()) {
                            ImageManager.deleteProductImage(product.getImagePath());
                        }

                        // Sauvegarder la nouvelle image
                        File sourceFile = new File((String) imagePathLabel.getUserData());
                        imagePath = ImageManager.saveProductImage(sourceFile, prodId);

                        if (imagePath == null) {
                            AlertUtils.showWarningAlert("Erreur image", "Impossible de sauvegarder l'image",
                                    "L'image n'a pas pu être sauvegardée. L'ancienne image sera conservée.");
                            imagePath = product.getImagePath();
                        }
                    }

                    product.setProdId(prodId);
                    product.setName(name);
                    product.setIngredients(ingredients);
                    product.setPrice(price);
                    product.setImagePath(imagePath);

                    updateProduct(product);
                    return product;
                } catch (NumberFormatException e) {
                    AlertUtils.showWarningAlert("Format invalide", "Le prix doit être un nombre", "Exemple: 45.50");
                    return null;
                } catch (Exception e) {
                    AlertUtils.showErrorAlert("Erreur", "Erreur lors de la modification du produit", e.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(p -> loadProducts());
    }

    private void showImageDialog(Product product) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Image du produit");
        dialog.setHeaderText(product.getName());

        VBox content = new VBox(10);
        content.setPadding(new Insets(20));

        ImageView imageView = new ImageView();
        imageView.setFitWidth(300);
        imageView.setFitHeight(250);
        imageView.setPreserveRatio(true);

        if (product.hasImage()) {
            try {
                imageView.setImage(product.getImage());
                Label imageInfo = new Label("Fichier: " + product.getImagePath());
                content.getChildren().addAll(imageView, imageInfo);
            } catch (Exception e) {
                Label errorLabel = new Label("Erreur lors du chargement de l'image");
                content.getChildren().add(errorLabel);
            }
        } else {
            Label noImageLabel = new Label("Aucune image disponible pour ce produit");
            content.getChildren().add(noImageLabel);
        }

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void showDeleteConfirmation(Product product) {
        boolean confirm = AlertUtils.showConfirmationAlert(
                "Supprimer le produit",
                "Êtes-vous sûr de vouloir supprimer ce produit ?",
                "Nom: " + product.getName() + "\nCette action est irréversible et supprimera également l'image associée."
        );

        if (confirm) {
            deleteProduct(product);
        }
    }

    private void saveProduct(Product product) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "INSERT INTO product (prod_id, prod_name, prod_ingredients, prod_price, image) VALUES (?, ?, ?, ?, ?)";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setString(1, product.getProdId());
            preparedStatement.setString(2, product.getName());
            preparedStatement.setString(3, product.getIngredients());
            preparedStatement.setDouble(4, product.getPrice());
            preparedStatement.setString(5, product.getImagePath());

            int rowsAffected = preparedStatement.executeUpdate();

            if (rowsAffected > 0) {
                AlertUtils.showInfoAlert("Succès", "Produit ajouté", "Le produit a été ajouté avec succès.");
                logger.info("Produit ajouté: " + product.getName() + " avec image: " + product.getImagePath());
            } else {
                AlertUtils.showWarningAlert("Avertissement", "Aucune modification", "Aucun produit n'a été ajouté.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de l'ajout du produit: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible d'ajouter le produit", e.getMessage());
        }
    }

    private void updateProduct(Product product) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "UPDATE product SET prod_id = ?, prod_name = ?, prod_ingredients = ?, prod_price = ?, image = ? WHERE id = ?";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setString(1, product.getProdId());
            preparedStatement.setString(2, product.getName());
            preparedStatement.setString(3, product.getIngredients());
            preparedStatement.setDouble(4, product.getPrice());
            preparedStatement.setString(5, product.getImagePath());
            preparedStatement.setInt(6, product.getId());

            int rowsAffected = preparedStatement.executeUpdate();

            if (rowsAffected > 0) {
                AlertUtils.showInfoAlert("Succès", "Produit modifié", "Le produit a été modifié avec succès.");
                logger.info("Produit modifié: " + product.getName() + " avec image: " + product.getImagePath());
            } else {
                AlertUtils.showWarningAlert("Avertissement", "Aucune modification", "Aucun produit n'a été modifié.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de la modification du produit: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de modifier le produit", e.getMessage());
        }
    }

    private void deleteProduct(Product product) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "DELETE FROM product WHERE id = ?";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setInt(1, product.getId());

            int rowsAffected = preparedStatement.executeUpdate();

            if (rowsAffected > 0) {
                // Supprimer l'image associée
                if (product.hasImage()) {
                    ImageManager.deleteProductImage(product.getImagePath());
                }

                AlertUtils.showInfoAlert("Succès", "Produit supprimé", "Le produit a été supprimé avec succès.");
                loadProducts();
                logger.info("Produit supprimé: " + product.getName());
            } else {
                AlertUtils.showWarningAlert("Avertissement", "Aucune suppression", "Aucun produit n'a été supprimé.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de la suppression du produit: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de supprimer le produit", e.getMessage());
        }
    }
}