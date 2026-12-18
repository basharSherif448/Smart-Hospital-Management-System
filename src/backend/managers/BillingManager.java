package backend.managers;

import backend.handlers.BillingHandler;
import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.enums.InvoiceState;
import backend.model.Payment;
import backend.patterns.builder.InvoiceBuilder;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BillingManager {
    private final BillingHandler handler;
    private final PatientManager patientManager;
    private final List<Invoice> invoices;
    private static BillingManager instance;

    private BillingManager(PatientManager patientManager) {
        if (patientManager == null) {
            throw new IllegalArgumentException("BillingHandler and PatientManager cannot be null.");
        }
        this.handler =BillingHandler.getInstance();
        this.patientManager = patientManager;
        this.invoices = handler.loadInvoices();
        handler.saveAllBillingData(invoices);
    }

    public static BillingManager getInstance() {
        if (instance == null) {
            instance = new BillingManager(PatientManager.getInstance());
        }
        return instance;
    }


    public Invoice createInvoice(String patientId, String appointmentId,
                                 List<InvoiceItem> items, double discount) {
        if (patientManager.findById(patientId) == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Invoice must contain at least one item.");
        }

        String invoiceId = generateNextInvoiceId();
        InvoiceBuilder builder = new InvoiceBuilder()
                .setId(invoiceId)
                .setPatientId(patientId)
                .setAppointmentId(appointmentId)
                .setIssueDate(LocalDate.now())
                .setDiscount(discount);

        int itemSeq = 1;
        for (InvoiceItem raw : items) {
            InvoiceItem bound = new InvoiceItem(
                    invoiceId + "-ITEM-" + itemSeq++,
                    invoiceId,
                    raw.getDescription(),
                    raw.getQuantity(),
                    raw.getUnitPrice()
            );
            builder.addItem(bound);
        }

        Invoice invoice = builder.build();
        List<Invoice> updated = new ArrayList<>(invoices);
        updated.add(invoice);
        handler.saveAllBillingData(updated);
        invoices.add(invoice);
        return invoice;
    }

    public Payment recordPayment(String invoiceId, double amount, String method) {
        Invoice invoice = findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }

        Payment payment = new Payment(
                generateNextPaymentId(),
                invoice.getId(),
                amount,
                method,
                LocalDateTime.now()
        );

        invoice.addPayment(payment);
        try {
            handler.saveAllBillingData(invoices);
        } catch (RuntimeException e) {
            invoices.clear();
            invoices.addAll(handler.loadInvoices());
            throw e;
        }
        return payment;
    }

    public void cancelInvoice(String invoiceId) {
        Invoice invoice = findById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        invoice.cancel();
        try {
            handler.saveAllBillingData(invoices);
        } catch (RuntimeException e) {
            invoices.clear();
            invoices.addAll(handler.loadInvoices());
            throw e;
        }
    }

    public Invoice findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (Invoice inv : invoices) {
            if (inv.getId().equalsIgnoreCase(id.trim())) {
                return inv;
            }
        }
        return null;
    }

    public List<Invoice> getInvoicesByPatient(String patientId) {
        List<Invoice> result = new ArrayList<>();
        if (!ValidationHelper.isValidString(patientId)) {
            return result;
        }
        for (Invoice inv : invoices) {
            if (inv.getPatientId().equalsIgnoreCase(patientId.trim())) {
                result.add(inv);
            }
        }
        return result;
    }

    public List<Invoice> getUnpaidOrPartialInvoices() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice inv : invoices) {
            if (inv.getState() == InvoiceState.UNPAID || inv.getState() == InvoiceState.PARTIALLY_PAID) {
                result.add(inv);
            }
        }
        return result;
    }

    public double getTotalCollectedRevenue() {
        double sum = 0.0;
        for (Invoice inv : invoices) {
            if (inv.getState() != InvoiceState.CANCELLED) {
                sum += inv.getAmountPaid();
            }
        }
        return Math.round(sum * 100.0) / 100.0;
    }

    public double getTotalPendingBalance() {
        double sum = 0.0;
        for (Invoice inv : invoices) {
            if (inv.getState() == InvoiceState.UNPAID || inv.getState() == InvoiceState.PARTIALLY_PAID) {
                sum += inv.getBalanceDue();
            }
        }
        return Math.round(sum * 100.0) / 100.0;
    }

    public List<Payment> getAllPayments() {
        List<Payment> all = new ArrayList<>();
        for (Invoice inv : invoices) {
            all.addAll(inv.getPayments());
        }
        return all;
    }

    public List<Invoice> getAllInvoices() {
        return new ArrayList<>(invoices);
    }

    public String generateNextInvoiceId() {
        int max = 1000;
        for (Invoice inv : invoices) {
            String id = inv.getId();
            if (id.startsWith("INV-")) {
                try {
                    int num = Integer.parseInt(id.substring(4));
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "INV-" + (max + 1);
    }

    private String generateNextPaymentId() {
        int max = 5000;
        for (Invoice inv : invoices) {
            for (Payment p : inv.getPayments()) {
                String id = p.getId();
                if (id.startsWith("PAY-")) {
                    try {
                        int num = Integer.parseInt(id.substring(4));
                        if (num > max) max = num;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return "PAY-" + (max + 1);
    }
}