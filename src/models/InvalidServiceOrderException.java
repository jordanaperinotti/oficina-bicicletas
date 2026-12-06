package models;

public class InvalidServiceOrderException extends BusinessRuleException {

    public InvalidServiceOrderException(String message) {
        super(message);
    }
}
