package util;

import javafx.scene.image.Image;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

public class ImageManager {

    private static final Logger logger = Logger.getLogger(ImageManager.class.getName());
    private static final String PRODUCTS_IMAGE_PATH = "/IMAGE/products/";
    private static final String DEFAULT_IMAGE = "/IMAGE/default_pizza.jpg";

    /**
     * Charge une image de produit
     * @param imageName nom du fichier image (ex: "meat_lovers.jpg")
     * @return Image JavaFX ou image par défaut si non trouvée
     */
    public static Image loadProductImage(String imageName) {
        if (imageName == null || imageName.trim().isEmpty()) {
            return loadDefaultImage();
        }

        try {
            String imagePath = PRODUCTS_IMAGE_PATH + imageName;
            var imageUrl = ImageManager.class.getResource(imagePath);

            if (imageUrl != null) {
                Image image = new Image(imageUrl.toExternalForm());
                logger.info("Image chargée avec succès: " + imageName);
                return image;
            } else {
                logger.warning("Image non trouvée: " + imagePath + " - Utilisation de l'image par défaut");
                return loadDefaultImage();
            }
        } catch (Exception e) {
            logger.severe("Erreur lors du chargement de l'image " + imageName + ": " + e.getMessage());
            return loadDefaultImage();
        }
    }

    /**
     * Charge l'image par défaut
     */
    public static Image loadDefaultImage() {
        try {
            var defaultUrl = ImageManager.class.getResource(DEFAULT_IMAGE);
            if (defaultUrl != null) {
                return new Image(defaultUrl.toExternalForm());
            } else {
                logger.warning("Image par défaut non trouvée, création d'une image placeholder");
                // Créer une image placeholder simple
                return createPlaceholderImage();
            }
        } catch (Exception e) {
            logger.severe("Impossible de charger l'image par défaut: " + e.getMessage());
            return createPlaceholderImage();
        }
    }

    /**
     * Crée une image placeholder
     */
    private static Image createPlaceholderImage() {
        // Image 1x1 transparente comme placeholder
        return new Image("data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");
    }

    /**
     * Copie une image sélectionnée vers le dossier des produits
     * @param sourceFile fichier source sélectionné par l'utilisateur
     * @param productId ID du produit pour nommer le fichier
     * @return nom du fichier copié ou null si erreur
     */
    public static String saveProductImage(File sourceFile, String productId) {
        if (sourceFile == null || !sourceFile.exists()) {
            logger.warning("Fichier source invalide ou inexistant");
            return null;
        }

        if (!isValidImageFile(sourceFile)) {
            logger.warning("Format de fichier image invalide: " + sourceFile.getName());
            return null;
        }

        try {
            // Créer le nom du fichier basé sur l'ID du produit
            String extension = getFileExtension(sourceFile.getName());
            String newFileName = "product_" + productId.replaceAll("[^a-zA-Z0-9]", "_") + "." + extension;

            // Chemin de destination
            Path targetDir = Paths.get(System.getProperty("user.dir"), "src", "main", "resources", "IMAGE", "products");

            // Créer le dossier s'il n'existe pas
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
                logger.info("Dossier créé: " + targetDir);
            }

            Path targetPath = targetDir.resolve(newFileName);

            // Copier le fichier
            Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            logger.info("Image sauvegardée: " + newFileName + " depuis " + sourceFile.getName());
            return newFileName;

        } catch (IOException e) {
            logger.severe("Erreur lors de la sauvegarde de l'image: " + e.getMessage());
            return null;
        }
    }

    /**
     * Supprime une image de produit
     * @param imageName nom du fichier à supprimer
     * @return true si supprimé avec succès
     */
    public static boolean deleteProductImage(String imageName) {
        if (imageName == null || imageName.trim().isEmpty()) {
            return false;
        }

        try {
            Path imagePath = Paths.get(System.getProperty("user.dir"), "src", "main", "resources", "IMAGE", "products", imageName);

            if (Files.exists(imagePath)) {
                Files.delete(imagePath);
                logger.info("Image supprimée: " + imageName);
                return true;
            } else {
                logger.warning("Image à supprimer non trouvée: " + imageName);
                return false;
            }
        } catch (IOException e) {
            logger.severe("Erreur lors de la suppression de l'image " + imageName + ": " + e.getMessage());
        }

        return false;
    }

    /**
     * Obtient l'extension d'un fichier
     */
    private static String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
            return fileName.substring(lastDotIndex + 1).toLowerCase();
        }
        return "jpg"; // Extension par défaut
    }

    /**
     * Vérifie si un fichier est une image valide
     */
    public static boolean isValidImageFile(File file) {
        if (file == null || !file.exists()) {
            return false;
        }

        String extension = getFileExtension(file.getName());
        return extension.matches("jpg|jpeg|png|gif|bmp");
    }

    /**
     * Obtient la taille d'un fichier en format lisible
     */
    public static String getFileSize(File file) {
        if (file == null || !file.exists()) {
            return "0 B";
        }

        long bytes = file.length();
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}