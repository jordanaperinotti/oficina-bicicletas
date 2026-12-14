package models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidServiceOrderException;
import exceptions.MechanicUnavailableException;
import interfaces.Calculable;

public class ServiceOrder implements Calculable {

    private int number;
    private String description;
    private Bicycle bicycle;
    private Mechanic mechanic;
    private ServiceStatus status;
    private LocalDate openingDate;
    private LocalDate estimatedDeliveryDate;
    private ArrayList<Service> services;
    private ArrayList<Part> parts;
    private ArrayList<Payment> payments;

    public ServiceOrder(int number, String description, Bicycle bicycle, Mechanic mechanic) {
        if (number <= 0 || description == null || description.isBlank()
                || bicycle == null || mechanic == null) {
            throw new InvalidServiceOrderException("Dados invalidos para criar a ordem de servico.");
        }
        LocalDate today = LocalDate.now();
        this.number = number;
        this.description = description;
        this.bicycle = bicycle;
        this.mechanic = mechanic;
        this.status = ServiceStatus.OPEN;
        this.openingDate = today;
        this.estimatedDeliveryDate = today.plusDays(5);
        initializeCollections();
    }

    public ServiceOrder(int number, String description, Bicycle bicycle, Mechanic mechanic,
            LocalDate openingDate, LocalDate estimatedDeliveryDate, ServiceStatus status) {
        if (number <= 0 || description == null || description.isBlank()
                || bicycle == null || mechanic == null || openingDate == null
                || estimatedDeliveryDate == null || status == null
                || openingDate.isAfter(LocalDate.now())
                || estimatedDeliveryDate.isBefore(openingDate)) {
            throw new InvalidServiceOrderException("Dados invalidos para criar a ordem de servico.");
        }
        this.number = number;
        this.description = description;
        this.bicycle = bicycle;
        this.mechanic = mechanic;
        this.status = status;
        this.openingDate = openingDate;
        this.estimatedDeliveryDate = estimatedDeliveryDate;
        initializeCollections();
    }

    private void initializeCollections() {
        this.services = new ArrayList<>();
        this.parts = new ArrayList<>();
        this.payments = new ArrayList<>();
    }

    public void addService(Service service) {
        if (service == null) {
            throw new IllegalArgumentException("Servico nao pode ser nulo.");
        }
        services.add(service);
    }

    public void addPart(Part part) {
        if (part == null) {
            throw new IllegalArgumentException("Peca nao pode ser nula.");
        }
        parts.add(part);
    }

    public void usePart(PartStock item, int quantity) {
        requireNotCompleted();
        addPart(item.withdraw(quantity));
    }

    public void addPayment(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Pagamento nao pode ser nulo.");
        }
        if (toCents(payment.getAmount()) > toCents(getRemainingBalance())) {
            throw new InvalidServiceOrderException("Pagamento excede o saldo restante de R$ "
                    + String.format("%.2f", getRemainingBalance()) + ".");
        }
        payments.add(payment);
    }

    @Override
    public double calculateTotal() {
        double total = getLaborCost();
        for (Part part : parts) {
            total += part.getUnitPrice() * part.getQuantity();
        }
        return total;
    }

    public double getAmountPaid() {
        double paid = 0;
        for (Payment payment : payments) {
            paid += payment.getAmount();
        }
        return paid;
    }

    public double getRemainingBalance() {
        return toCents(calculateTotal() - getAmountPaid()) / 100.0;
    }

    public int getNumber() {
        return number;
    }

    public String getDescription() {
        return description;
    }

    public Bicycle getBicycle() {
        return bicycle;
    }

    public Mechanic getMechanic() {
        return mechanic;
    }

    public ServiceStatus getStatus() {
        return status;
    }

    public LocalDate getOpeningDate() {
        return openingDate;
    }

    public LocalDate getEstimatedDeliveryDate() {
        return estimatedDeliveryDate;
    }

    public void updateStatus(ServiceStatus status, List<ServiceOrder> allOrders) {
        if (status == null) {
            throw new InvalidServiceOrderException("Status da ordem e obrigatorio.");
        }
        if (this.status == ServiceStatus.COMPLETED && status != ServiceStatus.COMPLETED) {
            throw new InvalidServiceOrderException("Uma ordem finalizada nao pode ser reaberta.");
        }
        if (status == ServiceStatus.COMPLETED && toCents(getRemainingBalance()) > 0) {
            throw new InvalidServiceOrderException("Uma ordem com saldo pendente nao pode ser finalizada.");
        }
        if (!this.status.isActive() && status.isActive() && isMechanicBusy(mechanic, allOrders)) {
            throw new MechanicUnavailableException(
                    "O mecanico " + mechanic.getName() + " ja esta em outra ordem ativa.");
        }
        this.status = status;
    }

    public static boolean isMechanicBusy(Mechanic mechanic, List<ServiceOrder> orders) {
        for (ServiceOrder order : orders) {
            if (order.mechanic == mechanic && order.status.isActive()) {
                return true;
            }
        }
        return false;
    }

    public void updateEstimatedDeliveryDate(LocalDate date) {
        requireNotCompleted();
        if (date == null || date.isBefore(LocalDate.now()) || date.isBefore(openingDate)) {
            throw new InvalidServiceOrderException(
                    "O prazo nao pode ser anterior a data atual nem a abertura da ordem.");
        }
        this.estimatedDeliveryDate = date;
    }

    private void requireNotCompleted() {
        if (status == ServiceStatus.COMPLETED) {
            throw new InvalidServiceOrderException("Uma ordem finalizada nao pode ser alterada.");
        }
    }

    private static long toCents(double amount) {
        return Math.round(amount * 100);
    }

    public double getLaborCost() {
        double laborCost = 0;
        for (Service service : services) {
            laborCost += service.getLaborCost();
        }
        return laborCost;
    }

    public ArrayList<Service> getServices() {
        return new ArrayList<>(services);
    }

    public ArrayList<Part> getParts() {
        return new ArrayList<>(parts);
    }

    public ArrayList<Payment> getPayments() {
        return new ArrayList<>(payments);
    }
}
