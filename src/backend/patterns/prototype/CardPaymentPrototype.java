package backend.patterns.prototype;

/** Concrete Prototype representing a debit/credit Card POS payment. */
public class CardPaymentPrototype extends PaymentMethodPrototype {
    public CardPaymentPrototype() {
        super("Card", "EGP", "Last 4 digits or POS auth code (optional)", 1,
                "Processed via hospital POS terminal (Visa / MasterCard / Meeza).");
    }

    private CardPaymentPrototype(CardPaymentPrototype source) {
        super(source);
    }

    @Override
    public PaymentMethodPrototype clonePrototype() {
        return new CardPaymentPrototype(this);
    }
}
