package Controller.client;

import Controller.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import model.Order;
import model.OrderDetail;
import util.AlertUtils;
import util.SessionManager;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class OrderHistoryController implements Initializable {

    private static final Logger logger = Logger.getLogger(OrderHistoryController.class.getName());

    @FXML
    private TableView<Order> ordersTable;
    @FXML
    private TableColumn<Order, Integer> orderIdColumn;
    @FXML
    private TableColumn<Order, LocalDateTime> orderDateColumn;
    @FXML
    private TableColumn<Order, Object> orderDetailsColumn; // Changed from String to Object
    @FXML
    private TableColumn<Order, Double> orderTotalColumn;
    @FXML
    private TableColumn<Order, String> orderStatusColumn;
    @FXML
    private Button refreshButton;

    private ObservableList<Order> ordersList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableColumns();
        loadOrders();
    }

    @FXML
    public void refreshButtonOnAction() {
        loadOrders();
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));

        orderDateColumn.setCellValueFactory(new PropertyValueFactory<>("orderDate"));
        orderDateColumn.setCellFactory(column -> new TableCell<Order, LocalDateTime>() {
            private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(formatter.format(item));
                }
            }
        });

        // Fix for ClassCastException - don't use PropertyValueFactory for orderDetails
        orderDetailsColumn.setCellValueFactory(cellData -> {
            return javafx.beans.binding.Bindings.createObjectBinding(() -> cellData.getValue());
        });

        orderDetailsColumn.setCellFactory(column -> new TableCell<Order, Object>() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    Order order = (Order) item;
                    StringBuilder details = new StringBuilder();
                    for (OrderDetail detail : order.getOrderDetails()) {
                        details.append(detail.getProductName())
                                .append(" x")
                                .append(detail.getQuantity())
                                .append(", ");
                    }
                    // Supprimer la dernière virgule et espace
                    if (details.length() > 2) {
                        details.setLength(details.length() - 2);
                    }
                    setText(details.toString());
                }
            }
        });

        orderTotalColumn.setCellValueFactory(new PropertyValueFactory<>("total"));
        orderTotalColumn.setCellFactory(column -> new TableCell<Order, Double>() {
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

        orderStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
    }

    private void loadOrders() {
        ordersList.clear();

        if (SessionManager.getInstance().getCurrentClient() == null) {
            AlertUtils.showWarningAlert("Non connecté", "Impossible de charger les commandes", "Veuillez vous connecter pour voir vos commandes.");
            return;
        }

        int clientId = SessionManager.getInstance().getCurrentClient().getId();

        Connection connectionDB = null;
        PreparedStatement preparedStatement = null;
        ResultSet resultSet = null;

        try {
            connectionDB = DBConnection.getConnection();

            String query = "SELECT c.id, c.client_id, c.date_commande, c.status, r.total " +
                    "FROM commandes c " +
                    "LEFT JOIN receipt r ON c.id = r.commande_id " +
                    "WHERE c.client_id = ? " +
                    "ORDER BY c.date_commande DESC";

            preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setInt(1, clientId);
            resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                int orderId = resultSet.getInt("id");
                LocalDateTime orderDate = resultSet.getTimestamp("date_commande").toLocalDateTime();
                String status = resultSet.getString("status");
                double total = resultSet.getDouble("total");

                Order order = new Order(orderId, clientId, orderDate, status);
                order.setTotal(total);

                // Charger les détails de la commande
                loadOrderDetails(connectionDB, order);

                ordersList.add(order);
            }

            ordersTable.setItems(ordersList);

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des commandes: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger les commandes", e.getMessage());
        } finally {
            try {
                if (resultSet != null) resultSet.close();
                if (preparedStatement != null) preparedStatement.close();
                if (connectionDB != null) connectionDB.close();
            } catch (SQLException e) {
                logger.severe("Erreur lors de la fermeture des ressources: " + e.getMessage());
            }
        }
    }

    private void loadOrderDetails(Connection connectionDB, Order order) throws SQLException {
        PreparedStatement preparedStatement = null;
        ResultSet resultSet = null;

        try {
            String query = "SELECT cd.id, cd.pizza_id, cd.quantity, cd.pizza_name, p.prod_price " +
                    "FROM commande_details cd " +
                    "JOIN product p ON cd.pizza_id = p.id " +
                    "WHERE cd.commande_id = ?";

            preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setInt(1, order.getId());
            resultSet = preparedStatement.executeQuery();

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
        } finally {
            if (resultSet != null) resultSet.close();
            if (preparedStatement != null) preparedStatement.close();
        }
    }
}