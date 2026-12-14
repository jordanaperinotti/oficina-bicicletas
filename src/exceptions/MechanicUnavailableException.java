package exceptions;

public class MechanicUnavailableException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public MechanicUnavailableException(String message) {
        super(message);
    }
}
