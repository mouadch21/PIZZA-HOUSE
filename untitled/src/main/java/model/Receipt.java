package model;

import java.time.LocalDateTime;

public class Receipt {
    private int id;
    private int orderId;
    private int clientId;
    private double total;
    private LocalDateTime paymentDate;

    public Receipt(int id, int orderId, int clientId, double total, LocalDateTime paymentDate) {
        this.id = id;
        this.orderId = orderId;
        this.clientId = clientId;
        this.total = total;
        this.paymentDate = paymentDate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getClientId() {
        return clientId;
    }

    public void setClientId(int clientId) {
        this.clientId = clientId;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    @Override
    public String toString() {
        return "Reçu #" + id;
    }
}