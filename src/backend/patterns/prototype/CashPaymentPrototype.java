package backend.patterns.prototype;

/** Concrete Prototype representing an immediate Cash payment at the billing desk. */
public class CashPaymentPrototype extends PaymentMethodPrototype {
    public CashPaymentPrototype() {
        super("Cash", "EGP", "Optional receipt note", 0,
                "Settled immediately at the hospital cashier desk.");
    }

    private CashPaymentPrototype(CashPaymentPrototype source) {
        super(source);
    }

    @Override
    public PaymentMethodPrototype clonePrototype() {
        return new CashPaymentPrototype(this);
    }
}
