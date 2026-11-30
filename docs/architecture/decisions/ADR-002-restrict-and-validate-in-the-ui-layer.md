# ADR-002: Restrict and validate in the UI layer

**Status:** Accepted  
**Date:** 2026-11-30  
**Requirements:** NFR-008  
**Supersedes:** ADR-001  

## Context

ADR-001 added form-level validation to the views, so guests see an input error at the field it concerns as they
fill in the form. It still lets the guest enter a value that a business rule will reject, such as an arrival date
in the past, and only then flags it.

NFR-008 requires the guest views to conform to WCAG 2.1 level AA, which includes error prevention. A component
that offers only valid values prevents the error in the first place. That is better than reporting it afterwards.

## Decision

- **Restrict where the component can express the rule:** when a rule needs only the form's own input and the
  component has a property for it, the view sets that property. The `UC-XXX BR-YYY` marker goes above it. In
  Vaadin Flow:
  - rules against the current date: `DatePicker.setMin` / `setMax` (arrival today or later, the reservation
    window);
  - rules across fields: the dependent field's limits are updated when the field they depend on changes (the
    departure date picker's minimum is the day after arrival, its maximum is arrival plus the maximum stay);
  - value ranges: `IntegerField` / `NumberField` `setMin` / `setMax`, `TextField.setMaxLength`,
    `setAllowedCharPattern`;
  - required fields: `asRequired` (shows the required indicator).
- **Validate as well:** each restricted rule also gets a `Binder` validator or `asRequired`, because a guest can
  still type a value outside the limits. Rules that no component property can express are validated only. The
  components' built-in validation stays switched on.
- **Same messages:** the UI shows exactly the message the service gives for the same rule.
- **What stays in the service:** rules that need the database (capacity of the active room types,
  availability) stay in the service only.
- **The service stays authoritative:** it keeps enforcing every rule. Restrictions and checks in the UI are
  additions, never replacements.

## Consequences

- Guests can only pick valid values where the component allows it, and see errors at the field everywhere else.
- Each rule that can be checked in the form now lives in up to three places: the component restriction, the
  Binder validator, and the service. Limits, messages, and rules can drift apart, and tests have to cover all
  three, including the limits that change with another field.
- Limits based on the current date are computed when the view is built, so a view left open past midnight keeps
  yesterday's minimum until it is reloaded. The Binder validator and the service still catch this.
- `/use-case-implement` and the UI layer skill must set the component restrictions as well as the validators. UC-001
  needs reconciling: date picker and number field limits for BR-001 to BR-004, plus the Binder validators that
  ADR-001 already requires.
- **Alternatives considered:** validation only (ADR-001). It is simpler, with one place fewer to keep in sync,
  but the guest can still pick values that are bound to fail.
