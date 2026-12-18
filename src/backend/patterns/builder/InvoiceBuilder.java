package backend.patterns.builder;

import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.enums.InvoiceState;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InvoiceBuilder {
    private String id;
    private String patientId;
    private String appointmentId = "";
    private LocalDate issueDate = LocalDate.now();
    private double discount = 0.0;
    private final List<InvoiceItem> items = new ArrayList<>();

    public InvoiceBuilder setId(String id) {
        this.id = id;
        return this;
    }

    public InvoiceBuilder setPatientId(String patientId) {
        this.patientId = patientId;
        return this;
    }

    public InvoiceBuilder setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
        return this;
    }

    public InvoiceBuilder setIssueDate(LocalDate issueDate) {
        if (issueDate != null) {
            this.issueDate = issueDate;
        }
        return this;
    }

    public InvoiceBuilder setDiscount(double discount) {
        if (!Double.isFinite(discount) || discount < 0) {
            throw new IllegalArgumentException("Discount must be a finite non-negative number.");
        }
        this.discount = Math.round(discount * 100.0) / 100.0;
        return this;
    }

    public InvoiceBuilder addItem(InvoiceItem item) {
        if (item != null) {
            this.items.add(item);
        }
        return this;
    }

    public Invoice build() {
        if (items.isEmpty()) {
            throw new IllegalStateException("Invoice must contain at least one item.");
        }
        double subtotal = 0.0;
        for (InvoiceItem item : items) {
            subtotal += item.getLineTotal();
        }
        subtotal = Math.round(subtotal * 100.0) / 100.0;
        if (discount > subtotal + 0.001) {
            throw new IllegalArgumentException(
                    String.format("Discount (%.2f) cannot exceed subtotal (%.2f).", discount, subtotal));
        }
        double total = Math.round((subtotal - discount) * 100.0) / 100.0;
        InvoiceState initialState = (total == 0.0) ? InvoiceState.PAID : InvoiceState.UNPAID;

        return new Invoice(
                id, patientId, appointmentId, issueDate,
                discount > 0 ? "Discounted" : "Standard",
                subtotal, discount, total,
                0.0, initialState, items, new ArrayList<>()
        );
    }
}