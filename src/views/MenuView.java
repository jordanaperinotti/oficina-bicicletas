package views;

import java.io.Console;
import java.io.IOException;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import exceptions.BusinessRuleException;
import exceptions.DuplicateRegistrationException;
import exceptions.MechanicUnavailableException;
import interfaces.Calculable;
import models.Appointment;
import models.Bicycle;
import models.Customer;
import models.Mechanic;
import models.Part;
import models.PartStock;
import models.Payment;
import models.PaymentMethod;
import models.Person;
import models.Service;
import models.ServiceOrder;
import models.ServiceStatus;
import models.Supplier;
import persistence.FileManager;

public class MenuView {

    private static Scanner scanner = new Scanner(System.in, consoleCharset());
    private static DateTimeFormatter BRAZILIAN_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.forLanguageTag("pt-BR"))
                    .withResolverStyle(ResolverStyle.STRICT);
    private static DateTimeFormatter HOUR_AND_MINUTE =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static FileManager fileManager;
    private static boolean hasUnsavedChanges;
    private static ArrayList<Customer> customers;
    private static ArrayList<Mechanic> mechanics;
    private static ArrayList<Bicycle> bicycles;
    private static ArrayList<ServiceOrder> serviceOrders;
    private static ArrayList<PartStock> stock;
    private static ArrayList<Appointment> appointments;

    private static Charset consoleCharset() {
        Console console = System.console();
        return console == null ? Charset.defaultCharset() : console.charset();
    }

    public static void start(FileManager manager) {
        fileManager = manager;
        customers = fileManager.getCustomers();
        mechanics = fileManager.getMechanics();
        bicycles = fileManager.getBicycles();
        serviceOrders = fileManager.getServiceOrders();
        stock = fileManager.getStock();
        appointments = fileManager.getAppointments();

        int option;
        do {
            displayMenu();
            option = readInteger("Escolha uma opcao: ");
            try {
                switch (option) {
                    case 1:
                        registerCustomer();
                        break;
                    case 2:
                        registerMechanic();
                        break;
                    case 3:
                        registerBicycle();
                        break;
                    case 4:
                        openServiceOrder();
                        break;
                    case 5:
                        listCustomers();
                        break;
                    case 6:
                        listMechanics();
                        break;
                    case 7:
                        listBicycles();
                        break;
                    case 8:
                        listServiceOrders(serviceOrders);
                        break;
                    case 9:
                        manageStock();
                        break;
                    case 10:
                        manageServiceOrder();
                        break;
                    case 11:
                        displayReports();
                        break;
                    case 12:
                        saveData();
                        break;
                    case 13:
                        manageAppointments();
                        break;
                    case 14:
                        showOrderDetails();
                        break;
                    case 0:
                        if (!saveData() && !confirmExitWithoutSaving()) {
                            option = -1;
                            break;
                        }
                        System.out.println("Sistema encerrado.");
                        break;
                    default:
                        System.out.println("Opcao invalida.");
                }
            } catch (BusinessRuleException error) {
                System.out.println("Operacao nao realizada: " + error.getMessage());
            } catch (IllegalArgumentException error) {
                System.out.println("Operacao nao realizada: " + error.getMessage());
            }
        } while (option != 0);
    }

    private static boolean confirmExitWithoutSaving() {
        return readText("Sair mesmo assim e perder as alteracoes? (s/n): ").equalsIgnoreCase("s");
    }

    private static void displayMenu() {
        System.out.println("\n=== Oficina Pedal Certo ===");
        System.out.println("1. Cadastrar cliente");
        System.out.println("2. Cadastrar mecanico");
        System.out.println("3. Cadastrar bicicleta");
        System.out.println("4. Abrir ordem de servico");
        System.out.println("5. Listar clientes");
        System.out.println("6. Listar mecanicos");
        System.out.println("7. Listar bicicletas");
        System.out.println("8. Listar ordens de servico");
        System.out.println("9. Cadastrar pecas / entrada no estoque");
        System.out.println("10. Atualizar ordem (status, prazo, pecas ou pagamento)");
        System.out.println("11. Buscas e relatorios");
        System.out.println("12. Salvar dados");
        System.out.println("13. Agendamentos");
        System.out.println("14. Detalhes de uma ordem");
        System.out.println("0. Salvar e sair");
    }

    private static void registerCustomer() {
        System.out.println("\n--- Cadastro de cliente ---");
        String cpf = readText("CPF: ");
        Customer existing = fileManager.findCustomerByCpf(cpf);
        if (existing != null) {
            System.out.println("Cliente ja cadastrado; sera utilizado o registro existente: " + existing.getName());
            return;
        }
        customers.add(new Customer(readText("Nome: "), readText("Telefone: "), cpf,
                readText("Endereco: ")));
        if (saveData()) {
            System.out.println("Cliente cadastrado.");
        }
    }

    private static void registerMechanic() {
        System.out.println("\n--- Cadastro de mecanico ---");
        String badge = readText("Matricula: ");
        if (fileManager.findMechanicByBadge(badge) != null) {
            throw new DuplicateRegistrationException("Ja existe um mecanico com essa matricula.");
        }
        mechanics.add(new Mechanic(readText("Nome: "), readText("Telefone: "), badge,
                readNonNegativeDouble("Salario: ")));
        if (saveData()) {
            System.out.println("Mecanico cadastrado.");
        }
    }

    private static void registerBicycle() {
        if (customers.isEmpty()) {
            System.out.println("Cadastre um cliente antes de cadastrar uma bicicleta.");
            return;
        }

        System.out.println("\n--- Cadastro de bicicleta ---");
        String frameNumber = readText("Numero de serie/quadro: ");
        if (fileManager.findBicycleByFrame(frameNumber) != null) {
            throw new DuplicateRegistrationException("Ja existe uma bicicleta com esse numero de quadro.");
        }
        String brand = readText("Marca: ");
        String model = readText("Modelo: ");
        String color = readText("Cor: ");
        int year = readInteger("Ano: ");
        Customer customer = selectCustomer();
        bicycles.add(new Bicycle(frameNumber, brand, model, color, year, customer));
        if (saveData()) {
            System.out.println("Bicicleta cadastrada.");
        }
    }

    private static void openServiceOrder() {
        if (bicycles.isEmpty() || mechanics.isEmpty()) {
            System.out.println("Cadastre ao menos uma bicicleta e um mecanico antes de abrir uma ordem.");
            return;
        }

        System.out.println("\n--- Nova ordem de servico ---");
        String description = readText("Descricao da ordem: ");
        Bicycle bicycle = selectBicycle();
        Mechanic mechanic = assignMechanic(bicycle);
        int orderNumber = 1;
        for (ServiceOrder existingOrder : serviceOrders) {
            if (existingOrder.getNumber() >= orderNumber) {
                orderNumber = existingOrder.getNumber() + 1;
            }
        }
        ServiceOrder order = new ServiceOrder(orderNumber, description, bicycle, mechanic);

        System.out.println("Mecanico atribuido: " + mechanic.getName()
                + " | Prazo previsto: " + formatDate(order.getEstimatedDeliveryDate()));
        System.out.println("Adicione os servicos (descricao vazia para encerrar).");
        while (true) {
            String serviceDescription = readText("Descricao do servico: ");
            if (serviceDescription.isEmpty()) {
                if (order.getServices().isEmpty()) {
                    System.out.println("Informe ao menos um servico.");
                    continue;
                }
                break;
            }
            double laborCost = readNonNegativeDouble("Valor da mao de obra: ");
            order.addService(new Service(serviceDescription, laborCost));
        }

        serviceOrders.add(order);
        bicycle.getServiceHistory().addServiceOrder(order);
        if (saveData()) {
            System.out.println("Ordem de servico " + orderNumber + " aberta.");
        }
    }

    private static Mechanic assignMechanic(Bicycle bicycle) {
        Mechanic previousMechanic = bicycle.getServiceHistory().getLastMechanic();
        if (previousMechanic != null && isMechanicAvailable(previousMechanic)) {
            return previousMechanic;
        }
        for (Mechanic mechanic : mechanics) {
            if (isMechanicAvailable(mechanic)) {
                return mechanic;
            }
        }
        throw new MechanicUnavailableException("Nao ha mecanico livre para receber esta ordem.");
    }

    private static boolean isMechanicAvailable(Mechanic mechanic) {
        return !ServiceOrder.isMechanicBusy(mechanic, serviceOrders);
    }

    private static void manageStock() {
        System.out.println("\n--- Cadastro / entrada de pecas ---");
        String description = readText("Descricao da peca: ");
        PartStock item = fileManager.findStockItem(description);
        if (item == null) {
            double price = readNonNegativeDouble("Preco unitario: ");
            int quantity = readPositiveInteger("Quantidade inicial: ");
            String supplierName = readText("Fornecedor (vazio se nao informado): ");
            Supplier supplier = supplierName.isEmpty() ? null
                    : new Supplier(supplierName, readText("CNPJ: "), readText("Telefone: "),
                            readText("E-mail: "));
            stock.add(new PartStock(description, price, quantity, supplier));
        } else {
            System.out.println("Estoque atual: " + item.getAvailableQuantity());
            item.addStock(readPositiveInteger("Quantidade de entrada: "));
        }
        if (saveData()) {
            System.out.println("Estoque atualizado.");
        }
    }

    private static void manageAppointments() {
        System.out.println("\n--- Agendamentos ---");
        System.out.println("1. Agendar atendimento");
        System.out.println("2. Listar proximos agendamentos");
        int option = readInteger("Escolha uma opcao: ");
        switch (option) {
            case 1:
                scheduleAppointment();
                break;
            case 2:
                listUpcomingAppointments();
                break;
            default:
                System.out.println("Opcao invalida.");
        }
    }

    private static void scheduleAppointment() {
        if (bicycles.isEmpty()) {
            System.out.println("Cadastre uma bicicleta antes de agendar.");
            return;
        }
        Bicycle bicycle = selectBicycle();
        LocalDate date = readDate("Data (dd/mm/aaaa): ", LocalDate.now());
        LocalDateTime scheduledAt = readFutureDateTime(date);
        for (Appointment existing : appointments) {
            if (existing.getBicycle() == bicycle && existing.getScheduledAt().equals(scheduledAt)) {
                throw new DuplicateRegistrationException("Essa bicicleta ja esta agendada nesse horario.");
            }
        }
        appointments.add(new Appointment(bicycle, scheduledAt, readText("Observacoes: ")));
        if (saveData()) {
            System.out.println("Agendamento registrado.");
        }
    }

    private static void listUpcomingAppointments() {
        LocalDateTime now = LocalDateTime.now();
        List<Appointment> upcoming = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.isUpcoming(now)) {
                upcoming.add(appointment);
            }
        }
        for (int i = 0; i < upcoming.size() - 1; i++) {
            for (int j = i + 1; j < upcoming.size(); j++) {
                Appointment first = upcoming.get(i);
                Appointment second = upcoming.get(j);
                if (second.getScheduledAt().isBefore(first.getScheduledAt())) {
                    upcoming.set(i, second);
                    upcoming.set(j, first);
                }
            }
        }
        System.out.println("\n--- Proximos agendamentos (" + upcoming.size() + ") ---");
        if (upcoming.isEmpty()) {
            System.out.println("Nenhum agendamento futuro.");
            return;
        }
        for (Appointment appointment : upcoming) {
            System.out.println(formatDate(appointment.getScheduledAt().toLocalDate()) + " "
                    + appointment.getScheduledAt().toLocalTime().format(HOUR_AND_MINUTE)
                    + " | " + appointment.getCustomer().getName()
                    + " | " + appointment.getBicycle().getBrand() + " " + appointment.getBicycle().getModel()
                    + " | " + appointment.getNotes());
        }
    }

    private static LocalDateTime readFutureDateTime(LocalDate date) {
        while (true) {
            LocalDateTime dateTime = LocalDateTime.of(date, readTime("Horario (hh:mm): "));
            if (!dateTime.isBefore(LocalDateTime.now())) {
                return dateTime;
            }
            System.out.println("Esse horario ja passou.");
        }
    }

    private static LocalTime readTime(String message) {
        while (true) {
            try {
                return LocalTime.parse(readText(message), HOUR_AND_MINUTE);
            } catch (java.time.format.DateTimeParseException error) {
                System.out.println("Horario invalido. Use o formato hh:mm.");
            }
        }
    }

    private static void manageServiceOrder() {
        if (serviceOrders.isEmpty()) {
            System.out.println("Nao ha ordens de servico.");
            return;
        }
        listServiceOrders(serviceOrders);
        ServiceOrder order = fileManager.findServiceOrder(readInteger("Numero da OS: "));
        if (order == null) {
            System.out.println("Ordem nao encontrada.");
            return;
        }
        System.out.println("1. Atualizar status");
        System.out.println("2. Alterar prazo");
        System.out.println("3. Utilizar peca do estoque");
        System.out.println("4. Registrar pagamento");
        int option = readInteger("Escolha uma opcao: ");
        String changeSummary;
        switch (option) {
            case 1:
                ServiceStatus previousStatus = order.getStatus();
                ServiceStatus[] statuses = ServiceStatus.values();
                for (int i = 0; i < statuses.length; i++) {
                    System.out.println((i + 1) + ". " + statuses[i]);
                }
                order.updateStatus(statuses[readIndex("Novo status: ", statuses.length)], serviceOrders);
                changeSummary = "status alterado de " + previousStatus + " para " + order.getStatus();
                break;
            case 2:
                LocalDate previousDeadline = order.getEstimatedDeliveryDate();
                LocalDate deadline = readDate("Novo prazo (dd/mm/aaaa): ", LocalDate.now());
                order.updateEstimatedDeliveryDate(deadline);
                changeSummary = "prazo alterado de " + formatDate(previousDeadline) + " para " + formatDate(deadline);
                break;
            case 3:
                if (stock.isEmpty()) {
                    System.out.println("Cadastre pecas no estoque primeiro.");
                    return;
                }
                listStock();
                PartStock selectedPart = stock.get(readIndex("Peca na lista: ", stock.size()));
                if (!selectedPart.hasAvailable(1)) {
                    System.out.println("Peca sem estoque.");
                    return;
                }
                int usedQuantity = readPositiveInteger("Quantidade utilizada: ");
                order.usePart(selectedPart, usedQuantity);
                changeSummary = "peca adicionada (" + usedQuantity + " x " + selectedPart.getDescription() + ")";
                break;
            case 4:
                System.out.println("Saldo: R$ " + String.format("%.2f", order.getRemainingBalance()));
                PaymentMethod[] methods = PaymentMethod.values();
                for (int i = 0; i < methods.length; i++) {
                    System.out.println((i + 1) + ". " + methods[i]);
                }
                PaymentMethod method = methods[readIndex("Forma de pagamento: ", methods.length)];
                Payment payment = new Payment(readNonNegativeDouble("Valor: "), method);
                order.addPayment(payment);
                changeSummary = "pagamento registrado (" + formatMoney(payment.getAmount()) + " em " + method + ")";
                break;
            default:
                System.out.println("Opcao invalida.");
                return;
        }
        if (saveData()) {
            System.out.println("Ordem atualizada: " + changeSummary + ".");
            printOrderDetails(order);
        }
    }

    private static void displayReports() {
        System.out.println("\n--- Buscas e relatorios ---");
        System.out.println("1. Historico de ordens por CPF do cliente");
        System.out.println("2. Ordens por status");
        System.out.println("3. Ordens em atraso");
        System.out.println("4. Prazos nos proximos 3 dias");
        System.out.println("5. Pecas com estoque baixo (ate 2 unidades)");
        System.out.println("6. Ordens aguardando retirada");
        System.out.println("7. Saldo pendente das ordens");
        System.out.println("8. Resumo financeiro (ordens e estoque separados)");
        System.out.println("9. Pessoas cadastradas (clientes e mecanicos)");
        int option = readInteger("Escolha uma consulta: ");
        switch (option) {
            case 1:
                showCustomerHistory(readText("CPF do cliente: "));
                break;
            case 2:
                ServiceStatus[] statuses = ServiceStatus.values();
                for (int i = 0; i < statuses.length; i++) {
                    System.out.println((i + 1) + ". " + statuses[i]);
                }
                listServiceOrders(filterByStatus(statuses[readIndex("Status: ", statuses.length)]));
                break;
            case 3:
                listServiceOrders(getOverdueOrders());
                break;
            case 4:
                listServiceOrders(getOrdersDueSoon());
                break;
            case 5:
                listLowStock();
                break;
            case 6:
                listServiceOrders(filterByStatus(ServiceStatus.WAITING_FOR_PICKUP));
                break;
            case 7:
                listOutstandingBalances();
                break;
            case 8:
                showCalculableSummary();
                break;
            case 9:
                listPeople();
                break;
            default:
                System.out.println("Consulta invalida.");
        }
    }

    private static void showCustomerHistory(String cpf) {
        Customer customer = fileManager.findCustomerByCpf(cpf);
        if (customer == null) {
            System.out.println("Cliente nao encontrado.");
            return;
        }
        System.out.println("Historico de " + customer.getName() + ":");
        ArrayList<ServiceOrder> history = new ArrayList<>();
        for (Bicycle bicycle : bicycles) {
            if (bicycle.getCustomer() == customer) {
                history.addAll(bicycle.getServiceHistory().getServiceOrders());
            }
        }
        for (int i = 0; i < history.size() - 1; i++) {
            for (int j = i + 1; j < history.size(); j++) {
                ServiceOrder first = history.get(i);
                ServiceOrder second = history.get(j);
                if (second.getOpeningDate().isAfter(first.getOpeningDate())) {
                    history.set(i, second);
                    history.set(j, first);
                }
            }
        }
        listServiceOrders(history);
    }

    private static ArrayList<ServiceOrder> filterByStatus(ServiceStatus status) {
        ArrayList<ServiceOrder> result = new ArrayList<>();
        for (ServiceOrder order : serviceOrders) {
            if (order.getStatus() == status) {
                result.add(order);
            }
        }
        return result;
    }

    private static ArrayList<ServiceOrder> getOverdueOrders() {
        ArrayList<ServiceOrder> result = new ArrayList<>();
        for (ServiceOrder order : serviceOrders) {
            if (order.getStatus().isActive()
                    && order.getEstimatedDeliveryDate().isBefore(LocalDate.now())) {
                result.add(order);
            }
        }
        return result;
    }

    private static ArrayList<ServiceOrder> getOrdersDueSoon() {
        ArrayList<ServiceOrder> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        LocalDate limitDate = today.plusDays(3);
        for (ServiceOrder order : serviceOrders) {
            if (!order.getStatus().isActive()) {
                continue;
            }
            LocalDate deliveryDate = order.getEstimatedDeliveryDate();
            if (!deliveryDate.isBefore(today)
                    && !deliveryDate.isAfter(limitDate)) {
                result.add(order);
            }
        }
        return result;
    }

    private static void listLowStock() {
        boolean found = false;
        for (PartStock item : stock) {
            if (item.getAvailableQuantity() <= 2) {
                System.out.println(item.getDescription() + " | disponivel: "
                        + item.getAvailableQuantity());
                printSupplierContact(item.getSupplier());
                found = true;
            }
        }
        if (!found) {
            System.out.println("Nao ha pecas com estoque baixo.");
        }
    }

    private static void printSupplierContact(Supplier supplier) {
        if (supplier == null) {
            System.out.println("   Fornecedor nao informado.");
            return;
        }
        System.out.println("   Fornecedor: " + supplier.getName() + " | CNPJ: " + supplier.getCnpj()
                + " | Telefone: " + supplier.getPhone() + " | E-mail: " + supplier.getEmail());
    }

    private static void listPeople() {
        List<Person> people = new ArrayList<>(customers);
        people.addAll(mechanics);
        for (int i = 0; i < people.size() - 1; i++) {
            for (int j = i + 1; j < people.size(); j++) {
                Person first = people.get(i);
                Person second = people.get(j);
                if (second.getName().compareToIgnoreCase(first.getName()) < 0) {
                    people.set(i, second);
                    people.set(j, first);
                }
            }
        }
        System.out.println("\n--- Pessoas cadastradas ---");
        if (people.isEmpty()) {
            System.out.println("Nenhuma pessoa cadastrada.");
            return;
        }
        for (Person person : people) {
            System.out.println(person.getRole() + " | " + person.getName() + " | Telefone: " + person.getPhone());
        }
    }

    private static void showOrderDetails() {
        if (serviceOrders.isEmpty()) {
            System.out.println("Nao ha ordens de servico.");
            return;
        }
        listServiceOrders(serviceOrders);
        ServiceOrder order = fileManager.findServiceOrder(readInteger("Numero da OS: "));
        if (order == null) {
            System.out.println("Ordem nao encontrada.");
            return;
        }
        printOrderDetails(order);
    }

    private static void printOrderDetails(ServiceOrder order) {
        System.out.println("\n--- OS " + order.getNumber() + " | " + order.getStatus() + " ---");
        System.out.println("Descricao: " + order.getDescription());
        System.out.println("Aberta em: " + formatDate(order.getOpeningDate())
                + " | Prazo: " + formatDate(order.getEstimatedDeliveryDate()));
        System.out.println("Servicos:");
        for (Service service : order.getServices()) {
            System.out.println("   " + service.getDescription() + " | "
                    + formatMoney(service.getLaborCost()));
        }
        System.out.println("Pecas:");
        if (order.getParts().isEmpty()) {
            System.out.println("   Nenhuma peca utilizada.");
        }
        for (Part part : order.getParts()) {
            System.out.println("   " + part.getQuantity() + " x " + part.getDescription() + " | "
                    + formatMoney(part.getUnitPrice()) + " cada | "
                    + formatMoney(part.getUnitPrice() * part.getQuantity()));
        }
        System.out.println("Pagamentos:");
        if (order.getPayments().isEmpty()) {
            System.out.println("   Nenhum pagamento registrado.");
        }
        for (Payment payment : order.getPayments()) {
            System.out.println("   " + formatDate(payment.getPaymentDate()) + " | " + payment.getMethod()
                    + " | " + formatMoney(payment.getAmount()));
        }
        System.out.println("Total: " + formatMoney(order.calculateTotal())
                + " | Pago: " + formatMoney(order.getAmountPaid())
                + " | Saldo: " + formatMoney(order.getRemainingBalance()));
    }

    private static String formatMoney(double amount) {
        return "R$ " + String.format("%.2f", amount);
    }

    private static void listOutstandingBalances() {
        boolean found = false;
        for (ServiceOrder order : serviceOrders) {
            if (order.getRemainingBalance() > 0) {
                System.out.println("OS " + order.getNumber() + " | cliente: "
                        + order.getBicycle().getCustomer().getName() + " | saldo: R$ "
                        + String.format("%.2f", order.getRemainingBalance()));
                found = true;
            }
        }
        if (!found) {
            System.out.println("Nao ha saldos pendentes.");
        }
    }

    private static void showCalculableSummary() {
        System.out.println("Total das ordens de servico: R$ " + String.format("%.2f", sumTotals(serviceOrders)));
        System.out.println("Valor parado em estoque: R$ " + String.format("%.2f", sumTotals(stock)));
    }

    private static double sumTotals(List<? extends Calculable> items) {
        double total = 0;
        for (Calculable item : items) {
            total += item.calculateTotal();
        }
        return total;
    }

    private static Customer selectCustomer() {
        listCustomers();
        return customers.get(readIndex("Numero do cliente: ", customers.size()));
    }

    private static Bicycle selectBicycle() {
        listBicycles();
        return bicycles.get(readIndex("Numero da bicicleta: ", bicycles.size()));
    }

    private static void listCustomers() {
        System.out.println("\n--- Clientes ---");
        if (customers.isEmpty()) {
            System.out.println("Nenhum cliente cadastrado.");
            return;
        }
        for (int i = 0; i < customers.size(); i++) {
            Customer customer = customers.get(i);
            System.out.println((i + 1) + ". " + customer.getName() + " | CPF: " + customer.getCpf()
                    + " | Telefone: " + customer.getPhone() + " | Endereco: " + customer.getAddress());
        }
    }

    private static void listMechanics() {
        System.out.println("\n--- Mecanicos ---");
        if (mechanics.isEmpty()) {
            System.out.println("Nenhum mecanico cadastrado.");
            return;
        }
        for (int i = 0; i < mechanics.size(); i++) {
            Mechanic mechanic = mechanics.get(i);
            System.out.println((i + 1) + ". " + mechanic.getName() + " | Matricula: " + mechanic.getBadge()
                    + " | Salario: " + formatMoney(mechanic.getSalary())
                    + " | " + (isMechanicAvailable(mechanic) ? "Livre" : "Ocupado"));
        }
    }

    private static void listBicycles() {
        System.out.println("\n--- Bicicletas ---");
        if (bicycles.isEmpty()) {
            System.out.println("Nenhuma bicicleta cadastrada.");
            return;
        }
        for (int i = 0; i < bicycles.size(); i++) {
            Bicycle bicycle = bicycles.get(i);
            String color = bicycle.getColor();
            if (color.isBlank()) {
                color = "nao informada";
            }
            System.out.println((i + 1) + ". " + bicycle.getBrand() + " " + bicycle.getModel()
                    + " (" + bicycle.getYear() + ") | Cor: " + color + " | Quadro: " + bicycle.getFrameNumber()
                    + " | Cliente: " + bicycle.getCustomer().getName());
        }
    }

    private static void listServiceOrders(ArrayList<ServiceOrder> orders) {
        System.out.println("\n--- Ordens de servico (" + orders.size() + ") ---");
        if (orders.isEmpty()) {
            System.out.println("Nenhuma ordem encontrada.");
            return;
        }
        for (ServiceOrder order : orders) {
            System.out.println("OS " + order.getNumber() + " | " + order.getStatus()
                    + " | Bicicleta: " + order.getBicycle().getBrand() + " "
                    + order.getBicycle().getModel() + " | Cliente: "
                    + order.getBicycle().getCustomer().getName()
                    + " | Mecanico: " + order.getMechanic().getName()
                    + " | Prazo: " + formatDate(order.getEstimatedDeliveryDate())
                    + " | Total: R$ " + String.format("%.2f", order.calculateTotal()));
        }
    }

    private static void listStock() {
        System.out.println("\n--- Estoque ---");
        for (int i = 0; i < stock.size(); i++) {
            PartStock item = stock.get(i);
            System.out.println((i + 1) + ". " + item.getDescription() + " | R$ "
                    + String.format("%.2f", item.getUnitPrice()) + " | quantidade: "
                    + item.getAvailableQuantity());
        }
    }

    private static boolean saveData() {
        try {
            fileManager.saveData();
            hasUnsavedChanges = false;
            return true;
        } catch (IOException error) {
            hasUnsavedChanges = true;
            System.out.println("ERRO: os dados NAO foram salvos (" + error.getMessage()
                    + "). Use a opcao 12 para tentar de novo.");
            return false;
        }
    }

    private static String readText(String message) {
        while (true) {
            System.out.print(message);
            if (!scanner.hasNextLine()) {
                if (hasUnsavedChanges) {
                    System.out.println("\nEntrada encerrada. ATENCAO: ha alteracoes que NAO foram salvas.");
                    System.exit(1);
                } else {
                    System.out.println("\nEntrada encerrada. Sistema finalizado.");
                    System.exit(0);
                }
            }
            String input = scanner.nextLine().trim();
            if (input.contains(";")) {
                System.out.println("Use outro caractere: o ponto e virgula separa as colunas do CSV.");
                continue;
            }
            return input;
        }
    }

    private static int readInteger(String message) {
        while (true) {
            String input = readText(message);
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException error) {
                System.out.println("Digite um numero inteiro valido.");
            }
        }
    }

    private static int readPositiveInteger(String message) {
        while (true) {
            int value = readInteger(message);
            if (value > 0) {
                return value;
            }
            System.out.println("O valor deve ser positivo.");
        }
    }

    private static double readDouble(String message) {
        while (true) {
            String input = readText(message).replace(',', '.');
            try {
                double value = Double.parseDouble(input);
                if (Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException error) {
                System.out.println("Digite um valor numerico valido.");
                continue;
            }
            System.out.println("Digite um valor numerico finito.");
        }
    }

    private static double readNonNegativeDouble(String message) {
        while (true) {
            double value = readDouble(message);
            if (value >= 0) {
                return value;
            }
            System.out.println("O valor nao pode ser negativo.");
        }
    }

    private static LocalDate readDate(String message, LocalDate earliestDate) {
        while (true) {
            String input = readText(message);
            try {
                LocalDate date = LocalDate.parse(input, BRAZILIAN_DATE);
                if (date.isBefore(earliestDate)) {
                    System.out.println("A data nao pode ser anterior a "
                            + formatDate(earliestDate) + ".");
                    continue;
                }
                return date;
            } catch (java.time.format.DateTimeParseException error) {
                System.out.println("Data invalida. Informe uma data existente no formato dd/mm/aaaa.");
            }
        }
    }

    private static String formatDate(LocalDate date) {
        return date.format(BRAZILIAN_DATE);
    }

    private static int readIndex(String message, int count) {
        while (true) {
            int number = readInteger(message);
            if (number >= 1 && number <= count) {
                return number - 1;
            }
            System.out.println("Escolha um numero entre 1 e " + count + ".");
        }
    }
}
