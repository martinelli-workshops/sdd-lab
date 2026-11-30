# ADR-001: Validate in the UI layer too

**Status:** Superseded  
**Date:** 2026-11-30  
**Requirements:** NFR-008  
**Superseded by:** ADR-002  

## Context

The service layer enforces every business rule and every validation, because every client goes through it.
In UC-001 the guest therefore sees invalid search criteria only after pressing Search, when the service
throws and the view maps the violations onto the fields.

NFR-008 requires the guest views to conform to WCAG 2.1 level AA. That includes identifying an input error
at the field it concerns and saying how to fix it. Feedback that appears as the guest fills in a field
supports this better than a batch of errors after submitting.

## Decision

- **What the UI checks:** every validation that needs only the form's own input runs in the view as well.
  That covers required fields, value ranges, rules across fields (the departure date after the arrival
  date, the maximum stay), and rules against the current date (the reservation window). In Vaadin Flow
  this is a `Binder` validator or `asRequired`, with the `UC-XXX BR-YYY` marker above it.
- **Same messages:** the UI shows exactly the message the service gives for the same rule.
- **What stays in the service:** rules that need the database (capacity of the active room types,
  availability) stay in the service only.
- **The service stays authoritative:** it keeps enforcing every rule. A check in the UI is an addition,
  never a replacement.

## Consequences

- Guests see errors at the field as they fill in the form, before they search.
- Each rule that can be checked in the form is implemented twice. Messages and rules can drift apart
  between UI and service, and tests have to cover both places.
- `/use-case-implement` and the UI layer skill must add the form-level checks for every use case. UC-001
  needs reconciling: Binder validators for BR-001 to BR-004, and the date and number fields' built-in
  validation stops being switched off.
- **Alternatives considered:** validating only in the service and showing its errors after submit (the
  current UC-001 design). It is simpler and has one source of truth, but the guest gets no feedback
  until they submit.
