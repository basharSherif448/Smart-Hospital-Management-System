package backend.patterns.prototype;

/** Concrete Prototype representing a Bank Transfer / InstaPay payment. */
public class BankTransferPaymentPrototype extends PaymentMethodPrototype {
    public BankTransferPaymentPrototype() {
        super("Bank Transfer", "EGP", "Transfer reference / IBAN note (optional)", 2,
                "Verified against hospital bank statement within 1-2 business days.");
    }

    private BankTransferPaymentPrototype(BankTransferPaymentPrototype source) {
        super(source);
    }

    @Override
    public PaymentMethodPrototype clonePrototype() {
        return new BankTransferPaymentPrototype(this);
    }
}
