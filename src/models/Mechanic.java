package models;

public class Mechanic extends Person {

    private String badge;
    private double salary;

    public Mechanic(String name, String phone, String badge, double salary) {
        super(name, phone);
        if (badge == null || badge.isBlank()) {
            throw new IllegalArgumentException("Matricula do mecanico e obrigatoria.");
        }
        if (!Double.isFinite(salary) || salary < 0) {
            throw new IllegalArgumentException("Salario deve ser finito e nao negativo.");
        }
        this.badge = badge;
        this.salary = salary;
    }

    public String getBadge() {
        return badge;
    }

    public double getSalary() {
        return salary;
    }

    @Override
    public String getRole() {
        return "Mecanico";
    }
}
