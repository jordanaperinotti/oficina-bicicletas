package models;

import java.time.LocalDateTime;

public class Appointment {

    private Bicycle bicycle;
    private LocalDateTime scheduledAt;
    private String notes;

    public Appointment(Bicycle bicycle, LocalDateTime scheduledAt, String notes) {
        this(bicycle, scheduledAt, notes, true);
    }

    public static Appointment restore(Bicycle bicycle, LocalDateTime scheduledAt, String notes) {
        return new Appointment(bicycle, scheduledAt, notes, false);
    }

    private Appointment(Bicycle bicycle, LocalDateTime scheduledAt, String notes, boolean requiresFutureDate) {
        if (bicycle == null || scheduledAt == null) {
            throw new IllegalArgumentException("Bicicleta e data do agendamento sao obrigatorios.");
        }
        if (requiresFutureDate && scheduledAt.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Agendamento nao pode ser no passado.");
        }
        this.bicycle = bicycle;
        this.scheduledAt = scheduledAt;
        if (notes == null) {
            this.notes = "";
        } else {
            this.notes = notes;
        }
    }

    public boolean isUpcoming(LocalDateTime reference) {
        return !scheduledAt.isBefore(reference);
    }

    public Customer getCustomer() {
        return bicycle.getCustomer();
    }

    public Bicycle getBicycle() {
        return bicycle;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public String getNotes() {
        return notes;
    }
}
