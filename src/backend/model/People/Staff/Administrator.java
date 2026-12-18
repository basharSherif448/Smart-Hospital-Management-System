package backend.model.People.Staff;

import backend.managers.UserManager;
import backend.model.enums.Role;
import backend.managers.DepartmentManager;
import backend.managers.DoctorManager;
import backend.managers.PatientManager;
import backend.model.Department;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public class Administrator extends User {
    private DepartmentManager departmentManager;
    private DoctorManager doctorManager;
    private PatientManager patientManager;
    private UserManager userManager;
    public Administrator(String id, String name, String phone, String email,
                String username, String password){
        super(id,name,phone,email,username,password, Role.ADMIN);
        departmentManager = DepartmentManager.getInstance();
        doctorManager = DoctorManager.getInstance();
        patientManager = PatientManager.getInstance();
        userManager = UserManager.getInstance();
    }
    public boolean addDepartment(String id,String name,String description){
        if(departmentManager.findById(id) == null){
            Department department = new Department(id, name, description);
            departmentManager.addDepartment(department);
            return true;
        }
        return false;
    }
    public boolean updateDepartment(String id,String name,String description){
        Department department = departmentManager.findById(id);
        if(department == null){
            return false;
        }
        department.setName(name);
        department.setDescription(description);
        return true;
    }
    public boolean removeDepartment(String id,String name){
        Department department = departmentManager.findById(id);
        if(department == null){
            return false;
        }
        departmentManager.getAllDepartments().remove(department);
        return true;
    }
    public void addDoctor(String id, String name, String phone, String email, String username, String password, Department department
    , String specialty, List<DayOfWeek> workingDays, LocalTime startTime,LocalTime endTime, int slotDurationMinutes, double consultationFee){
        Doctor doc= new Doctor(id,name,phone,email,username,password,department,specialty,workingDays,startTime,endTime,slotDurationMinutes,consultationFee);
        doctorManager.addDoctor(doc);
    }
    public boolean removeDoctor(String id,String name){
        Doctor doctor = doctorManager.findById(id);
        if(doctor == null){
            return false;
        }
        doctorManager.getAllDoctors().remove(doctor);
        return true;
    }
    public boolean updateDoctor(String id, String name, String phone, String email, String username, String password, Department department
            , String specialty, List<DayOfWeek> workingDays, LocalTime startTime,LocalTime endTime, int slotDurationMinutes, double consultationFee){
        Doctor doctor = doctorManager.findById(id);
        if(doctor == null){
            return false;
        }
        Doctor updated=new Doctor(id,name,phone,email,username,password,department,specialty,workingDays,startTime,endTime,slotDurationMinutes,consultationFee);
        doctorManager.updateDoctor(updated);
        return true;
    }

}
