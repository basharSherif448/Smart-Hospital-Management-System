package backend.util;

import backend.model.Medication;
import backend.model.People.Patient;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Transparent allergy conflict checker comparing a patient's recorded allergies
 * against a medication's explicit allergen tags (plus its exact name/category).
 */
public final class AllergyChecker {
    private AllergyChecker() { }

    public static List<String> findConflicts(Patient patient, Medication medication) {
        List<String> conflicts = new ArrayList<>();
        if (patient == null || medication == null || patient.getAllergies() == null) {
            return conflicts;
        }
        String medName = medication.getName().toLowerCase(Locale.ROOT);
        String medCat = medication.getCategory().toLowerCase(Locale.ROOT);
        List<String> medAllergens = medication.getAllergens();

        for (String rawAllergy : patient.getAllergies()) {
            if (rawAllergy == null || rawAllergy.trim().isEmpty()) continue;
            String allergy = rawAllergy.trim().toLowerCase(Locale.ROOT);
            if (allergy.equals("none")) continue;

            // 1. Primary check: explicit allergen/conflict tags set on the medication
            String matchedReason = null;
            for (String tag : medAllergens) {
                String t = tag.trim().toLowerCase(Locale.ROOT);
                if (t.isEmpty() || t.equals("none")) continue;
                if (t.equals(allergy) || t.contains(allergy) || allergy.contains(t)) {
                    matchedReason = rawAllergy.trim() + " (medication allergen tag: " + tag.trim() + ")";
                    break;
                }
            }

            // 2. Fallback check: direct match against medication name or category
            if (matchedReason == null && (medName.contains(allergy) || medCat.contains(allergy))) {
                matchedReason = rawAllergy.trim() + " (matches medication name/category)";
            }

            if (matchedReason != null) {
                conflicts.add(matchedReason);
            }
        }
        return conflicts;
    }
}
