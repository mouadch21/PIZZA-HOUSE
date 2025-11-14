package Controller;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DBConnection {
    private static final Logger logger = Logger.getLogger(DBConnection.class.getName());
    private static final String DATABASE_NAME = "pizzahouse";
    private static final String DATABASE_USER = "root";
    private static final String DATABASE_PASSWORD = "moutchow21";
    private static final String URL = "jdbc:mysql://localhost:3306/" + DATABASE_NAME + "?useSSL=false&serverTimezone=UTC";

    // Remove static connection - create new connections each time
    public DBConnection() {}

    public static Connection getConnection() {
        Connection connection = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, DATABASE_USER, DATABASE_PASSWORD);
            logger.info("Nouvelle connexion à la base de données créée.");
        } catch (ClassNotFoundException e) {
            logger.log(Level.SEVERE, "Pilote JDBC introuvable.", e);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Erreur de connexion à la base de données : ", e);
        }
        return connection;
    }

    // Alternative method that checks if connection is valid
    public Connection getValidConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection connection = DriverManager.getConnection(URL, DATABASE_USER, DATABASE_PASSWORD);
            logger.info("Connexion à la base de données réussie.");
            return connection;
        } catch (ClassNotFoundException e) {
            logger.log(Level.SEVERE, "Pilote JDBC introuvable.", e);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Erreur de connexion à la base de données : ", e);
        }
        return null;
    }

    public static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Connexion à la base de données fermée.");
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Erreur lors de la fermeture de la connexion : ", e);
            }
        }
    }
}