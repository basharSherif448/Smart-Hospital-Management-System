package backend.handlers;

import backend.model.Invoices.Invoice;
import backend.model.Invoices.InvoiceItem;
import backend.model.Payment;
import backend.model.enums.InvoiceState;
import backend.patterns.prototype.PaymentPrototypeRegistry;
import backend.repository.FileOperator;
import backend.util.CsvLoadReporter;
import backend.util.ValidationHelper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
            instance = new BillingHandler("data/invoices.csv", "data/invoice_items.csv", "data/payments.csv");
        }
        return instance;
    }

    public List<Invoice> loadInvoices() {
        String file = invoiceFile.getFileName();
        List<InvoiceItem> allItems = loadItems();
        List<Payment> allPayments = loadPayments();
        List<Invoice> invoices = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        List<String> lines;
        try {
            lines = invoiceFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return invoices;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] parts = line.split(",", -1);
            if (parts.length != 10) {
                CsvLoadReporter.report(file, lineNo, "Expected 10 columns, found " + parts.length + ".", line);
                continue;
            }
            try {
                String id = parts[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate invoice ID '" + id + "'.", line);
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
                    if (item.getInvoiceId().equalsIgnoreCase(id)) matchedItems.add(item);
                }

                List<Payment> matchedPayments = new ArrayList<>();
                for (Payment payment : allPayments) {
                    if (payment.getInvoiceId().equalsIgnoreCase(id)) matchedPayments.add(payment);
                }

                invoices.add(new Invoice(
                        id, patientId, appointmentId, issueDate,
                        strategyName, subtotal, discount, total,
                        amountPaid, state, matchedItems, matchedPayments
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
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
        String file = itemFile.getFileName();
        List<InvoiceItem> items = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        List<String> lines;
        try {
            lines = itemFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return items;
        }

        int lineNo = 0;
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] parts = line.split(",", -1);
            if (parts.length != 5) {
                CsvLoadReporter.report(file, lineNo, "Expected 5 columns, found " + parts.length + ".", line);
                continue;
            }
            try {
                String id = parts[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate invoice item ID '" + id + "'.", line);
                    continue;
                }
                items.add(new InvoiceItem(
                        id, parts[1].trim(), parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Double.parseDouble(parts[4].trim())
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return items;
    }

    private List<Payment> loadPayments() {
        String file = paymentFile.getFileName();
        List<Payment> payments = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        List<String> lines;
        try {
            lines = paymentFile.load();
        } catch (RuntimeException ex) {
            CsvLoadReporter.report(file, 0, ex.getMessage());
            return payments;
        }

        int lineNo = 0;
        PaymentPrototypeRegistry registry = new PaymentPrototypeRegistry();
        for (String line : lines) {
            lineNo++;
            if (line == null || line.trim().isEmpty() || line.trim().toLowerCase().startsWith("id,")) continue;
            String[] parts = line.split(",", -1);
            if (parts.length != 5) {
                CsvLoadReporter.report(file, lineNo, "Expected 5 columns, found " + parts.length + ".", line);
                continue;
            }
            try {
                String id = parts[0].trim();
                if (!seenIds.add(id.toLowerCase())) {
                    CsvLoadReporter.report(file, lineNo, "Duplicate payment ID '" + id + "'.", line);
                    continue;
                }
                String rawMethod = parts[3].trim();
                String baseMethod = rawMethod.contains(" [Ref:")
                        ? rawMethod.substring(0, rawMethod.indexOf(" [Ref:")).trim()
                        : rawMethod;
                if (!registry.isSupported(baseMethod)) {
                    CsvLoadReporter.report(file, lineNo,
                            "Unsupported payment method '" + baseMethod + "' (expected one of: "
                                    + String.join(", ", registry.getAvailableMethodNames()) + ").", line);
                    continue;
                }
                payments.add(new Payment(
                        id, parts[1].trim(),
                        Double.parseDouble(parts[2].trim()),
                        rawMethod,
                        LocalDateTime.parse(parts[4].trim())
                ));
            } catch (RuntimeException ex) {
                CsvLoadReporter.report(file, lineNo, ex.getMessage(), line);
            }
        }
        return payments;
    }
}
