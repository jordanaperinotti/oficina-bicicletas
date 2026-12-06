package models;

public class Bicycle {

    private String frameNumber;
    private String brand;
    private String model;
    private String color;
    private int year;
    private Customer customer;
    private ServiceHistory serviceHistory;

    public Bicycle(String frameNumber, String brand, String model, String color, int year, Customer customer) {
        if (frameNumber == null || frameNumber.isBlank()) {
            throw new IllegalArgumentException("Numero do quadro e obrigatorio.");
        }
        if (brand == null || brand.isBlank() || model == null || model.isBlank()) {
            throw new IllegalArgumentException("Marca e modelo da bicicleta sao obrigatorios.");
        }
        if (color == null) {
            throw new IllegalArgumentException("Cor da bicicleta nao pode ser nula.");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Cliente da bicicleta e obrigatorio.");
        }
        if (year < 1885 || year > java.time.Year.now().getValue()) {
            throw new IllegalArgumentException("Ano da bicicleta invalido.");
        }
        this.frameNumber = frameNumber.trim();
        this.brand = brand;
        this.model = model;
        this.color = color;
        this.year = year;
        this.customer = customer;
        this.serviceHistory = new ServiceHistory(this);
    }

    public String getFrameNumber() {
        return frameNumber;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getColor() {
        return color;
    }

    public int getYear() {
        return year;
    }

    public Customer getCustomer() {
        return customer;
    }

    public ServiceHistory getServiceHistory() {
        return serviceHistory;
    }
}
