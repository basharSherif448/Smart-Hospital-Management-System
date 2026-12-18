package backend.model.People;

import backend.util.ValidationHelper;

public abstract class Person {
    private String id;
    private String name;
    private String phone;
    private String email;

    public Person(String id, String name, String phone, String email) {
        setId(id);
        setName(name);
        setPhone(phone);
        setEmail(email);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Person ID cannot be empty.");
        }
        this.id = id.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (!ValidationHelper.isValidName(name)) {
            throw new IllegalArgumentException("Invalid name. Use letters, spaces, dots, apostrophes, or hyphens (2-50 chars).");
        }
        this.name = name.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone == null || phone.trim().isEmpty() || !ValidationHelper.isValidPhone(phone)) {
            throw new IllegalArgumentException("Invalid phone number.");
        }
        this.phone = phone.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email != null && !email.trim().isEmpty() && !ValidationHelper.isValidEmail(email)) {
            throw new IllegalArgumentException("Invalid email address.");
        }
        this.email = (email == null) ? "" : email.trim();
    }

    @Override
    public String toString() {
        return this.getId() + "," + this.getName() + "," + this.getPhone() + "," + this.getEmail();
    }
}