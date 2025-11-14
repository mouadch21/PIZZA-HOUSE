package util;

import model.Client;
import model.OrderDetail;

import java.util.ArrayList;
import java.util.List;

public class SessionManager {
    private static SessionManager instance;
    private Client currentClient;
    private List<OrderDetail> cart;

    private SessionManager() {
        cart = new ArrayList<>();
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public Client getCurrentClient() {
        return currentClient;
    }

    public void setCurrentClient(Client currentClient) {
        this.currentClient = currentClient;
    }

    public List<OrderDetail> getCart() {
        return cart;
    }

    public void addToCart(OrderDetail orderDetail) {
        // Vérifier si le produit est déjà dans le panier
        for (OrderDetail item : cart) {
            if (item.getProductId() == orderDetail.getProductId()) {
                // Mettre à jour la quantité
                item.setQuantity(item.getQuantity() + orderDetail.getQuantity());
                return;
            }
        }
        // Sinon, ajouter le nouveau produit
        cart.add(orderDetail);
    }

    public void removeFromCart(int productId) {
        cart.removeIf(item -> item.getProductId() == productId);
    }

    public void clearCart() {
        cart.clear();
    }

    public double getCartTotal() {
        double total = 0;
        for (OrderDetail item : cart) {
            total += item.getSubtotal();
        }
        return total;
    }

    public void logout() {
        currentClient = null;
        clearCart();
    }
}