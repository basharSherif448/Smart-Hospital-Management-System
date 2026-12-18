package backend.managers;

import backend.handlers.DoctorHandler;
import backend.model.Department;
import backend.model.People.Staff.Doctor;
import backend.util.ValidationHelper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class DoctorManager {
    private final DoctorHandler handler;
    private final DepartmentManager departmentManager;
    private final List<Doctor> doctors;
    private static DoctorManager instance;

    private DoctorManager(DoctorHandler handler, DepartmentManager departmentManager) {
        if (handler == null || departmentManager == null) {
            throw new IllegalArgumentException("DoctorHandler and DepartmentManager cannot be null.");
        }
        this.handler = handler;
        this.departmentManager = departmentManager;
        resetDepartmentCounts();
        this.doctors = handler.loadDoctors();
        recalculateDepartmentDoctorCounts();
        handler.saveAllDoctors(doctors);
    }

    public static DoctorManager getInstance() {
        if (instance == null) {
            instance=new DoctorManager(DoctorHandler.getInstance(), DepartmentManager.getInstance());
        }
        return instance;
    }

    public void addDoctor(Doctor doctor) {
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor cannot be null.");
        }
        if (findById(doctor.getId()) != null) {
            throw new IllegalArgumentException("Doctor ID already exists: " + doctor.getId());
        }
        if (isDuplicateContactOrUsername(doctor.getUsername(), doctor.getPhone(), null)) {
            throw new IllegalArgumentException("Doctor username or phone already exists.");
        }
        if (departmentManager.findById(doctor.getDepartment().getId()) == null) {
            throw new IllegalArgumentException("Assigned department does not exist: " + doctor.getDepartment().getId());
        }

        handler.saveDoctor(doctor);
        doctors.add(doctor);
        recalculateDepartmentDoctorCounts();
    }

    public void updateDoctor(Doctor updated) {
        if (updated == null) {
            throw new IllegalArgumentException("Doctor cannot be null.");
        }
        Doctor existing = findById(updated.getId());
        if (existing == null) {
            throw new IllegalArgumentException("Doctor not found: " + updated.getId());
        }
        if (isDuplicateContactOrUsername(updated.getUsername(), updated.getPhone(), updated.getId())) {
            throw new IllegalArgumentException("Another doctor already uses this username or phone.");
        }
        Department targetDept = departmentManager.findById(updated.getDepartment().getId());
        if (targetDept == null) {
            throw new IllegalArgumentException("Assigned department does not exist: " + updated.getDepartment().getId());
        }

        String oldName = existing.getName();
        String oldPhone = existing.getPhone();
        String oldEmail = existing.getEmail();
        String oldUsername = existing.getUsername();
        String oldPassword = existing.getPassword();
        Department oldDept = existing.getDepartment();
        String oldSpecialty = existing.getSpecialty();
        List<DayOfWeek> oldDays = new ArrayList<>(existing.getWorkingDays());
        LocalTime oldStart = existing.getStartTime();
        LocalTime oldEnd = existing.getEndTime();
        int oldSlot = existing.getSlotDurationMinutes();
        double oldFee = existing.getConsultationFee();
        boolean oldActive = existing.isActive();

        try {
            existing.setName(updated.getName());
            existing.setPhone(updated.getPhone());
            existing.setEmail(updated.getEmail());
            existing.setUsername(updated.getUsername());
            existing.setPassword(updated.getPassword());
            if (!existing.getDepartment().getId().equalsIgnoreCase(targetDept.getId())) {
                existing.setDepartment(targetDept);
            }
            existing.setSpecialty(updated.getSpecialty());
            existing.setWorkingDays(updated.getWorkingDays());
            existing.setWorkingHours(updated.getStartTime(), updated.getEndTime());
            existing.setSlotDurationMinutes(updated.getSlotDurationMinutes());
            existing.setConsultationFee(updated.getConsultationFee());
            existing.setActive(updated.isActive());

            handler.saveAllDoctors(doctors);
            recalculateDepartmentDoctorCounts();
        } catch (RuntimeException e) {
            existing.setName(oldName);
            existing.setPhone(oldPhone);
            existing.setEmail(oldEmail);
            existing.setUsername(oldUsername);
            existing.setPassword(oldPassword);
            if (!existing.getDepartment().getId().equalsIgnoreCase(oldDept.getId())) {
                existing.setDepartment(oldDept);
            }
            existing.setSpecialty(oldSpecialty);
            existing.setWorkingDays(oldDays);
            existing.setWorkingHours(oldStart, oldEnd);
            existing.setSlotDurationMinutes(oldSlot);
            existing.setConsultationFee(oldFee);
            existing.setActive(oldActive);
            recalculateDepartmentDoctorCounts();
            throw e;
        }
    }

    public void deactivateDoctor(String id) {
        setDoctorActive(id, false);
    }

    public void reactivateDoctor(String id) {
        setDoctorActive(id, true);
    }

    private void setDoctorActive(String id, boolean active) {
        Doctor doctor = findById(id);
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor not found: " + id);
        }
        if (doctor.isActive() == active) {
            return;
        }
        doctor.setActive(active);
        try {
            handler.saveAllDoctors(doctors);
            recalculateDepartmentDoctorCounts();
        } catch (RuntimeException e) {
            doctor.setActive(!active);
            recalculateDepartmentDoctorCounts();
            throw e;
        }
    }

    public Doctor authenticate(String username, String password) {
        if (!ValidationHelper.isValidString(username) || !ValidationHelper.isValidString(password)) {
            return null;
        }
        for (Doctor d : doctors) {
            if (d.isActive()
                    && d.getUsername().equalsIgnoreCase(username.trim())
                    && d.getPassword().equals(password.trim())) {
                return d;
            }
        }
        return null;
    }

    public Doctor findByUsername(String username) {
        if (!ValidationHelper.isValidString(username)) {
            return null;
        }
        for (Doctor d : doctors) {
            if (d.getUsername().equalsIgnoreCase(username.trim())) {
                return d;
            }
        }
        return null;
    }

    public Doctor findById(String id) {
        if (!ValidationHelper.isValidString(id)) {
            return null;
        }
        for (Doctor d : doctors) {
            if (d.getId().equalsIgnoreCase(id.trim())) {
                return d;
            }
        }
        return null;
    }

    public List<Doctor> getDoctorsByDepartment(String departmentId) {
        List<Doctor> result = new ArrayList<>();
        if (!ValidationHelper.isValidString(departmentId)) {
            return result;
        }
        for (Doctor d : doctors) {
            if (d.isActive() && d.getDepartment().getId().equalsIgnoreCase(departmentId.trim())) {
                result.add(d);
            }
        }
        return result;
    }

    public boolean isDoctorWorkingOn(String doctorId, LocalDate date, LocalTime time) {
        Doctor doctor = findById(doctorId);
        if (doctor == null || !doctor.isActive() || date == null || time == null) {
            return false;
        }
        if (!doctor.getWorkingDays().contains(date.getDayOfWeek())) {
            return false;
        }
        return !time.isBefore(doctor.getStartTime()) && time.isBefore(doctor.getEndTime());
    }

    public List<Doctor> getActiveDoctors() {
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : doctors) {
            if (d.isActive()) {
                result.add(d);
            }
        }
        return result;
    }

    public List<Doctor> getAllDoctors() {
        return new ArrayList<>(doctors);
    }

    public String generateNextId() {
        int max = 100;
        for (Doctor d : doctors) {
            String id = d.getId();
            if (id.startsWith("DOC-")) {
                try {
                    int num = Integer.parseInt(id.substring(4));
                    if (num > max) {
                        max = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "DOC-" + (max + 1);
    }

    private boolean isDuplicateContactOrUsername(String username, String phone, String ignoreId) {
        for (Doctor d : doctors) {
            if (ignoreId != null && d.getId().equalsIgnoreCase(ignoreId)) {
                continue;
            }
            boolean sameUser = d.getUsername().equalsIgnoreCase(username.trim());
            boolean samePhone = d.getPhone().equals(phone.trim());
            if (sameUser || samePhone) {
                return true;
            }
        }
        return false;
    }

    private void resetDepartmentCounts() {
        for (Department dept : departmentManager.getAllDepartments()) {
            dept.setDoctorCount(0);
        }
    }

    private void recalculateDepartmentDoctorCounts() {
        List<Department> allDepartments = departmentManager.getAllDepartments();
        for (Department dept : allDepartments) {
            int count = 0;
            for (Doctor d : doctors) {
                if (d.isActive() && d.getDepartment().getId().equalsIgnoreCase(dept.getId())) {
                    count++;
                }
            }
            dept.setDoctorCount(count);
        }
        departmentManager.syncDoctorCounts(allDepartments);
    }
}