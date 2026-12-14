package exceptions;

public class InsufficientStockException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }
}
