package models;

public class Customer extends Person {

    private String cpf;
    private String address;

    public Customer(String name, String phone, String cpf, String address) {
        super(name, phone);
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException("CPF do cliente e obrigatorio.");
        }
        if (address == null) {
            throw new IllegalArgumentException("Endereco do cliente nao pode ser nulo.");
        }
        this.cpf = cpf;
        this.address = address;
    }

    public String getCpf() {
        return cpf;
    }

    public String getAddress() {
        return address;
    }

    @Override
    public String getRole() {
        return "Cliente";
    }
}
