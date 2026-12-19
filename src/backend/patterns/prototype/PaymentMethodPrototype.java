package backend.patterns.prototype;

import backend.model.Payment;
import backend.util.ValidationHelper;
import java.time.LocalDateTime;

/**
 * Abstract Prototype for invoice payment methods (Creational: Prototype Design Pattern).
 * Each concrete subclass holds default settlement rules and metadata, and produces an
 * independent cloned instance for each payment transaction via clonePrototype()
 * so mutating transaction-specific fields never alters the registry template.
 */
public abstract class PaymentMethodPrototype implements Cloneable {
    private final String methodName;
    private final String currency;
    private final String referenceHint;
    private final int settlementDays;
    private final String processingNote;
    private String referenceDetails;

    protected PaymentMethodPrototype(String methodName, String currency,
                                     String referenceHint, int settlementDays,
                                     String processingNote) {
        if (!ValidationHelper.isValidString(methodName)) {
            throw new IllegalArgumentException("Payment method name cannot be empty.");
        }
        this.methodName = methodName.trim();
        this.currency = ValidationHelper.isValidString(currency) ? currency.trim() : "EGP";
        this.referenceHint = referenceHint == null ? "" : referenceHint.trim();
        this.settlementDays = Math.max(0, settlementDays);
        this.processingNote = processingNote == null ? "" : processingNote.trim();
        this.referenceDetails = "";
    }

    /** Copy constructor used by concrete prototypes during cloning. */
    protected PaymentMethodPrototype(PaymentMethodPrototype source) {
        this.methodName = source.methodName;
        this.currency = source.currency;
        this.referenceHint = source.referenceHint;
        this.settlementDays = source.settlementDays;
        this.processingNote = source.processingNote;
        this.referenceDetails = source.referenceDetails;
    }

    /** Creates an independent deep copy of this payment method prototype. */
    public abstract PaymentMethodPrototype clonePrototype();

    public String getMethodName() { return methodName; }
    public String getCurrency() { return currency; }
    public String getReferenceHint() { return referenceHint; }
    public int getSettlementDays() { return settlementDays; }
    public String getProcessingNote() { return processingNote; }
    public String getReferenceDetails() { return referenceDetails; }

    public void setReferenceDetails(String referenceDetails) {
        this.referenceDetails = (referenceDetails == null)
                ? ""
                : referenceDetails.trim().replace(",", " ").replace("\n", " ").replace("\r", " ");
    }

    /** Formats the method label stored in Payment / payments.csv (preserves 5-column CSV schema). */
    public String formatMethodLabel() {
        if (referenceDetails.isEmpty()) {
            return methodName;
        }
        return methodName + " [Ref: " + referenceDetails + "]";
    }

    /** Builds a concrete Payment record from this cloned prototype. */
    public Payment createPayment(String paymentId, String invoiceId, double amount, LocalDateTime timestamp) {
        return new Payment(paymentId, invoiceId, amount, formatMethodLabel(), timestamp);
    }

    @Override
    public String toString() {
        return methodName;
    }
}
