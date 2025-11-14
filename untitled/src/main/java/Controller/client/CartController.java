package Controller.client;

import Controller.DBConnection;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.OrderDetail;
import util.AlertUtils;
import util.SessionManager;

import java.net.URL;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class CartController implements Initializable {

    private static final Logger logger = Logger.getLogger(CartController.class.getName());

    @FXML
    private TableView<OrderDetail> cartTable;
    @FXML
    private TableColumn<OrderDetail, String> productNameColumn;
    @FXML
    private TableColumn<OrderDetail, Double> productPriceColumn;
    @FXML
    private TableColumn<OrderDetail, Integer> quantityColumn;
    @FXML
    private TableColumn<OrderDetail, Double> subtotalColumn;
    @FXML
    private TableColumn<OrderDetail, Void> actionsColumn;
    @FXML
    private Label totalLabel;
    @FXML
    private Button clearCartButton;
    @FXML
    private Button confirmOrderButton;

    private ObservableList<OrderDetail> cartItems = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableColumns();
        loadCartItems();
        updateTotal();
    }

    private void setupTableColumns() {
        productNameColumn.setCellValueFactory(new PropertyValueFactory<>("productName"));

        productPriceColumn.setCellValueFactory(new PropertyValueFactory<>("productPrice"));
        productPriceColumn.setCellFactory(column -> new TableCell<OrderDetail, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        subtotalColumn.setCellValueFactory(cellData -> {
            OrderDetail item = cellData.getValue();
            return javafx.beans.binding.Bindings.createObjectBinding(
                    () -> item.getQuantity() * item.getProductPrice()
            );
        });
        subtotalColumn.setCellFactory(column -> new TableCell<OrderDetail, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        actionsColumn.setCellFactory(param -> new TableCell<>() {
            private final Button removeButton = new Button("Supprimer");

            {
                removeButton.setStyle("-fx-background-color: #E96151; -fx-text-fill: white;");
                removeButton.setOnAction(event -> {
                    OrderDetail item = getTableView().getItems().get(getIndex());
                    SessionManager.getInstance().removeFromCart(item.getProductId());
                    loadCartItems();
                    updateTotal();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(removeButton);
                }
            }
        });
    }

    private void loadCartItems() {
        cartItems.clear();
        cartItems.addAll(SessionManager.getInstance().getCart());
        cartTable.setItems(cartItems);
    }

    private void updateTotal() {
        double total = SessionManager.getInstance().getCartTotal();
        totalLabel.setText(String.format("%.2f DH", total));

        // Désactiver le bouton de confirmation si le panier est vide
        confirmOrderButton.setDisable(cartItems.isEmpty());
    }

    @FXML
    private void clearCartButtonOnAction() {
        if (!cartItems.isEmpty()) {
            boolean confirm = AlertUtils.showConfirmationAlert(
                    "Vider le panier",
                    "Êtes-vous sûr de vouloir vider le panier ?",
                    "Tous les articles seront supprimés."
            );

            if (confirm) {
                SessionManager.getInstance().clearCart();
                loadCartItems();
                updateTotal();
                AlertUtils.showInfoAlert("Panier vidé", "Le panier a été vidé", "");
            }
        } else {
            AlertUtils.showInfoAlert("Panier vide", "Le panier est déjà vide", "");
        }
    }

    @FXML
    private void confirmOrderButtonOnAction() {
        if (cartItems.isEmpty()) {
            AlertUtils.showWarningAlert("Panier vide", "Impossible de confirmer la commande", "Le panier est vide.");
            return;
        }

        if (SessionManager.getInstance().getCurrentClient() == null) {
            AlertUtils.showWarningAlert("Non connecté", "Impossible de confirmer la commande", "Veuillez vous connecter pour passer une commande.");
            return;
        }

        boolean confirm = AlertUtils.showConfirmationAlert(
                "Confirmer la commande",
                "Êtes-vous sûr de vouloir confirmer cette commande ?",
                "Total: " + String.format("%.2f DH", SessionManager.getInstance().getCartTotal())
        );

        if (confirm) {
            saveOrder();
        }
    }

    private void saveOrder() {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        try {
            // Désactiver l'auto-commit pour la transaction
            connectionDB.setAutoCommit(false);

            // 1. Insérer la commande
            String insertOrderQuery = "INSERT INTO commandes (client_id, status) VALUES (?, 'In progress')";
            PreparedStatement orderStatement = connectionDB.prepareStatement(insertOrderQuery, Statement.RETURN_GENERATED_KEYS);
            orderStatement.setInt(1, SessionManager.getInstance().getCurrentClient().getId());
            orderStatement.executeUpdate();

            // Récupérer l'ID de la commande
            ResultSet generatedKeys = orderStatement.getGeneratedKeys();
            int orderId;
            if (generatedKeys.next()) {
                orderId = generatedKeys.getInt(1);
            } else {
                throw new SQLException("Échec de la création de la commande, aucun ID obtenu.");
            }

            // 2. Insérer les détails de la commande
            String insertDetailQuery = "INSERT INTO commande_details (commande_id, pizza_id, quantity, pizza_name) VALUES (?, ?, ?, ?)";
            PreparedStatement detailStatement = connectionDB.prepareStatement(insertDetailQuery);

            // Make a copy of the cart items to process
            List<OrderDetail> itemsToProcess = new ArrayList<>(cartItems);

            for (OrderDetail item : itemsToProcess) {
                detailStatement.setInt(1, orderId);
                detailStatement.setInt(2, item.getProductId());
                detailStatement.setInt(3, item.getQuantity());
                detailStatement.setString(4, item.getProductName());
                detailStatement.addBatch();

                // Mettre à jour le nombre de demandes pour ce produit
                String updateProductQuery = "UPDATE product SET prod_nbr_demands = prod_nbr_demands + ? WHERE id = ?";
                PreparedStatement updateProductStatement = connectionDB.prepareStatement(updateProductQuery);
                updateProductStatement.setInt(1, item.getQuantity());
                updateProductStatement.setInt(2, item.getProductId());
                updateProductStatement.executeUpdate();

                // Remove this item from the cart
                SessionManager.getInstance().removeFromCart(item.getProductId());
            }

            detailStatement.executeBatch();

            // 3. Créer le reçu
            String insertReceiptQuery = "INSERT INTO receipt (commande_id, client_id, total) VALUES (?, ?, ?)";
            PreparedStatement receiptStatement = connectionDB.prepareStatement(insertReceiptQuery);
            receiptStatement.setInt(1, orderId);
            receiptStatement.setInt(2, SessionManager.getInstance().getCurrentClient().getId());

            // Calculate total from the processed items
            double total = 0;
            for (OrderDetail item : itemsToProcess) {
                total += item.getQuantity() * item.getProductPrice();
            }

            receiptStatement.setDouble(3, total);
            receiptStatement.executeUpdate();

            // Valider la transaction
            connectionDB.commit();

            // Reload cart items
            loadCartItems();
            updateTotal();

            AlertUtils.showInfoAlert("Commande confirmée",
                    "Votre commande a été enregistrée avec succès",
                    "Numéro de commande: " + orderId);

        } catch (SQLException e) {
            logger.severe("Erreur lors de l'enregistrement de la commande: " + e.getMessage());

            try {
                // Annuler la transaction en cas d'erreur
                connectionDB.rollback();
            } catch (SQLException ex) {
                logger.severe("Erreur lors de l'annulation de la transaction: " + ex.getMessage());
            }

            AlertUtils.showErrorAlert("Erreur", "Impossible d'enregistrer la commande", e.getMessage());
        } finally {
            try {
                // Rétablir l'auto-commit
                connectionDB.setAutoCommit(true);
                connectionDB.close();
            } catch (SQLException e) {
                logger.severe("Erreur lors de la fermeture de la connexion: " + e.getMessage());
            }
        }
    }
}