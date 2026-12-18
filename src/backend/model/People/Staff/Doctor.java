package backend.model.People.Staff;

import backend.model.Department;
import backend.model.enums.Role;
import backend.util.ValidationHelper;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Doctor extends User {
    private Department department;
    private String specialty;
    private List<DayOfWeek> workingDays;
    private LocalTime startTime;
    private LocalTime endTime;
    private int slotDurationMinutes;
    private double consultationFee;

    public Doctor(String id, String name, String phone, String email,
                  String username, String password,
                  Department department, String specialty, List<DayOfWeek> workingDays,
                  LocalTime startTime, LocalTime endTime, int slotDurationMinutes, double consultationFee) {
        super(id, name, phone, email, username, password, Role.DOCTOR);
        setDepartment(department);
        setSpecialty(specialty);
        setWorkingDays(workingDays);
        setWorkingHours(startTime, endTime);
        setSlotDurationMinutes(slotDurationMinutes);
        setConsultationFee(consultationFee);
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("Department cannot be null.");
        }
        this.department = department;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        if (!ValidationHelper.isValidString(specialty)) {
            throw new IllegalArgumentException("Specialty cannot be empty.");
        }
        this.specialty = specialty.trim().replace(",", ";");
    }

    public List<DayOfWeek> getWorkingDays() {
        return workingDays;
    }

    public void setWorkingDays(List<DayOfWeek> workingDays) {
        if (workingDays == null || workingDays.isEmpty()) {
            throw new IllegalArgumentException("Doctor must have at least one working day.");
        }
        List<DayOfWeek> unique = new ArrayList<>();
        for (DayOfWeek d : workingDays) {
            if (d == null) {
                throw new IllegalArgumentException("Working day cannot be null.");
            }
            if (!unique.contains(d)) {
                unique.add(d);
            }
        }
        this.workingDays = unique;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setWorkingHours(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public void setSlotDurationMinutes(int slotDurationMinutes) {
        if (slotDurationMinutes < 5 || slotDurationMinutes > 240) {
            throw new IllegalArgumentException("Slot duration must be between 5 and 240 minutes.");
        }
        if (startTime != null && endTime != null) {
            long shiftMinutes = java.time.Duration.between(startTime, endTime).toMinutes();
            if (slotDurationMinutes > shiftMinutes) {
                throw new IllegalArgumentException("Slot duration (" + slotDurationMinutes
                        + " min) cannot exceed doctor's working shift (" + shiftMinutes + " min).");
            }
        }
        this.slotDurationMinutes = slotDurationMinutes;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(double consultationFee) {
        if (!Double.isFinite(consultationFee) || consultationFee < 0) {
            throw new IllegalArgumentException("Consultation fee must be a valid non-negative number.");
        }
        this.consultationFee = Math.round(consultationFee * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        String days = workingDays.stream().map(Enum::name).collect(Collectors.joining("|"));
        return super.toString() + "," + department.getId() + "," + department.getName() + "," +
               specialty + "," + days + "," + startTime + "," + endTime + "," +
               slotDurationMinutes + "," + consultationFee;
    }
}