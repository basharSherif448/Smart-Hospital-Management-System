package backend.patterns.prototype;

import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prototype Registry holding one master instance per supported payment method:
 * Cash, Card, Bank Transfer, and Insurance.
 * Calling createPaymentMethod(name) always returns a fresh clone via clonePrototype().
 */
public class PaymentPrototypeRegistry {
    private final Map<String, PaymentMethodPrototype> prototypes = new LinkedHashMap<>();

    public PaymentPrototypeRegistry() {
        registerDefaults();
    }

    private void registerDefaults() {
        register(new CashPaymentPrototype());
        register(new CardPaymentPrototype());
        register(new BankTransferPaymentPrototype());
        register(new InsurancePaymentPrototype());
    }

    public void register(PaymentMethodPrototype prototype) {
        if (prototype == null) {
            throw new IllegalArgumentException("Payment method prototype cannot be null.");
        }
        prototypes.put(prototype.getMethodName().toLowerCase(), prototype.clonePrototype());
    }

    /** Returns a fresh independent clone of the requested payment method prototype. */
    public PaymentMethodPrototype getPrototype(String methodName) {
        if (!ValidationHelper.isValidString(methodName)) {
            throw new IllegalArgumentException("Payment method cannot be empty.");
        }
        String key = methodName.trim().toLowerCase();
        PaymentMethodPrototype template = prototypes.get(key);
        if (template == null) {
            throw new IllegalArgumentException(
                    "Unsupported payment method '" + methodName.trim()
                            + "'. Available methods: " + String.join(", ", getAvailableMethodNames()) + ".");
        }
        return template.clonePrototype();
    }

    /** Convenience method returning a cloned prototype pre-populated with reference details. */
    public PaymentMethodPrototype getPrototype(String methodName, String referenceDetails) {
        PaymentMethodPrototype clone = getPrototype(methodName);
        clone.setReferenceDetails(referenceDetails);
        return clone;
    }

    public boolean isSupported(String methodName) {
        if (!ValidationHelper.isValidString(methodName)) return false;
        return prototypes.containsKey(methodName.trim().toLowerCase());
    }

    public List<String> getAvailableMethodNames() {
        List<String> names = new ArrayList<>();
        for (PaymentMethodPrototype p : prototypes.values()) {
            names.add(p.getMethodName());
        }
        return names;
    }

    /** Returns cloned templates for inspection in UI screens (never exposes master instances). */
    public List<PaymentMethodPrototype> getAllPrototypeCopies() {
        List<PaymentMethodPrototype> copies = new ArrayList<>();
        for (PaymentMethodPrototype p : prototypes.values()) {
            copies.add(p.clonePrototype());
        }
        return copies;
    }
}
