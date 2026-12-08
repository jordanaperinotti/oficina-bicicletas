package models;

import java.time.LocalDate;

public class Payment {

    private double amount;
    private PaymentMethod method;
    private LocalDate paymentDate;

    public Payment(double amount, PaymentMethod method) {
        this(amount, method, LocalDate.now());
    }

    public Payment(double amount, PaymentMethod method, LocalDate paymentDate) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Valor do pagamento deve ser finito e positivo.");
        }
        if (method == null) {
            throw new IllegalArgumentException("Forma de pagamento e obrigatoria.");
        }
        if (paymentDate == null || paymentDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data do pagamento invalida.");
        }
        this.amount = amount;
        this.method = method;
        this.paymentDate = paymentDate;
    }

    public double getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }
}
