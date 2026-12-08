package models;

public abstract class Person {

    private String name;
    private String phone;

    public Person(String name, String phone) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome e obrigatorio.");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Telefone e obrigatorio.");
        }
        this.name = name;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public abstract String getRole();
}
