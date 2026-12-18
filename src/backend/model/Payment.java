package backend.model;

import backend.util.ValidationHelper;
import java.time.LocalDateTime;

public class Payment {
    private final String id;
    private final String invoiceId;
    private final double amount;
    private final String method;
    private final LocalDateTime timestamp;

    public Payment(String id, String invoiceId, double amount, String method, LocalDateTime timestamp) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(invoiceId)) {
            throw new IllegalArgumentException("Payment ID and Invoice ID cannot be empty.");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be a finite positive number.");
        }
        if (!ValidationHelper.isValidString(method)) {
            throw new IllegalArgumentException("Payment method cannot be empty.");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Timestamp cannot be null.");
        }
        this.id = id.trim();
        this.invoiceId = invoiceId.trim();
        this.amount = amount;
        this.method = method.trim().replace(",", " ");
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public String getInvoiceId() { return invoiceId; }
    public double getAmount() { return amount; }
    public String getMethod() { return method; }
    public LocalDateTime getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return id + "," + invoiceId + "," + amount + "," + method + "," + timestamp;
    }
}