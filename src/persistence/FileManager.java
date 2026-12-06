package persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import exceptions.BusinessRuleException;
import models.Bicycle;
import models.Customer;
import models.Mechanic;
import models.Part;
import models.PartStock;
import models.Service;
import models.ServiceOrder;
import models.ServiceStatus;
import models.Supplier;

public class FileManager {

    private Path dataDirectory = Path.of("data");
    private ArrayList<Customer> customers = new ArrayList<>();
    private ArrayList<Mechanic> mechanics = new ArrayList<>();
    private ArrayList<Bicycle> bicycles = new ArrayList<>();
    private ArrayList<ServiceOrder> serviceOrders = new ArrayList<>();
    private ArrayList<PartStock> stock = new ArrayList<>();

    public void loadData() throws IOException {
        validateDataFiles();
        loadCustomers();
        loadMechanics();
        loadBicycles();
        loadStock();
        loadServiceOrders();
        loadServices();
        loadParts();
    }

    public void saveData() {
        try {
            Files.createDirectories(dataDirectory);

            ArrayList<String> lines = new ArrayList<>();
            lines.add("cpf;nome;telefone;endereco");
            for (Customer customer : customers) {
                lines.add(String.join(";", customer.getCpf(), customer.getName(),
                        customer.getPhone(), customer.getAddress()));
            }
            Files.write(dataDirectory.resolve("customers.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("matricula;nome;telefone;salario");
            for (Mechanic mechanic : mechanics) {
                lines.add(String.join(";", mechanic.getBadge(), mechanic.getName(),
                        mechanic.getPhone(), Double.toString(mechanic.getSalary())));
            }
            Files.write(dataDirectory.resolve("mechanics.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("quadro;marca;modelo;cor;ano;cpf_cliente");
            for (Bicycle bicycle : bicycles) {
                lines.add(String.join(";", bicycle.getFrameNumber(), bicycle.getBrand(),
                        bicycle.getModel(), bicycle.getColor(), Integer.toString(bicycle.getYear()),
                        bicycle.getCustomer().getCpf()));
            }
            Files.write(dataDirectory.resolve("bicycles.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("descricao;preco;quantidade;fornecedor;cnpj;telefone;email");
            for (PartStock item : stock) {
                Supplier supplier = item.getSupplier();
                lines.add(String.join(";", item.getDescription(), Double.toString(item.getUnitPrice()),
                        Integer.toString(item.getAvailableQuantity()),
                        supplier == null ? "" : supplier.getName(),
                        supplier == null ? "" : supplier.getCnpj(),
                        supplier == null ? "" : supplier.getPhone(),
                        supplier == null ? "" : supplier.getEmail()));
            }
            Files.write(dataDirectory.resolve("stock.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("numero;descricao;status;quadro;matricula;data_abertura;prazo");
            for (ServiceOrder order : serviceOrders) {
                lines.add(String.join(";", Integer.toString(order.getNumber()), order.getDescription(),
                        order.getStatus().name(), order.getBicycle().getFrameNumber(),
                        order.getMechanic().getBadge(), order.getOpeningDate().toString(),
                        order.getEstimatedDeliveryDate().toString()));
            }
            Files.write(dataDirectory.resolve("orders.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("numero_ordem;descricao;mao_de_obra");
            for (ServiceOrder order : serviceOrders) {
                for (Service service : order.getServices()) {
                    lines.add(String.join(";", Integer.toString(order.getNumber()),
                            service.getDescription(), Double.toString(service.getLaborCost())));
                }
            }
            Files.write(dataDirectory.resolve("services.csv"), lines, StandardCharsets.UTF_8);

            lines = new ArrayList<>();
            lines.add("numero_ordem;descricao;preco;quantidade");
            for (ServiceOrder order : serviceOrders) {
                for (Part part : order.getParts()) {
                    lines.add(String.join(";", Integer.toString(order.getNumber()),
                            part.getDescription(), Double.toString(part.getUnitPrice()),
                            Integer.toString(part.getQuantity())));
                }
            }
            Files.write(dataDirectory.resolve("parts.csv"), lines, StandardCharsets.UTF_8);
        } catch (IOException error) {
            System.out.println("Erro ao salvar os dados: " + error.getMessage());
        }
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

    public ArrayList<PartStock> getStock() {
        return stock;
    }

    private void validateDataFiles() throws IOException {
        String[] fileNames = {
                "customers.csv", "mechanics.csv", "bicycles.csv", "stock.csv",
                "orders.csv", "services.csv", "parts.csv"
        };
        boolean hasFiles = false;
        for (String fileName : fileNames) {
            if (Files.exists(dataDirectory.resolve(fileName))) {
                hasFiles = true;
                break;
            }
        }
        if (!hasFiles) {
            return;
        }
        for (String fileName : fileNames) {
            if (!Files.exists(dataDirectory.resolve(fileName))) {
                throw new IOException("Arquivo " + fileName + " ausente na pasta data.");
            }
        }
    }

    private void loadCustomers() throws IOException {
        ArrayList<String> lines = readCsvFile("customers.csv", "cpf;nome;telefone;endereco");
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
        ArrayList<String> lines = readCsvFile("mechanics.csv", "matricula;nome;telefone;salario");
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
                "quadro;marca;modelo;cor;ano;cpf_cliente");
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
                "descricao;preco;quantidade;fornecedor;cnpj;telefone;email");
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
                "numero;descricao;status;quadro;matricula;data_abertura;prazo");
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
        ArrayList<String> lines = readCsvFile("services.csv", "numero_ordem;descricao;mao_de_obra");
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
        ArrayList<String> lines = readCsvFile("parts.csv", "numero_ordem;descricao;preco;quantidade");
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

    private ArrayList<String> readCsvFile(String fileName, String header) throws IOException {
        Path file = dataDirectory.resolve(fileName);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        List<String> fileLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (fileLines.isEmpty()) {
            System.out.println("Aviso: arquivo " + fileName + " esta vazio.");
            return new ArrayList<>();
        }
        if (!fileLines.get(0).equals(header)) {
            throw new IOException("Cabecalho invalido no arquivo " + fileName + ".");
        }
        return new ArrayList<>(fileLines);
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
        System.out.println("Aviso: " + fileName + ", linha " + lineNumber
                + " ignorada (" + reason + ").");
    }

    private Customer findCustomerByCpf(String cpf) {
        String normalizedCpf = normalize(cpf);
        for (Customer customer : customers) {
            if (normalize(customer.getCpf()).equals(normalizedCpf)) {
                return customer;
            }
        }
        return null;
    }

    private Mechanic findMechanicByBadge(String badge) {
        for (Mechanic mechanic : mechanics) {
            if (mechanic.getBadge().equalsIgnoreCase(badge.trim())) {
                return mechanic;
            }
        }
        return null;
    }

    private Bicycle findBicycleByFrame(String frameNumber) {
        for (Bicycle bicycle : bicycles) {
            if (bicycle.getFrameNumber().equalsIgnoreCase(frameNumber.trim())) {
                return bicycle;
            }
        }
        return null;
    }

    private PartStock findStockItem(String description) {
        for (PartStock item : stock) {
            if (item.getDescription().equalsIgnoreCase(description.trim())) {
                return item;
            }
        }
        return null;
    }

    private ServiceOrder findServiceOrder(int number) {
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
