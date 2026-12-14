import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import exceptions.InsufficientStockException;
import exceptions.InvalidServiceOrderException;
import exceptions.MechanicUnavailableException;
import interfaces.Calculable;
import models.Appointment;
import models.Bicycle;
import models.Customer;
import models.Mechanic;
import models.PartStock;
import models.Payment;
import models.PaymentMethod;
import models.Service;
import models.ServiceOrder;
import models.ServiceStatus;
import persistence.FileManager;

public class DomainTests {

    private static int failures = 0;

    public static void main(String[] args) throws IOException {
        run("stock withdrawal above balance keeps the quantity", DomainTests::rejectsWithdrawalAboveStock);
        run("part usage adds to labor in the order total", DomainTests::totalsLaborAndParts);
        run("payment above the remaining balance is rejected", DomainTests::rejectsOverpayment);
        run("cent payments settle the order", DomainTests::settlesOrderWithCents);
        run("order with open balance cannot be completed", DomainTests::keepsUnpaidOrderOpen);
        run("completed order cannot be reopened", DomainTests::keepsCompletedOrderClosed);
        run("busy mechanic blocks reactivation", DomainTests::blocksReactivationForBusyMechanic);
        run("calculable items are summed polymorphically", DomainTests::sumsCalculableItems);
        run("new appointment cannot be in the past", DomainTests::rejectsPastAppointment);
        roundTripsThroughCsvFiles();
        if (failures > 0) {
            System.out.println(failures + " test(s) failed.");
            System.exit(1);
        }
        System.out.println("All tests passed.");
    }

    private static void rejectsWithdrawalAboveStock() {
        PartStock item = stockItem(2);
        expect(InsufficientStockException.class, () -> item.withdraw(3));
        check(item.getAvailableQuantity() == 2);
    }

    private static void totalsLaborAndParts() {
        ServiceOrder order = order(1, mechanic(), 40);
        order.usePart(stockItem(2), 1);
        check(order.calculateTotal() == 85);
    }

    private static void rejectsOverpayment() {
        ServiceOrder order = order(1, mechanic(), 40);
        expect(InvalidServiceOrderException.class, () -> order.addPayment(new Payment(41, PaymentMethod.PIX)));
        check(order.getRemainingBalance() == 40);
    }

    private static void settlesOrderWithCents() {
        ServiceOrder order = order(1, mechanic(), 0.30);
        order.addPayment(new Payment(0.10, PaymentMethod.CASH));
        order.addPayment(new Payment(0.20, PaymentMethod.CASH));
        check(order.getRemainingBalance() == 0);
    }

    private static void keepsUnpaidOrderOpen() {
        ServiceOrder order = order(1, mechanic(), 40);
        List<ServiceOrder> orders = List.of(order);
        expect(InvalidServiceOrderException.class, () -> order.updateStatus(ServiceStatus.COMPLETED, orders));
        order.addPayment(new Payment(40, PaymentMethod.PIX));
        order.updateStatus(ServiceStatus.COMPLETED, orders);
        check(order.getStatus() == ServiceStatus.COMPLETED);
    }

    private static void keepsCompletedOrderClosed() {
        ServiceOrder order = order(1, mechanic(), 0);
        List<ServiceOrder> orders = List.of(order);
        order.updateStatus(ServiceStatus.COMPLETED, orders);
        expect(InvalidServiceOrderException.class, () -> order.updateStatus(ServiceStatus.OPEN, orders));
    }

    private static void blocksReactivationForBusyMechanic() {
        Mechanic mechanic = mechanic();
        ServiceOrder waiting = order(1, mechanic, 10);
        List<ServiceOrder> orders = new ArrayList<>(List.of(waiting));
        waiting.updateStatus(ServiceStatus.WAITING_FOR_PICKUP, orders);
        check(!ServiceOrder.isMechanicBusy(mechanic, orders));
        orders.add(order(2, mechanic, 10));
        expect(MechanicUnavailableException.class, () -> waiting.updateStatus(ServiceStatus.IN_PROGRESS, orders));
    }

    private static void sumsCalculableItems() {
        double total = 0;
        for (Calculable item : List.of(order(1, mechanic(), 40), stockItem(2))) {
            total += item.calculateTotal();
        }
        check(total == 130);
    }

    private static void rejectsPastAppointment() {
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        expect(IllegalArgumentException.class, () -> new Appointment(bicycle(), yesterday, ""));
        check(!Appointment.restore(bicycle(), yesterday, "").isUpcoming(LocalDateTime.now()));
    }

    private static void roundTripsThroughCsvFiles() throws IOException {
        Path directory = Files.createTempDirectory("pedal-certo-tests");
        try {
            LocalDateTime tomorrow = LocalDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);
            FileManager saved = new FileManager(directory);
            Bicycle bicycle = bicycle();
            Mechanic mechanic = mechanic();
            ServiceOrder order = new ServiceOrder(1, "Revisao", bicycle, mechanic);
            order.addService(new Service("Revisao", 40));
            order.usePart(stockItem(2), 1);
            order.addPayment(new Payment(25, PaymentMethod.PIX));
            saved.getCustomers().add(bicycle.getCustomer());
            saved.getMechanics().add(mechanic);
            saved.getBicycles().add(bicycle);
            saved.getServiceOrders().add(order);
            saved.getAppointments().add(new Appointment(bicycle, tomorrow, "Freios"));
            saved.saveData();

            FileManager loaded = new FileManager(directory);
            loaded.loadData();
            run("saved order is reloaded with balance", () -> check(loaded.findServiceOrder(1).getRemainingBalance() == 60));
            run("saved appointment is reloaded", () -> check(loaded.getAppointments().size() == 1
                    && loaded.getAppointments().get(0).getScheduledAt().equals(tomorrow)));
        } finally {
            try (Stream<Path> paths = Files.walk(directory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    private static Bicycle bicycle() {
        Customer customer = new Customer("Ana", "(00) 00000-0001", "000.000.000-01", "Rua A");
        return new Bicycle("TEST-001", "Marca", "Modelo", "Azul", 2023, customer);
    }

    private static Mechanic mechanic() {
        return new Mechanic("Diego", "(00) 00000-0011", "M001", 2800);
    }

    private static PartStock stockItem(int quantity) {
        return new PartStock("Pastilha de freio", 45, quantity, null);
    }

    private static ServiceOrder order(int number, Mechanic mechanic, double laborCost) {
        ServiceOrder order = new ServiceOrder(number, "Revisao", bicycle(), mechanic);
        order.addService(new Service("Revisao", laborCost));
        return order;
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            System.out.println("ok   " + name);
        } catch (RuntimeException | AssertionError error) {
            failures++;
            System.out.println("FAIL " + name + ": " + error);
        }
    }

    private static void check(boolean condition) {
        if (!condition) {
            throw new AssertionError("condition is false");
        }
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException error) {
            if (type.isInstance(error)) {
                return;
            }
            throw error;
        }
        throw new AssertionError("expected " + type.getSimpleName());
    }
}
