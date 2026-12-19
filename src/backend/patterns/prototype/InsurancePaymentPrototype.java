package backend.patterns.prototype;

/** Concrete Prototype representing a medical Insurance provider claim payment. */
public class InsurancePaymentPrototype extends PaymentMethodPrototype {
    public InsurancePaymentPrototype() {
        super("Insurance", "EGP", "Provider & policy/claim # (optional)", 7,
                "Submitted for insurer reimbursement and pre-authorization tracking.");
    }

    private InsurancePaymentPrototype(InsurancePaymentPrototype source) {
        super(source);
    }

    @Override
    public PaymentMethodPrototype clonePrototype() {
        return new InsurancePaymentPrototype(this);
    }
}
