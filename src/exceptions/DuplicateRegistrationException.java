package exceptions;

public class DuplicateRegistrationException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
