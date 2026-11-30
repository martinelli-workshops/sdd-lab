package ch.martinelli.edu.hrs.roomtype.domain;

import ch.martinelli.edu.hrs.core.domain.BusinessRuleException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * UC-001 A1: one or more search criteria are missing or break a business rule.
 */
public class InvalidSearchCriteriaException extends BusinessRuleException {

    private final transient List<SearchCriterionViolation> violations;

    public InvalidSearchCriteriaException(List<SearchCriterionViolation> violations) {
        super(violations.stream().map(SearchCriterionViolation::message).collect(Collectors.joining(" ")));
        this.violations = List.copyOf(violations);
    }

    public List<SearchCriterionViolation> getViolations() {
        return violations;
    }

}
