package exceptions;

public class DuplicateRegistrationException extends BusinessRuleException {

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
