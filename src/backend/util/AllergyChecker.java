package backend.util;

import backend.model.Medication;
import backend.model.People.Patient;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Checks whether a medication may conflict with a patient's recorded allergies. */
public final class AllergyChecker {
    private AllergyChecker() { }

    public static List<String> findConflicts(Patient patient, Medication medication) {
        List<String> conflicts = new ArrayList<>();
        if (patient == null || medication == null || patient.getAllergies() == null) {
            return conflicts;
        }
        String medName = medication.getName().toLowerCase(Locale.ROOT);
        String medCat = medication.getCategory().toLowerCase(Locale.ROOT);

        for (String rawAllergy : patient.getAllergies()) {
            if (rawAllergy == null || rawAllergy.trim().isEmpty()) continue;
            String allergy = rawAllergy.trim().toLowerCase(Locale.ROOT);
            if (allergy.equals("none")) continue;

            boolean match = medName.contains(allergy) || medCat.contains(allergy);
            if (!match && allergy.contains("penicillin")
                    && (medName.contains("amoxicillin") || medName.contains("ampicillin")
                    || medName.contains("piperacillin") || medName.contains("co-amoxiclav"))) {
                match = true;
            }
            if (!match && (allergy.contains("aspirin") || allergy.contains("nsaid"))
                    && (medCat.contains("nsaid") || medName.contains("ibuprofen")
                    || medName.contains("naproxen") || medName.contains("diclofenac"))) {
                match = true;
            }
            if (!match && allergy.contains("sulfa")
                    && (medName.contains("sulfamethoxazole") || medName.contains("sulfasalazine"))) {
                match = true;
            }
            if (match) {
                conflicts.add(rawAllergy.trim());
            }
        }
        return conflicts;
    }
}
