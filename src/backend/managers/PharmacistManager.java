package backend.managers;

import backend.model.Pharmacist;
import backend.util.ValidationHelper;
import java.util.ArrayList;
import java.util.List;

/** Business rules and in-memory management for pharmacist accounts. */
public class PharmacistManager {
    private final PharmacistHandler handler;
    private final List<Pharmacist> pharmacists;

    public PharmacistManager(PharmacistHandler handler) {
        if (handler == null) throw new IllegalArgumentException("PharmacistHandler cannot be null.");
        this.handler = handler;
        this.pharmacists = handler.loadAll();
    }

    public synchronized void addPharmacist(Pharmacist pharmacist) {
        if (pharmacist == null) throw new IllegalArgumentException("Pharmacist cannot be null.");
        if (findById(pharmacist.getId()) != null)
            throw new IllegalArgumentException("Pharmacist ID already exists: " + pharmacist.getId());
        pharmacists.add(pharmacist);
        try {
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacists.remove(pharmacist);
            throw e;
        }
    }

    public synchronized void updatePharmacist(String id, String name, String phone) {
        Pharmacist pharmacist = requirePharmacist(id);
        String oldName = pharmacist.getName();
        String oldPhone = pharmacist.getPhone();
        try {
            pharmacist.setName(name);
            pharmacist.setPhone(phone);
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacist.setName(oldName);
            pharmacist.setPhone(oldPhone);
            throw e;
        }
    }

    public synchronized void setActive(String id, boolean active) {
        Pharmacist pharmacist = requirePharmacist(id);
        boolean oldValue = pharmacist.isActive();
        try {
            pharmacist.setActive(active);
            handler.saveAll(pharmacists);
        } catch (RuntimeException e) {
            pharmacist.setActive(oldValue);
            throw e;
        }
    }

    public synchronized Pharmacist findById(String id) {
        if (!ValidationHelper.isValidString(id)) return null;
        for (Pharmacist pharmacist : pharmacists) {
            if (pharmacist.getId().equalsIgnoreCase(id.trim())) return pharmacist;
        }
        return null;
    }

    public synchronized List<Pharmacist> getAllPharmacists() {
        return new ArrayList<>(pharmacists);
    }

    private Pharmacist requirePharmacist(String id) {
        Pharmacist pharmacist = findById(id);
        if (pharmacist == null) throw new IllegalArgumentException("Pharmacist not found: " + id);
        return pharmacist;
    }
}
