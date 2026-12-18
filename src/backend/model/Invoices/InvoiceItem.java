package backend.model.Invoices;

import backend.util.ValidationHelper;

public class InvoiceItem {
    private final String id;
    private final String invoiceId;
    private final String description;
    private final int quantity;
    private final double unitPrice;

    public InvoiceItem(String id, String invoiceId, String description, int quantity, double unitPrice) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(invoiceId)) {
            throw new IllegalArgumentException("Item ID and Invoice ID cannot be empty.");
        }
        if (!ValidationHelper.isValidString(description)) {
            throw new IllegalArgumentException("Item description cannot be empty.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (!Double.isFinite(unitPrice) || unitPrice < 0) {
            throw new IllegalArgumentException("Unit price must be a finite non-negative number.");
        }
        this.id = id.trim();
        this.invoiceId = invoiceId.trim();
        this.description = description.trim().replace(",", ";");
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public String getId() { return id; }
    public String getInvoiceId() { return invoiceId; }
    public String getDescription() { return description; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getLineTotal() { return quantity * unitPrice; }

    @Override
    public String toString() {
        return id + "," + invoiceId + "," + description + "," + quantity + "," + unitPrice;
    }
}