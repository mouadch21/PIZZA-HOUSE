package Controller.admin;

import Controller.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import model.Client;
import util.AlertUtils;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.logging.Logger;

public class ManageUsersController implements Initializable {

    private static final Logger logger = Logger.getLogger(ManageUsersController.class.getName());

    @FXML
    private TableView<Client> usersTable;
    @FXML
    private TableColumn<Client, Integer> idColumn;
    @FXML
    private TableColumn<Client, String> usernameColumn;
    @FXML
    private TableColumn<Client, String> emailColumn;
    @FXML
    private TableColumn<Client, String> phoneColumn;
    @FXML
    private TableColumn<Client, String> addressColumn;
    @FXML
    private TableColumn<Client, Void> actionsColumn;
    @FXML
    private Button refreshButton;

    private ObservableList<Client> usersList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setupTableColumns();
        loadUsers();
    }

    private void setupTableColumns() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phoneNumber"));
        addressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));

        actionsColumn.setCellFactory(param -> new TableCell<>() {
            private final Button editButton = new Button("Modifier");
            private final Button deleteButton = new Button("Supprimer");
            private final HBox pane = new HBox(5, editButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
                deleteButton.setStyle("-fx-background-color: #E96151; -fx-text-fill: white;");

                editButton.setOnAction(event -> {
                    Client client = getTableView().getItems().get(getIndex());
                    showEditDialog(client);
                });

                deleteButton.setOnAction(event -> {
                    Client client = getTableView().getItems().get(getIndex());
                    showDeleteConfirmation(client);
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

    @FXML
    private void refreshButtonOnAction() {
        loadUsers();
    }

    private void loadUsers() {
        usersList.clear();

        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query = "SELECT * FROM client ORDER BY username";

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            ResultSet resultSet = preparedStatement.executeQuery();

            while (resultSet.next()) {
                Client client = new Client(
                        resultSet.getInt("id"),
                        resultSet.getString("username"),
                        resultSet.getString("password"),
                        resultSet.getString("numberPhone"),
                        resultSet.getString("adresse"),
                        resultSet.getString("email")
                );
                usersList.add(client);
            }

            usersTable.setItems(usersList);

        } catch (SQLException e) {
            logger.severe("Erreur lors du chargement des utilisateurs: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de charger les utilisateurs", e.getMessage());
        }
    }

    private void showEditDialog(Client client) {
        Dialog<Client> dialog = new Dialog<>();
        dialog.setTitle("Modifier un Utilisateur");
        dialog.setHeaderText("Modifier les détails de l'utilisateur");

        ButtonType saveButtonType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField usernameField = new TextField(client.getUsername());
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Laisser vide pour ne pas changer");
        TextField phoneField = new TextField(client.getPhoneNumber());
        TextField addressField = new TextField(client.getAddress());
        TextField emailField = new TextField(client.getEmail());

        grid.add(new Label("Nom d'utilisateur:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Mot de passe:"), 0, 1);
        grid.add(passwordField, 1, 1);
        grid.add(new Label("Téléphone:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Adresse:"), 0, 3);
        grid.add(addressField, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(emailField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    String username = usernameField.getText();
                    String password = passwordField.getText();
                    String phone = phoneField.getText();
                    String address = addressField.getText();
                    String email = emailField.getText();

                    if (username.isEmpty() || email.isEmpty()) {
                        AlertUtils.showWarningAlert("Champs obligatoires", "Veuillez remplir tous les champs obligatoires", "Le nom d'utilisateur et l'email sont obligatoires.");
                        return null;
                    }

                    // Mettre à jour le client
                    client.setUsername(username);
                    if (!password.isEmpty()) {
                        client.setPassword(password);
                    }
                    client.setPhoneNumber(phone);
                    client.setAddress(address);
                    client.setEmail(email);

                    updateUser(client, !password.isEmpty());
                    return client;
                } catch (Exception e) {
                    AlertUtils.showErrorAlert("Erreur", "Erreur lors de la modification de l'utilisateur", e.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Client> result = dialog.showAndWait();
        result.ifPresent(c -> loadUsers());
    }

    private void showDeleteConfirmation(Client client) {
        boolean confirm = AlertUtils.showConfirmationAlert(
                "Supprimer l'utilisateur",
                "Êtes-vous sûr de vouloir supprimer cet utilisateur ?",
                "Nom: " + client.getUsername() + "\nCette action est irréversible et supprimera également toutes les commandes associées."
        );

        if (confirm) {
            deleteUser(client);
        }
    }

    private void updateUser(Client client, boolean updatePassword) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        String query;
        if (updatePassword) {
            query = "UPDATE client SET username = ?, password = ?, numberPhone = ?, adresse = ?, email = ? WHERE id = ?";
        } else {
            query = "UPDATE client SET username = ?, numberPhone = ?, adresse = ?, email = ? WHERE id = ?";
        }

        try {
            PreparedStatement preparedStatement = connectionDB.prepareStatement(query);
            preparedStatement.setString(1, client.getUsername());

            if (updatePassword) {
                preparedStatement.setString(2, client.getPassword());
                preparedStatement.setString(3, client.getPhoneNumber());
                preparedStatement.setString(4, client.getAddress());
                preparedStatement.setString(5, client.getEmail());
                preparedStatement.setInt(6, client.getId());
            } else {
                preparedStatement.setString(2, client.getPhoneNumber());
                preparedStatement.setString(3, client.getAddress());
                preparedStatement.setString(4, client.getEmail());
                preparedStatement.setInt(5, client.getId());
            }

            int rowsAffected = preparedStatement.executeUpdate();

            if (rowsAffected > 0) {
                AlertUtils.showInfoAlert("Succès", "Utilisateur modifié", "L'utilisateur a été modifié avec succès.");
            } else {
                AlertUtils.showWarningAlert("Avertissement", "Aucune modification", "Aucun utilisateur n'a été modifié.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de la modification de l'utilisateur: " + e.getMessage());
            AlertUtils.showErrorAlert("Erreur", "Impossible de modifier l'utilisateur", e.getMessage());
        }
    }

    private void deleteUser(Client client) {
        DBConnection connectNow = new DBConnection();
        Connection connectionDB = connectNow.getConnection();

        try {
            // Désactiver l'auto-commit pour la transaction
            connectionDB.setAutoCommit(false);

            // Supprimer les reçus associés
            String deleteReceiptsQuery = "DELETE FROM receipt WHERE client_id = ?";
            PreparedStatement deleteReceiptsStatement = connectionDB.prepareStatement(deleteReceiptsQuery);
            deleteReceiptsStatement.setInt(1, client.getId());
            deleteReceiptsStatement.executeUpdate();

            // Supprimer les détails des commandes associées
            String deleteOrderDetailsQuery = "DELETE cd FROM commande_details cd " +
                    "JOIN commandes c ON cd.commande_id = c.id " +
                    "WHERE c.client_id = ?";
            PreparedStatement deleteOrderDetailsStatement = connectionDB.prepareStatement(deleteOrderDetailsQuery);
            deleteOrderDetailsStatement.setInt(1, client.getId());
            deleteOrderDetailsStatement.executeUpdate();

            // Supprimer les commandes associées
            String deleteOrdersQuery = "DELETE FROM commandes WHERE client_id = ?";
            PreparedStatement deleteOrdersStatement = connectionDB.prepareStatement(deleteOrdersQuery);
            deleteOrdersStatement.setInt(1, client.getId());
            deleteOrdersStatement.executeUpdate();

            // Supprimer l'utilisateur
            String deleteUserQuery = "DELETE FROM client WHERE id = ?";
            PreparedStatement deleteUserStatement = connectionDB.prepareStatement(deleteUserQuery);
            deleteUserStatement.setInt(1, client.getId());
            int rowsAffected = deleteUserStatement.executeUpdate();

            // Valider la transaction
            connectionDB.commit();

            if (rowsAffected > 0) {
                AlertUtils.showInfoAlert("Succès", "Utilisateur supprimé", "L'utilisateur a été supprimé avec succès.");
                loadUsers();
            } else {
                AlertUtils.showWarningAlert("Avertissement", "Aucune suppression", "Aucun utilisateur n'a été supprimé.");
            }

        } catch (SQLException e) {
            logger.severe("Erreur lors de la suppression de l'utilisateur: " + e.getMessage());

            try {
                // Annuler la transaction en cas d'erreur
                connectionDB.rollback();
            } catch (SQLException ex) {
                logger.severe("Erreur lors de l'annulation de la transaction: " + ex.getMessage());
            }

            AlertUtils.showErrorAlert("Erreur", "Impossible de supprimer l'utilisateur", e.getMessage());
        }
    }
}