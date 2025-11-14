package model;

import javafx.scene.image.Image;
import util.ImageManager;

public class Product {
    private int id;
    private String prodId;
    private String name;
    private String ingredients;
    private double price;
    private int nbDemands;
    private String imagePath; // Stocke seulement le nom du fichier

    // Constructeurs
    public Product() {
        this.nbDemands = 0;
    }

    public Product(int id, String prodId, String name, String ingredients, double price, int nbDemands, String imagePath) {
        this.id = id;
        this.prodId = prodId;
        this.name = name;
        this.ingredients = ingredients;
        this.price = price;
        this.nbDemands = nbDemands;
        this.imagePath = imagePath;
    }

    // Getters et Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getProdId() {
        return prodId;
    }

    public void setProdId(String prodId) {
        this.prodId = prodId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIngredients() {
        return ingredients;
    }

    public void setIngredients(String ingredients) {
        this.ingredients = ingredients;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getNbDemands() {
        return nbDemands;
    }

    public void setNbDemands(int nbDemands) {
        this.nbDemands = nbDemands;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    /**
     * Retourne l'image JavaFX du produit
     * Utilise ImageManager pour charger l'image
     */
    public Image getImage() {
        return ImageManager.loadProductImage(this.imagePath);
    }

    /**
     * Vérifie si le produit a une image
     */
    public boolean hasImage() {
        return imagePath != null && !imagePath.trim().isEmpty();
    }

    @Override
    public String toString() {
        return name + " (" + prodId + ") - " + String.format("%.2f DH", price);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Product product = (Product) obj;
        return id == product.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}