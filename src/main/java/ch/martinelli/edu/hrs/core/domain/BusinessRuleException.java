package ch.martinelli.edu.hrs.core.domain;

/**
 * A request that is well-formed but not allowed by a business rule of the specification.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }

}
