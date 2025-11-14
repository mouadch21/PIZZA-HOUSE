package Controller.admin;

import Controller.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import model.Order;
import model.OrderDetail;
import util.AlertUtils;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class ViewOrdersController implements Initializable {

    private static final Logger logger = Logger.getLogger(ViewOrdersController.class.getName());

    @FXML
    private TableView<Order> ordersTable;
    @FXML
    private TableColumn<Order, Integer> orderIdColumn;
    @FXML
    private TableColumn<Order, String> clientColumn;
    @FXML
    private TableColumn<Order, LocalDateTime> orderDateColumn;
    @FXML
    private TableColumn<Order, String> orderDetailsColumn;
    @FXML
    private TableColumn<Order, Double> orderTotalColumn;
    @FXML
    private TableColumn<Order, String> orderStatusColumn;
    @FXML
    private TableColumn<Order, Void> actionsColumn;
    @FXML
    private Button refreshButton;

    private ObservableList<Order> ordersList = FXCollections.observableArrayList();
    private Map<Integer, String> clientNames = new HashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableStyle();
        setupTableColumns();
        loadClients();
        loadOrders();
    }

    private void setupTableStyle() {
        // Style moderne pour la table
        ordersTable.setStyle(
                "-fx-background-color: white;" +
                        "-fx-table-cell-border-color: #e0e0e0;" +
                        "-fx-selection-bar: #667eea;" +
                        "-fx-selection-bar-non-focused: #b0bec5;" +
                        "-fx-font-size: 13px;"
        );

        // Style pour les en-têtes
        ordersTable.setRowFactory(tv -> {
            TableRow<Order> row = new TableRow<>();
            row.setStyle("-fx-background-color: white;");
            row.itemProperty().addListener((obs, oldItem, newItem) -> {
                if (newItem != null) {
                    if (row.getIndex() % 2 == 0) {
                        row.setStyle("-fx-background-color: #fafafa;");
                    } else {
                        row.setStyle("-fx-background-color: white;");
                    }
                }
            });
            return row;
        });
    }

    private void setupTableColumns() {
        // ID Column avec style
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        orderIdColumn.setCellFactory(column -> new TableCell<Order, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText("#" + item);
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #667eea; -fx-alignment: center;");
                }
            }
        });

        // Client Column
        clientColumn.setCellValueFactory(cellData -> {
            int clientId = cellData.getValue().getClientId();
            String clientName = clientNames.getOrDefault(clientId, "Client #" + clientId);
            return javafx.beans.binding.Bindings.createStringBinding(() -> clientName);
        });
        clientColumn.setCellFactory(column -> new TableCell<Order, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText("👤 " + item);
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #424242;");
                }
            }
        });

        // Date Column avec style moderne
        orderDateColumn.setCellValueFactory(new PropertyValueFactory<>("orderDate"));
        orderDateColumn.setCellFactory(column -> new TableCell<Order, LocalDateTime>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy\nHH:mm");

            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText("📅 " + formatter.format(item));
                    setStyle("-fx-text-fill: #666666; -fx-font-size: 12px;");
                }
            }
        });

        // Details Column
        orderDetailsColumn.setCellFactory(column -> new TableCell<Order, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Order order = getTableView().getItems().get(getIndex());
                    if (order.getOrderDetails().isEmpty()) {
                        setText("❌ Aucun détail");
                        setStyle("-fx-text-fill: #f44336;");
                    } else {
                        StringBuilder details = new StringBuilder();
                        for (OrderDetail detail : order.getOrderDetails()) {
                            details.append(detail.getProductName())
                                    .append(" x")
                                    .append(detail.getQuantity())
                                    .append(", ");
                        }
                        if (details.length() > 2) {
                            details.setLength(details.length() - 2);
                        }

                        String detailText = details.toString();
                        if (detailText.length() > 40) {
                            detailText = detailText.substring(0, 37) + "...";
                        }
                        setText("🍕 " + detailText);
                        setStyle("-fx-text-fill: #424242; -fx-font-size: 12px;");

                        Tooltip tooltip = new Tooltip(details.toString());
                        tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: #333; -fx-text-fill: white;");
                        setTooltip(tooltip);
                    }
                }
            }
        });

        // Total Column avec style monétaire
        orderTotalColumn.setCellValueFactory(new PropertyValueFactory<>("total"));
        orderTotalColumn.setCellFactory(column -> new TableCell<Order, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("💰 %.2f DH", item));
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #2E7D32; -fx-alignment: center;");
                }
            }
        });

        // Status Column avec badges colorés
        orderStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        orderStatusColumn.setCellFactory(column -> new TableCell<Order, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String emoji = "";
                    String bgColor = "";
                    String textColor = "";

                    switch (item.toLowerCase()) {
                        case "in progress":
                            emoji = "⏳";
                            bgColor = "#FFF3E0";
                            textColor = "#E65100";
                            break;
                        case "preparation":
                            emoji = "👨‍🍳";
                            bgColor = "#E3F2FD";
                            textColor = "#1565C0";
                            break;
                        case "delivery":
                            emoji = "🚚";
                            bgColor = "#E8F5E8";
                            textColor = "#2E7D32";
                            break;
                        case "terminated":
                            emoji = "✅";
                            bgColor = "#F3E5F5";
                            textColor = "#7B1FA2";
                            break;
                        default:
                            emoji = "❓";
                            bgColor = "#F5F5F5";
                            textColor = "#424242";
                    }

                    setText(emoji + " " + item);
                    setStyle(String.format(
                            "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-weight: bold; " +
                                    "-fx-background-radius: 15; -fx-padding: 8 12 8 12; -fx-alignment: center;",
                            bgColor, textColor
                    ));
                }
            }
        });

        // Actions Column - DESIGN MODERNE
        actionsColumn.setCellFactory(param -> new TableCell<>() {
            private final ComboBox<String> statusComboBox = new ComboBox<>();
            private final Button updateButton = new Button("Mettre à jour");
            private final Button detailsButton = new Button("Détails");
            private final VBox container = new VBox(8);
            private final HBox buttonContainer = new HBox(8);

            {
                // Configuration du ComboBox
                statusComboBox.getItems().addAll("In progress", "Preparation", "Delivery", "Terminated");
                statusComboBox.setPrefWidth(140);
                statusComboBox.setStyle(
                        "-fx-background-color: white; " +
                                "-fx-border-color: #e0e0e0; " +
                                "-fx-border-radius: 8; " +
                                "-fx-background-radius: 8; " +
                                "-fx-font-size: 12px;"
                );

                // Style des boutons modernes
                updateButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #4CAF50, #45a049); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 3, 0, 0, 1);"
                );

                detailsButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #2196F3, #1976D2); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 3, 0, 0, 1);"
                );

                // Effets hover
                updateButton.setOnMouseEntered(e -> updateButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #5CBF60, #4CAF50); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 5, 0, 0, 2);"
                ));

                updateButton.setOnMouseExited(e -> updateButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #4CAF50, #45a049); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 3, 0, 0, 1);"
                ));

                detailsButton.setOnMouseEntered(e -> detailsButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #42A5F5, #2196F3); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 5, 0, 0, 2);"
                ));

                detailsButton.setOnMouseExited(e -> detailsButton.setStyle(
                        "-fx-background-color: linear-gradient(to bottom, #2196F3, #1976D2); " +
                                "-fx-text-fill: white; " +
                                "-fx-font-weight: bold; " +
                                "-fx-background-radius: 8; " +
                                "-fx-padding: 8 16 8 16; " +
                                "-fx-font-size: 11px; " +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 3, 0, 0, 1);"
                ));

                // Configuration du container
                buttonContainer.getChildren().addAll(updateButton, detailsButton);
                buttonContainer.setAlignment(Pos.CENTER);

                container.getChildren().addAll(statusComboBox, buttonContainer);
                container.setAlignment(Pos.CENTER);
                container.setPadding(new Insets(5));

                // Actions des boutons
                updateButton.setOnAction(event -> {
                    Order order = getTableView().getItems().get(getIndex());
                    String newStatus = statusComboBox.getValue();

                    if (newStatus == null) {
                        AlertUtils.showWarningAlert("Attention", "Aucun statut sélectionné",
                                "Veuillez sélectionner un statut dans la liste déroulante.");
                        return;
                    }

                    if (newStatus.equals(order.getStatus())) {
                        AlertUtils.showInfoAlert("Information", "Aucun changement",
                                "Le statut sélectionné est identique au statut actuel.");
                        return;
                    }

                    boolean confirm = AlertUtils.showConfirmationAlert(
                            "Confirmer le changement",
                            "Changer le statut de la commande #" + order.getId(),
                            "Ancien statut: " + order.getStatus() + "\nNouveau statut: " + newStatus
                    );

                    if (confirm) {
                        updateOrderStatus(order, newStatus);
                    }
                });

                detailsButton.setOnAction(event -> {
                    Order order = getTableView().getItems().get(getIndex());
                    showOrderDetails(order);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Order order = getTableView().getItems().get(getIndex());
                    statusComboBox.setValue(order.getStatus());
                    setGraphic(container);
                }
            }
        });
    }

    @FXML
    private void refreshButtonOnAction() {
        loadOrders();
        AlertUtils.showInfoAlert("Actualisation", "Données rechargées",
                "La liste des commandes a été rechargée depuis la base de données.");
    }

    // ... (rest of the methods remain the same: loadClients, loadOrders, loadOrderDetails, updateOrderStatus, showOrderDetails)

    private void loadClients() {
        clientNames.clear();
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "SELECT id, username FROM client";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                int id = resultSet.getInt("id");
                String username = resultSet.getString("username");
                clientNames.put(id, username);
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des clients: " + e.getMessage());
        }
    }

    private void loadOrders() {
        ordersList.clear();
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "SELECT c.id, c.client_id, c.date_commande, c.status, " +
                "COALESCE(r.total, 0) as total " +
                "FROM commandes c " +
                "LEFT JOIN receipt r ON c.id = r.commande_id " +
                "ORDER BY c.date_commande DESC";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                int orderId = resultSet.getInt("id");
                int clientId = resultSet.getInt("client_id");
                LocalDateTime orderDate = resultSet.getTimestamp("date_commande").toLocalDateTime();
                String status = resultSet.getString("status");
                double total = resultSet.getDouble("total");

                Order order = new Order(orderId, clientId, orderDate, status);
                order.setTotal(total);

                loadOrderDetails(connectionDB, order);
                ordersList.add(order);
            }

            ordersTable.setItems(ordersList);

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des commandes: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger les commandes", e.getMessage());
        }
    }

    private void loadOrderDetails(Connection connectionDB, Order order) throws SQLException {
        String query = "SELECT cd.id, cd.pizza_id, cd.quantity, cd.pizza_name, " +
                "COALESCE(p.prod_price, 0) as prod_price " +
                "FROM commande_details cd " +
                "LEFT JOIN product p ON cd.pizza_id = p.id " +
                "WHERE cd.commande_id = ?";

        PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
        preparedStatement.setInt(1, order.getId());
        ResultSet resultSet = preparedStatement.executeQuery();

        while (resultSet.next()) {
            OrderDetail detail = new OrderDetail(
                    resultSet.getInt("id"),
                    order.getId(),
                    resultSet.getInt("pizza_id"),
                    resultSet.getInt("quantity"),
                    resultSet.getString("pizza_name")
            );
            detail.setProductPrice(resultSet.getDouble("prod_price"));
            order.addOrderDetail(detail);
        }
    }

    private void updateOrderStatus(Order order, String newStatus) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "UPDATE commandes SET status = ? WHERE id = ?";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setString(1, newStatus);
            preparedStatement.setInt(2, order.getId());

            int rowsAffected = preparedStatement.executeUpdate();

            if (rowsAffected > 0) {
                order.setStatus(newStatus);
                ordersTable.refresh();

                AlertUtils.showInfoAlert("Succès", "Statut mis à jour",
                        "La commande #" + order.getId() + " est maintenant en statut: " + newStatus);

                logger.info("Statut de la commande " + order.getId() + " mis à jour vers: " + newStatus);
            } else {
                AlertUtils.showWarningAlert("Erreur", "Mise à jour échouée",
                        "Impossible de mettre à jour le statut de la commande.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de la mise à jour du statut: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Erreur de base de données",
                    "Impossible de mettre à jour le statut: " + e.getMessage());
        }
    }

    private void showOrderDetails(Order order) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Détails de la commande #" + order.getId());
        dialog.setHeaderText("Informations complètes");

        VBox content = new VBox(15);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: white; -fx-background-radius: 10;");

        Label clientInfo = new Label("👤 Client: " + clientNames.getOrDefault(order.getClientId(), "Client #" + order.getClientId()));
        clientInfo.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: #333;");

        Label dateInfo = new Label("📅 Date: " + order.getOrderDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        dateInfo.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

        Label statusInfo = new Label("📊 Statut: " + order.getStatus());
        statusInfo.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

        Label totalInfo = new Label("💰 Total: " + String.format("%.2f DH", order.getTotal()));
        totalInfo.setStyle("-fx-font-weight: bold; -fx-font-size: 18px; -fx-text-fill: #2E7D32;");

        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #e0e0e0;");

        content.getChildren().addAll(clientInfo, dateInfo, statusInfo, separator, totalInfo);

        if (!order.getOrderDetails().isEmpty()) {
            Label productsLabel = new Label("🍕 Produits commandés:");
            productsLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 16px; -fx-text-fill: #333;");
            content.getChildren().add(productsLabel);

            for (OrderDetail detail : order.getOrderDetails()) {
                Label productInfo = new Label(String.format("   • %s x%d - %.2f DH",
                        detail.getProductName(),
                        detail.getQuantity(),
                        detail.getSubtotal()));
                productInfo.setStyle("-fx-font-size: 14px; -fx-text-fill: #555; -fx-padding: 5 0 5 20;");
                content.getChildren().add(productInfo);
            }
        }

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        // Style du dialog
        dialog.getDialogPane().setStyle("-fx-background-color: #f8f9fa; -fx-background-radius: 15;");

        dialog.showAndWait();
    }
}