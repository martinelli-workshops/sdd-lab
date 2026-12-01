# Open Questions

Questions about the specification that the specification does not answer yet. A question is `Resolved` only when
the answer is in the specification itself; **Resolved in** names where. Resolved and withdrawn questions stay as
history.

## OQ-001: Which response time must page loads and searches meet?

**Element:** NFR-001  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** 95% within 2 seconds with 20 concurrent users.  

The vision names no performance target. A ten-room hotel has little load, so 2 seconds is a common default.

**Answer:** 95% of all page loads and searches must complete within 1 second, measured on the server with 20 concurrent users.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** NFR-001  

## OQ-002: How many concurrent user sessions must the system serve?

**Element:** NFR-002  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** 50 concurrent sessions of guests and staff members together.  

The vision names no load figure; 50 leaves headroom for a ten-room hotel.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** NFR-002  

## OQ-003: Which availability must the guest functions reach?

**Element:** NFR-003  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** 99.5% per calendar month, excluding announced maintenance windows.  

The vision names no availability. Staff functions are used on site only during working hours and have no target.

**Answer:** 99% per calendar month, excluding announced maintenance windows.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** NFR-003  

## OQ-004: How much data may a restore lose, and how long may it take?

**Element:** NFR-004  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Daily backup; at most 24 hours of data lost; restore within 4 hours.  

The vision does not mention backup or recovery.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** NFR-004  

## OQ-005: Which accessibility level must the guest views meet?

**Element:** NFR-008  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** WCAG 2.1 level AA.  

The vision names no accessibility standard; AA is the common level for public web pages.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** NFR-008  

## OQ-006: Which browsers must the UI support?

**Element:** C-003  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** The latest two versions of Chrome, Firefox, Safari, and Edge.  

The vision names no browsers.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** C-003  

## OQ-007: Which data protection law applies, and which article?

**Element:** C-007  
**Raised by:** /requirements, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Swiss Federal Act on Data Protection (FADP, SR 235.1) Art. 6, as the hotel is assumed to be in Switzerland.  

The vision does not name the location of the hotel. For a hotel in the EU, the GDPR applies instead (Art. 5(1)(b)); guests from the EU may make the GDPR applicable as well. A cantonal duty to register guests may add further constraints.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** C-007  

## OQ-008: Is a guest's email address unique, so that a returning guest is recognized by it?

**Element:** Entity: GUEST.email  
**Raised by:** /entity-model, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Unique among guests that have one; a returning guest with the same email is reused.  

The glossary identifies a guest by name and email. Without uniqueness, the same person becomes a new guest on every
reservation; with it, two people sharing one email address (a family) cannot be separate guests.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** Entity: GUEST.email  

## OQ-009: Is the guest's name stored as first and last name or as one name?

**Element:** Entity: GUEST.first_name  
**Raised by:** /entity-model, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Separate first name and last name, both required.  

FR-002 and FR-007 speak of "name" only. A split name supports searching by last name at the reception.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** Entity: GUEST.first_name, Entity: GUEST.last_name  

## OQ-010: Does an invoice carry an invoice number of its own?

**Element:** Entity: INVOICE.invoice_number  
**Raised by:** /entity-model, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Yes, a unique invoice number assigned by the system, separate from the reservation number.  

FR-012 lists the content of the invoice but no identifier. An invoice is usually numbered for bookkeeping.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** Entity: INVOICE.invoice_number  

## OQ-011: Do the search results show the total price of the stay?

**Element:** UC-001 step 6  
**Raised by:** /use-case-spec, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Yes, each available room type shows its nightly price and the total price of the stay.  
**Answer:** Yes, each available room type shows its nightly price and the total price of the stay.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-001 step 6, UC-001 BR-006  

FR-001 asks for the available room types only; FR-003 shows the total price after reserving. Showing it in the search
lets the guest compare room types before reserving.

## OQ-012: Does a room that is Out of Service count as available for future nights?

**Element:** UC-001 BR-005  
**Raised by:** /use-case-spec, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Yes, an active room counts toward availability regardless of its room status, as a defect is temporary.  
**Answer:** Yes, an active room counts toward availability regardless of its room status.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-001 BR-005  

If an Out of Service room is excluded, a single defect blocks reservations for every future night, even when the room
is repaired the next day. If it is included, the hotel may sell a room it cannot assign at check-in.

## OQ-013: Which date is "today" for the reservation window?

**Element:** UC-001 BR-002  
**Raised by:** /use-case-spec, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Today is the current date at the location of the hotel, not the guest's local date.  

A guest searching from another time zone can be a day ahead of or behind the hotel, so the earliest valid arrival date
differs depending on whose date counts.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-001 BR-002  

## OQ-014: Which time zone is the location of the hotel for "today"?

**Element:** UC-001 BR-002  
**Raised by:** /use-case-implement, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  

BR-002 takes today as the current date at the location of the hotel, but no specification names that location
(OQ-007 only assumes Switzerland). Readings: (a) Europe/Zurich, configurable; (b) a configured zone without a
default; (c) the server's default time zone.

**Answer:** Europe/Zurich, configurable through the property `hrs.hotel.time-zone`.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-001 BR-002  

## OQ-015: What is the wording of the messages of the search for available room types?

**Element:** UC-001  
**Raised by:** /use-case-implement, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  

A1, A2, and A3 state what each message says, but not its text. Readings: (a) the texts below, with the rule id;
(b) the same texts without the rule id.

**Answer:** A1, per criterion: "Arrival date is required." / "Departure date is required." / "Number of persons is required." / "Departure date must be after the arrival date (BR-001)." / "Arrival date must be between today and 365 days from today (BR-002)." / "A stay can have at most 30 nights; longer stays are reserved at the reception (BR-003)." / "Number of persons must be at least 1 (BR-004)." A2: "No room type accommodates N persons. The largest room type accommodates M persons." A3: "No room type is available for this stay."  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-001 A1, UC-001 A2, UC-001 A3  

## OQ-016: Are email addresses compared without regard to upper and lower case?

**Element:** UC-002 BR-002  
**Raised by:** /use-case-spec, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** Yes, `Anna@Example.ch` and `anna@example.ch` identify the same guest.  

A returning guest who types the email address with different capitalization would otherwise become a second guest.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-002 BR-002  

## OQ-017: Which nightly price does a reservation keep when the price changes between summary and confirmation?

**Element:** UC-002 BR-004  
**Raised by:** /use-case-spec, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  
**Assumed:** The nightly price at the moment the guest confirms; a price change by the manager in between is not detected.  

The summary shows the price at the time it is displayed. If the manager changes the nightly price before the guest confirms, the stored total price differs from the one the guest saw. The alternative is to show the new price and ask the guest to confirm again.

**Answer:** Confirmed  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-002 BR-004  


## OQ-018: Which format does the reservation number have?

**Element:** UC-002 BR-003  
**Raised by:** /use-case-implement, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  

BR-003 requires a reservation number that is unique and never reused, but names no format; the column holds at most
10 characters. Readings: (a) 8 random uppercase letters and digits without look-alikes, hard to guess, which matters
when the number alone looks up or cancels a reservation (C-007); (b) a sequential number from a database sequence,
zero-padded, such as 0000042.

**Answer:** A sequential number from a database sequence, zero-padded to seven digits, such as 0000042.  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-002 BR-003  

## OQ-019: What is the wording of the messages of the online reservation?

**Element:** UC-002  
**Raised by:** /use-case-implement, 2026-11-30  
**Blocking:** No  
**Status:** Resolved  

A1 and A3 state what each message says, but not its text. Readings: (a) the texts below, with the rule id, as for
UC-001 (OQ-015); (b) the same texts without the rule id.

**Answer:** A1, per entry: "First name is required." / "First name can have at most 100 characters (BR-001)." / "Last name is required." / "Last name can have at most 100 characters (BR-001)." / "Email address is required." / "Email address can have at most 255 characters (BR-001)." / "Email address must be a valid email address (BR-001)." A3: "The room type <name> is no longer available for this stay."  
**Answered by:** Simon Martinelli, 2026-11-30  
**Resolved in:** UC-002 A1, UC-002 A3  
