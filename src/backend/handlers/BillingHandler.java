package backend.handlers;

import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.enums.InvoiceState;
import backend.model.Payment;
import backend.repository.FileOperator;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BillingHandler {
    private final FileOperator<Invoice> invoiceFile;
    private final FileOperator<InvoiceItem> itemFile;
    private final FileOperator<Payment> paymentFile;
    private static BillingHandler instance;

    private BillingHandler(String invoicePath, String itemPath, String paymentPath) {
        if (!ValidationHelper.isValidString(invoicePath)
                || !ValidationHelper.isValidString(itemPath)
                || !ValidationHelper.isValidString(paymentPath)) {
            throw new IllegalArgumentException("Billing CSV paths cannot be empty.");
        }
        this.invoiceFile = new FileOperator<>(invoicePath.trim());
        this.itemFile = new FileOperator<>(itemPath.trim());
        this.paymentFile = new FileOperator<>(paymentPath.trim());
    }
    public static BillingHandler getInstance() {
        if (instance == null) {
            instance=new BillingHandler("data/invoices.csv","data/invoices_items.csv","data/payments.csv");
        }
        return instance;
    }

    public List<Invoice> loadInvoices() {
        List<InvoiceItem> allItems = loadItems();
        List<Payment> allPayments = loadPayments();
        List<Invoice> invoices = new ArrayList<>();

        for (String line : invoiceFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 10) {
                continue;
            }
            try {
                String id = parts[0].trim();
                if (containsInvoiceId(invoices, id)) {
                    continue;
                }
                String patientId = parts[1].trim();
                String appointmentId = parts[2].trim();
                LocalDate issueDate = LocalDate.parse(parts[3].trim());
                String strategyName = parts[4].trim();
                double subtotal = Double.parseDouble(parts[5].trim());
                double discount = Double.parseDouble(parts[6].trim());
                double total = Double.parseDouble(parts[7].trim());
                double amountPaid = Double.parseDouble(parts[8].trim());
                InvoiceState state = InvoiceState.valueOf(parts[9].trim().toUpperCase());

                List<InvoiceItem> matchedItems = new ArrayList<>();
                for (InvoiceItem item : allItems) {
                    if (item.getInvoiceId().equalsIgnoreCase(id)) {
                        matchedItems.add(item);
                    }
                }

                List<Payment> matchedPayments = new ArrayList<>();
                for (Payment payment : allPayments) {
                    if (payment.getInvoiceId().equalsIgnoreCase(id)) {
                        matchedPayments.add(payment);
                    }
                }

                invoices.add(new Invoice(
                        id, patientId, appointmentId, issueDate,
                        strategyName, subtotal, discount, total,
                        amountPaid, state, matchedItems, matchedPayments
                ));
            } catch (Exception ignored) {
            }
        }
        return invoices;
    }

    public void saveAllBillingData(List<Invoice> invoices) {
        if (invoices == null) {
            throw new IllegalArgumentException("Invoices list cannot be null.");
        }
        List<InvoiceItem> allItems = new ArrayList<>();
        List<Payment> allPayments = new ArrayList<>();
        for (Invoice inv : invoices) {
            allItems.addAll(inv.getItems());
            allPayments.addAll(inv.getPayments());
        }
        invoiceFile.saveAll(invoices);
        itemFile.saveAll(allItems);
        paymentFile.saveAll(allPayments);
    }

    private List<InvoiceItem> loadItems() {
        List<InvoiceItem> items = new ArrayList<>();
        for (String line : itemFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 5) {
                continue;
            }
            try {
                String id = parts[0].trim();
                if (containsItemId(items, id)) {
                    continue;
                }
                items.add(new InvoiceItem(
                        id, parts[1].trim(), parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Double.parseDouble(parts[4].trim())
                ));
            } catch (Exception ignored) {
            }
        }
        return items;
    }

    private List<Payment> loadPayments() {
        List<Payment> payments = new ArrayList<>();
        for (String line : paymentFile.load()) {
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) {
                continue;
            }
            String[] parts = line.split(",", -1);
            if (parts.length != 5) {
                continue;
            }
            try {
                String id = parts[0].trim();
                if (containsPaymentId(payments, id)) {
                    continue;
                }
                payments.add(new Payment(
                        id, parts[1].trim(),
                        Double.parseDouble(parts[2].trim()),
                        parts[3].trim(),
                        LocalDateTime.parse(parts[4].trim())
                ));
            } catch (Exception ignored) {
            }
        }
        return payments;
    }

    private boolean containsInvoiceId(List<Invoice> list, String id) {
        for (Invoice inv : list) {
            if (inv.getId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    private boolean containsItemId(List<InvoiceItem> list, String id) {
        for (InvoiceItem item : list) {
            if (item.getId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    private boolean containsPaymentId(List<Payment> list, String id) {
        for (Payment p : list) {
            if (p.getId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }
}