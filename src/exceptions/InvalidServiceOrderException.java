package exceptions;

public class InvalidServiceOrderException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public InvalidServiceOrderException(String message) {
        super(message);
    }
}
