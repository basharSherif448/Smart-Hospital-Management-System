package backend.model.Invoices;

import backend.model.enums.InvoiceState;
import backend.model.Payment;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Invoice {
    private final String id;
    private final String patientId;
    private final String appointmentId;
    private final LocalDate issueDate;
    private final String strategyName;
    private final double subtotal;
    private final double discount;
    private final double total;
    private double amountPaid;
    private InvoiceState state;
    private final List<InvoiceItem> items;
    private final List<Payment> payments;

    public Invoice(String id, String patientId, String appointmentId, LocalDate issueDate,
                   String strategyName, double subtotal, double discount, double total,
                   double amountPaid, InvoiceState state,
                   List<InvoiceItem> items, List<Payment> payments) {
        if (!ValidationHelper.isValidString(id) || !ValidationHelper.isValidString(patientId)) {
            throw new IllegalArgumentException("Invoice ID and Patient ID cannot be empty.");
        }
        if (issueDate == null || state == null) {
            throw new IllegalArgumentException("Issue date and state cannot be null.");
        }
        if (!Double.isFinite(subtotal) || !Double.isFinite(discount)
                || !Double.isFinite(total) || !Double.isFinite(amountPaid)) {
            throw new IllegalArgumentException("Invoice monetary values must be finite numbers.");
        }
        if (subtotal < 0 || discount < 0 || total < 0 || amountPaid < 0) {
            throw new IllegalArgumentException("Invoice monetary values cannot be negative.");
        }
        if (discount > subtotal + 0.001) {
            throw new IllegalArgumentException("Discount cannot exceed subtotal.");
        }
        if (amountPaid > total + 0.001) {
            throw new IllegalArgumentException("Amount paid cannot exceed invoice total.");
        }
        this.id = id.trim();
        this.patientId = patientId.trim();
        this.appointmentId = (appointmentId == null) ? "" : appointmentId.trim();
        this.issueDate = issueDate;
        this.strategyName = ValidationHelper.isValidString(strategyName) ? strategyName.trim() : "Standard";
        this.subtotal = subtotal;
        this.discount = discount;
        this.total = total;
        this.amountPaid = amountPaid;
        this.state = state;
        this.items = (items == null) ? new ArrayList<>() : new ArrayList<>(items);
        this.payments = (payments == null) ? new ArrayList<>() : new ArrayList<>(payments);
    }

    public void addPayment(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null.");
        }
        if (state == InvoiceState.CANCELLED || state == InvoiceState.PAID) {
            throw new IllegalStateException("Cannot add payment to a " + state + " invoice.");
        }
        double remaining = getBalanceDue();
        if (payment.getAmount() > remaining + 0.001) {
            throw new IllegalArgumentException("Payment exceeds remaining balance: " + remaining);
        }
        payments.add(payment);
        amountPaid = Math.round((amountPaid + payment.getAmount()) * 100.0) / 100.0;
        if (amountPaid >= total - 0.001) {
            amountPaid = total;
            state = InvoiceState.PAID;
        } else {
            state = InvoiceState.PARTIALLY_PAID;
        }
    }

    public void cancel() {
        if (state == InvoiceState.CANCELLED) {
            throw new IllegalStateException("Invoice is already cancelled.");
        }
        if (amountPaid > 0) {
            throw new IllegalStateException("Cannot cancel an invoice that already has payments.");
        }
        this.state = InvoiceState.CANCELLED;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getAppointmentId() { return appointmentId; }
    public LocalDate getIssueDate() { return issueDate; }
    public String getStrategyName() { return strategyName; }
    public double getSubtotal() { return subtotal; }
    public double getDiscount() { return discount; }
    public double getTotal() { return total; }
    public double getAmountPaid() { return amountPaid; }
    public double getBalanceDue() { return Math.max(0.0, Math.round((total - amountPaid) * 100.0) / 100.0); }
    public InvoiceState getState() { return state; }
    public List<InvoiceItem> getItems() { return new ArrayList<>(items); }
    public List<Payment> getPayments() { return new ArrayList<>(payments); }

    @Override
    public String toString() {
        return id + "," + patientId + "," + appointmentId + "," + issueDate + "," +
               strategyName + "," + subtotal + "," + discount + "," + total + "," +
               amountPaid + "," + state;
    }
}