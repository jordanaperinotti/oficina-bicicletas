package persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import exceptions.BusinessRuleException;
import models.Appointment;
import models.Bicycle;
import models.Customer;
import models.Mechanic;
import models.Part;
import models.PartStock;
import models.Payment;
import models.PaymentMethod;
import models.Service;
import models.ServiceOrder;
import models.ServiceStatus;
import models.Supplier;

public class FileManager {

    private static final String[] REQUIRED_FILES = {
            "customers.csv", "mechanics.csv", "bicycles.csv", "stock.csv",
            "orders.csv", "services.csv", "parts.csv"
    };
    private static final String PAYMENTS_FILE = "payments.csv";
    private static final String APPOINTMENTS_FILE = "appointments.csv";
    private static final String TEMPORARY_SUFFIX = ".tmp";
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final Path dataDirectory;
    private boolean hasRejectedData;
    private ArrayList<Customer> customers = new ArrayList<>();
    private ArrayList<Mechanic> mechanics = new ArrayList<>();
    private ArrayList<Bicycle> bicycles = new ArrayList<>();
    private ArrayList<ServiceOrder> serviceOrders = new ArrayList<>();
    private ArrayList<PartStock> stock = new ArrayList<>();
    private ArrayList<Appointment> appointments = new ArrayList<>();

    public FileManager() {
        this(Path.of("data"));
    }

    public FileManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public void loadData() throws IOException {
        validateDataFiles();
        loadCustomers();
        loadMechanics();
        loadBicycles();
        loadStock();
        loadServiceOrders();
        loadServices();
        loadParts();
        loadPayments();
        loadAppointments();
        warnCompletedOrdersWithBalance();
        if (hasRejectedData) {
            backUpDataFiles();
        }
    }

    public void saveData() throws IOException {
        Files.createDirectories(dataDirectory);
        ArrayList<String> fileNames = new ArrayList<>();

        ArrayList<String> lines = new ArrayList<>();
        lines.add("cpf;name;phone;address");
        for (Customer customer : customers) {
            lines.add(String.join(";", customer.getCpf(), customer.getName(),
                    customer.getPhone(), customer.getAddress()));
        }
        writeTemporaryFile(fileNames, "customers.csv", lines);

        lines = new ArrayList<>();
        lines.add("badge;name;phone;salary");
        for (Mechanic mechanic : mechanics) {
            lines.add(String.join(";", mechanic.getBadge(), mechanic.getName(),
                    mechanic.getPhone(), Double.toString(mechanic.getSalary())));
        }
        writeTemporaryFile(fileNames, "mechanics.csv", lines);

        lines = new ArrayList<>();
        lines.add("frame_number;brand;model;color;year;customer_cpf");
        for (Bicycle bicycle : bicycles) {
            lines.add(String.join(";", bicycle.getFrameNumber(), bicycle.getBrand(),
                    bicycle.getModel(), bicycle.getColor(), Integer.toString(bicycle.getYear()),
                    bicycle.getCustomer().getCpf()));
        }
        writeTemporaryFile(fileNames, "bicycles.csv", lines);

        lines = new ArrayList<>();
        lines.add("description;price;quantity;supplier_name;cnpj;phone;email");
        for (PartStock item : stock) {
            Supplier supplier = item.getSupplier();
            lines.add(String.join(";", item.getDescription(), Double.toString(item.getUnitPrice()),
                    Integer.toString(item.getAvailableQuantity()),
                    supplier == null ? "" : supplier.getName(),
                    supplier == null ? "" : supplier.getCnpj(),
                    supplier == null ? "" : supplier.getPhone(),
                    supplier == null ? "" : supplier.getEmail()));
        }
        writeTemporaryFile(fileNames, "stock.csv", lines);

        lines = new ArrayList<>();
        lines.add("number;description;status;frame_number;badge;opening_date;due_date");
        for (ServiceOrder order : serviceOrders) {
            lines.add(String.join(";", Integer.toString(order.getNumber()), order.getDescription(),
                    order.getStatus().name(), order.getBicycle().getFrameNumber(),
                    order.getMechanic().getBadge(), order.getOpeningDate().toString(),
                    order.getEstimatedDeliveryDate().toString()));
        }
        writeTemporaryFile(fileNames, "orders.csv", lines);

        lines = new ArrayList<>();
        lines.add("order_number;description;labor_cost");
        for (ServiceOrder order : serviceOrders) {
            for (Service service : order.getServices()) {
                lines.add(String.join(";", Integer.toString(order.getNumber()),
                        service.getDescription(), Double.toString(service.getLaborCost())));
            }
        }
        writeTemporaryFile(fileNames, "services.csv", lines);

        lines = new ArrayList<>();
        lines.add("order_number;description;price;quantity");
        for (ServiceOrder order : serviceOrders) {
            for (Part part : order.getParts()) {
                lines.add(String.join(";", Integer.toString(order.getNumber()),
                        part.getDescription(), Double.toString(part.getUnitPrice()),
                        Integer.toString(part.getQuantity())));
            }
        }
        writeTemporaryFile(fileNames, "parts.csv", lines);

        lines = new ArrayList<>();
        lines.add("order_number;amount;method;payment_date");
        for (ServiceOrder order : serviceOrders) {
            for (Payment payment : order.getPayments()) {
                lines.add(String.join(";", Integer.toString(order.getNumber()),
                        Double.toString(payment.getAmount()), payment.getMethod().name(),
                        payment.getPaymentDate().toString()));
            }
        }
        writeTemporaryFile(fileNames, PAYMENTS_FILE, lines);

        lines = new ArrayList<>();
        lines.add("frame_number;scheduled_at;notes");
        for (Appointment appointment : appointments) {
            lines.add(String.join(";", appointment.getBicycle().getFrameNumber(),
                    appointment.getScheduledAt().toString(), appointment.getNotes()));
        }
        writeTemporaryFile(fileNames, APPOINTMENTS_FILE, lines);

        for (String fileName : fileNames) {
            Files.move(dataDirectory.resolve(fileName + TEMPORARY_SUFFIX), dataDirectory.resolve(fileName),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }
    }

    private void writeTemporaryFile(List<String> fileNames, String fileName, List<String> lines)
            throws IOException {
        Files.write(dataDirectory.resolve(fileName + TEMPORARY_SUFFIX), lines, StandardCharsets.UTF_8);
        fileNames.add(fileName);
    }

    private void backUpDataFiles() throws IOException {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
        Path backupDirectory = Files.createDirectories(dataDirectory.resolve("backup-" + timestamp));
        ArrayList<String> fileNames = new ArrayList<>(List.of(REQUIRED_FILES));
        fileNames.add(PAYMENTS_FILE);
        fileNames.add(APPOINTMENTS_FILE);
        for (String fileName : fileNames) {
            Path source = dataDirectory.resolve(fileName);
            if (Files.exists(source)) {
                Files.copy(source, backupDirectory.resolve(fileName));
            }
        }
        System.out.println("Aviso: ha dados ignorados. Copia dos arquivos originais em " + backupDirectory + ".");
    }

    public ArrayList<Customer> getCustomers() {
        return customers;
    }

    public ArrayList<Mechanic> getMechanics() {
        return mechanics;
    }

    public ArrayList<Bicycle> getBicycles() {
        return bicycles;
    }

    public ArrayList<ServiceOrder> getServiceOrders() {
        return serviceOrders;
    }

    public ArrayList<Appointment> getAppointments() {
        return appointments;
    }

    public ArrayList<PartStock> getStock() {
        return stock;
    }

    private void validateDataFiles() throws IOException {
        boolean hasFiles = false;
        for (String fileName : REQUIRED_FILES) {
            if (Files.exists(dataDirectory.resolve(fileName))) {
                hasFiles = true;
                break;
            }
        }
        if (!hasFiles) {
            return;
        }
        for (String fileName : REQUIRED_FILES) {
            if (!Files.exists(dataDirectory.resolve(fileName))) {
                throw new IOException("Arquivo " + fileName + " ausente na pasta data.");
            }
        }
    }

    private void loadCustomers() throws IOException {
        ArrayList<String> lines = readCsvFile("customers.csv", "cpf;name;phone;address");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "customers.csv", i + 1, 4);
            if (fields == null) {
                continue;
            }
            try {
                if (findCustomerByCpf(fields[0]) != null) {
                    warnInvalidLine("customers.csv", i + 1, "CPF duplicado");
                    continue;
                }
                customers.add(new Customer(fields[1], fields[2], fields[0], fields[3]));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("customers.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadMechanics() throws IOException {
        ArrayList<String> lines = readCsvFile("mechanics.csv", "badge;name;phone;salary");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "mechanics.csv", i + 1, 4);
            if (fields == null) {
                continue;
            }
            try {
                if (findMechanicByBadge(fields[0]) != null) {
                    warnInvalidLine("mechanics.csv", i + 1, "matricula duplicada");
                    continue;
                }
                mechanics.add(new Mechanic(fields[1], fields[2], fields[0],
                        Double.parseDouble(fields[3])));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("mechanics.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadBicycles() throws IOException {
        ArrayList<String> lines = readCsvFile("bicycles.csv",
                "frame_number;brand;model;color;year;customer_cpf");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "bicycles.csv", i + 1, 6);
            if (fields == null) {
                continue;
            }
            try {
                Customer customer = findCustomerByCpf(fields[5]);
                if (customer == null) {
                    warnInvalidLine("bicycles.csv", i + 1, "cliente referenciado nao encontrado");
                    continue;
                }
                if (findBicycleByFrame(fields[0]) != null) {
                    warnInvalidLine("bicycles.csv", i + 1, "numero do quadro duplicado");
                    continue;
                }
                bicycles.add(new Bicycle(fields[0], fields[1], fields[2], fields[3],
                        Integer.parseInt(fields[4]), customer));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("bicycles.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadStock() throws IOException {
        ArrayList<String> lines = readCsvFile("stock.csv",
                "description;price;quantity;supplier_name;cnpj;phone;email");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "stock.csv", i + 1, 7);
            if (fields == null) {
                continue;
            }
            try {
                if (findStockItem(fields[0]) != null) {
                    warnInvalidLine("stock.csv", i + 1, "descricao de peca duplicada");
                    continue;
                }
                Supplier supplier = null;
                if (!fields[3].isBlank()) {
                    supplier = new Supplier(fields[3], fields[4], fields[5], fields[6]);
                } else if (!fields[4].isBlank() || !fields[5].isBlank() || !fields[6].isBlank()) {
                    warnInvalidLine("stock.csv", i + 1, "dados de fornecedor sem nome");
                    continue;
                }
                stock.add(new PartStock(fields[0], Double.parseDouble(fields[1]),
                        Integer.parseInt(fields[2]), supplier));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("stock.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadServiceOrders() throws IOException {
        ArrayList<String> lines = readCsvFile("orders.csv",
                "number;description;status;frame_number;badge;opening_date;due_date");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "orders.csv", i + 1, 7);
            if (fields == null) {
                continue;
            }
            try {
                int number = Integer.parseInt(fields[0]);
                if (findServiceOrder(number) != null) {
                    warnInvalidLine("orders.csv", i + 1, "numero de ordem duplicado");
                    continue;
                }
                Bicycle bicycle = findBicycleByFrame(fields[3]);
                Mechanic mechanic = findMechanicByBadge(fields[4]);
                if (bicycle == null || mechanic == null) {
                    warnInvalidLine("orders.csv", i + 1,
                            "bicicleta ou mecanico referenciado nao encontrado");
                    continue;
                }
                LocalDate openingDate = LocalDate.parse(fields[5]);
                LocalDate deadline = LocalDate.parse(fields[6]);
                ServiceOrder order = new ServiceOrder(number, fields[1], bicycle, mechanic,
                        openingDate, deadline, ServiceStatus.valueOf(fields[2]));
                serviceOrders.add(order);
                bicycle.getServiceHistory().addServiceOrder(order);
            } catch (java.time.format.DateTimeParseException error) {
                warnInvalidLine("orders.csv", i + 1, "data invalida no formato AAAA-MM-DD");
            } catch (BusinessRuleException | IllegalArgumentException error) {
                warnInvalidLine("orders.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadServices() throws IOException {
        ArrayList<String> lines = readCsvFile("services.csv", "order_number;description;labor_cost");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "services.csv", i + 1, 3);
            if (fields == null) {
                continue;
            }
            try {
                ServiceOrder order = findServiceOrder(Integer.parseInt(fields[0]));
                if (order == null) {
                    warnInvalidLine("services.csv", i + 1, "ordem referenciada nao encontrada");
                    continue;
                }
                order.addService(new Service(fields[1], Double.parseDouble(fields[2])));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("services.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadParts() throws IOException {
        ArrayList<String> lines = readCsvFile("parts.csv", "order_number;description;price;quantity");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), "parts.csv", i + 1, 4);
            if (fields == null) {
                continue;
            }
            try {
                ServiceOrder order = findServiceOrder(Integer.parseInt(fields[0]));
                if (order == null) {
                    warnInvalidLine("parts.csv", i + 1, "ordem referenciada nao encontrada");
                    continue;
                }
                order.addPart(new Part(fields[1], Double.parseDouble(fields[2]),
                        Integer.parseInt(fields[3])));
            } catch (IllegalArgumentException error) {
                warnInvalidLine("parts.csv", i + 1, error.getMessage());
            }
        }
    }

    private void loadPayments() throws IOException {
        ArrayList<String> lines = readCsvFile(PAYMENTS_FILE, "order_number;amount;method;payment_date");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), PAYMENTS_FILE, i + 1, 4);
            if (fields == null) {
                continue;
            }
            try {
                ServiceOrder order = findServiceOrder(Integer.parseInt(fields[0]));
                if (order == null) {
                    warnInvalidLine(PAYMENTS_FILE, i + 1, "ordem referenciada nao encontrada");
                    continue;
                }
                order.addPayment(new Payment(Double.parseDouble(fields[1]),
                        PaymentMethod.valueOf(fields[2]), LocalDate.parse(fields[3])));
            } catch (java.time.format.DateTimeParseException error) {
                warnInvalidLine(PAYMENTS_FILE, i + 1, "data invalida no formato AAAA-MM-DD");
            } catch (BusinessRuleException | IllegalArgumentException error) {
                warnInvalidLine(PAYMENTS_FILE, i + 1, error.getMessage());
            }
        }
    }

    private void warnCompletedOrdersWithBalance() {
        for (ServiceOrder order : serviceOrders) {
            if (order.getStatus() == ServiceStatus.COMPLETED && order.getRemainingBalance() > 0) {
                System.out.println("Aviso: OS " + order.getNumber() + " esta finalizada com saldo pendente.");
            }
        }
    }

    private void loadAppointments() throws IOException {
        ArrayList<String> lines = readCsvFile(APPOINTMENTS_FILE, "frame_number;scheduled_at;notes");
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }
            String[] fields = splitCsvLine(lines.get(i), APPOINTMENTS_FILE, i + 1, 3);
            if (fields == null) {
                continue;
            }
            try {
                Bicycle bicycle = findBicycleByFrame(fields[0]);
                if (bicycle == null) {
                    warnInvalidLine(APPOINTMENTS_FILE, i + 1, "bicicleta referenciada nao encontrada");
                    continue;
                }
                appointments.add(Appointment.restore(bicycle, LocalDateTime.parse(fields[1]), fields[2]));
            } catch (java.time.format.DateTimeParseException error) {
                warnInvalidLine(APPOINTMENTS_FILE, i + 1, "data e hora invalidas");
            } catch (IllegalArgumentException error) {
                warnInvalidLine(APPOINTMENTS_FILE, i + 1, error.getMessage());
            }
        }
    }

    private ArrayList<String> readCsvFile(String fileName, String header) throws IOException {
        Path file = dataDirectory.resolve(fileName);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        List<String> fileLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (fileLines.isEmpty()) {
            System.out.println("Aviso: arquivo " + fileName + " esta vazio.");
            hasRejectedData = true;
            return new ArrayList<>();
        }
        ArrayList<String> lines = new ArrayList<>(fileLines);
        if (lines.get(0).startsWith(BYTE_ORDER_MARK)) {
            lines.set(0, lines.get(0).substring(BYTE_ORDER_MARK.length()));
        }
        if (!lines.get(0).equals(header)) {
            throw new IOException("Cabecalho invalido no arquivo " + fileName + ".");
        }
        return lines;
    }

    private String[] splitCsvLine(String line, String fileName, int lineNumber, int fieldCount) {
        String[] fields = line.split(";", -1);
        if (fields.length != fieldCount) {
            warnInvalidLine(fileName, lineNumber, "quantidade de campos incorreta");
            return null;
        }
        return fields;
    }

    private void warnInvalidLine(String fileName, int lineNumber, String reason) {
        hasRejectedData = true;
        System.out.println("Aviso: " + fileName + ", linha " + lineNumber
                + " ignorada (" + reason + ").");
    }

    public Customer findCustomerByCpf(String cpf) {
        String normalizedCpf = normalize(cpf);
        for (Customer customer : customers) {
            if (normalize(customer.getCpf()).equals(normalizedCpf)) {
                return customer;
            }
        }
        return null;
    }

    public Mechanic findMechanicByBadge(String badge) {
        for (Mechanic mechanic : mechanics) {
            if (mechanic.getBadge().equalsIgnoreCase(badge.trim())) {
                return mechanic;
            }
        }
        return null;
    }

    public Bicycle findBicycleByFrame(String frameNumber) {
        for (Bicycle bicycle : bicycles) {
            if (bicycle.getFrameNumber().equalsIgnoreCase(frameNumber.trim())) {
                return bicycle;
            }
        }
        return null;
    }

    public PartStock findStockItem(String description) {
        for (PartStock item : stock) {
            if (item.getDescription().equalsIgnoreCase(description.trim())) {
                return item;
            }
        }
        return null;
    }

    public ServiceOrder findServiceOrder(int number) {
        for (ServiceOrder order : serviceOrders) {
            if (order.getNumber() == number) {
                return order;
            }
        }
        return null;
    }

    private String normalize(String value) {
        return value.replaceAll("[^0-9A-Za-z]", "").toLowerCase();
    }
}
