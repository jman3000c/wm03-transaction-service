# WA0102.02 Test Case Specification - MANDLA_JIANE

Version 1.0, 09 October 2026 (after E-01 to E-04). Signed off on 23 October 2026.

## TC-TXN-001 Valid submission returns 201
US-01, TCO-US01-01 | Priority High | Equivalence partitions | Bruno | Verdict Last step

**Preconditions** App running on wm04_test at the baseline. Account 4204000001 active with no history

**Test data** 4204000001, EFT Payment, Mobile App, Durban, random past date, R1 500.50

**Steps**
1. POST the transaction to /api/v1/transactions
2. Read the status, Location header and body

**Expected result**
- 201 Created
- reference matches SB followed by 6 to 8 digits
- status Success, riskLevel Low, alert null
- Location header is /api/v1/transactions/ plus the reference

**Bruno** WM04/01 TXN Transactions

## TC-TXN-002 Row stored with the values sent
US-01, TCO-US01-02 | Priority High | Data verification | Bruno and DBeaver | Verdict Last step

**Preconditions** TC-TXN-001 passed and its reference noted

**Test data** Reference from TC-TXN-001

**Steps**
1. GET the transaction by reference
2. Run query Q-TXN-002 in DBeaver on wm04_test

**Expected result**
- 200 with the same account, type, channel, city, date and amount 1500.50
- Query returns one row with amount_zar 1500.50, status Success and risk Low

**Bruno** WM04/01 TXN Transactions

## TC-TXN-003 References are unique and increase
US-01, TCO-US01-03 | Priority Medium | Equivalence partitions | Bruno | Verdict Last step

**Preconditions** Account 4204000002 active with no history

**Test data** 4204000002, two Online Transfer requests 20 minutes apart

**Steps**
1. POST the first transaction
2. POST the second transaction
3. Compare the two references

**Expected result**
- Both 201
- Both numbers are 200000 or more
- Second reference number is greater than the first

**Bruno** WM04/01 TXN Transactions

## TC-TXN-004 Single request under 500 ms
US-01, TCO-US01-04 | Priority High | Measurement | Bruno | Verdict Last step

**Preconditions** App warmed up by at least one earlier request. Account 4204000003

**Test data** 4204000003, POS Purchase, POS Terminal, Johannesburg, R89.99

**Steps**
1. POST the transaction
2. Read the response time Bruno reports

**Expected result**
- 201
- Response time under 500 ms

**Bruno** WM04/01 TXN Transactions

## TC-TXN-005 Amount boundaries 0, negative and 0.01
US-02, TCO-US02-01 | Priority High | Boundary values | Bruno | Verdict Every step

**Preconditions** Account 4204000004 active

**Test data** 4204000004, amountZar 0, then -1, then 0.01

**Steps**
1. POST with amountZar 0
2. POST with amountZar -1
3. POST with amountZar 0.01

**Expected result**
- 0 gives 400 VALIDATION_FAILED naming amountZar
- -1 gives 400 VALIDATION_FAILED naming amountZar
- 0.01 gives 201 Success

**Bruno** WM04/01 TXN Transactions

## TC-TXN-006 Amount scale and size
US-02, TCO-US02-02 | Priority Medium | Boundary values | Bruno | Verdict Every step

**Preconditions** Account 4204000004 active

**Test data** amountZar 10.123, then 12345678901234.00 (14 whole digits)

**Steps**
1. POST with three decimals
2. POST with 14 whole digits

**Expected result**
- Both give 400 VALIDATION_FAILED naming amountZar

**Bruno** WM04/01 TXN Transactions

## TC-TXN-007 Required fields missing or blank
US-02, TCO-US02-03 | Priority High | Equivalence partitions | Bruno | Verdict Every step

**Preconditions** None

**Test data** Empty JSON object, then every text field as spaces

**Steps**
1. POST {}
2. POST with all four text fields as spaces and a valid date and amount

**Expected result**
- {} gives 400 naming all six fields
- Spaces give 400 naming accountNumber, transactionType, channel and city

**Bruno** WM04/01 TXN Transactions

## TC-TXN-008 Account number not exactly 10 digits
US-02, TCO-US02-04 | Priority Medium | Boundary values | Bruno | Verdict Every step

**Preconditions** None

**Test data** 9 digits 420400001, 11 digits 42040000011, letters 42040A0001

**Steps**
1. POST with 9 digits
2. POST with 11 digits
3. POST with a letter

**Expected result**
- Each gives 400 VALIDATION_FAILED naming accountNumber with message must be exactly 10 digits

**Bruno** WM04/01 TXN Transactions

## TC-TXN-009 Several bad fields in one response
US-02, TCO-US02-05 | Priority High | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** None

**Test data** accountNumber missing, channel blank, amountZar 0

**Steps**
1. POST the request

**Expected result**
- 400 VALIDATION_FAILED
- fieldErrors names accountNumber, channel and amountZar together
- message says 3 fields are invalid

**Bruno** WM04/01 TXN Transactions

## TC-TXN-010 Wrong JSON types and a body that is not JSON
US-02, TCO-US02-06 | Priority Medium | Error guessing | Bruno | Verdict Every step

**Preconditions** None

**Test data** amountZar "abc", transactionDate "24/08/2026", body {not json

**Steps**
1. POST with amountZar as text
2. POST with a date in the wrong format
3. POST a body that is not JSON

**Expected result**
- 400 VALIDATION_FAILED naming amountZar
- 400 VALIDATION_FAILED naming transactionDate
- 400 MALFORMED_REQUEST

**Bruno** WM04/01 TXN Transactions

## TC-TXN-011 Inactive account refused
US-03, TCO-US03-01 | Priority High | Decision table | Bruno | Verdict Single step

**Preconditions** Account 4199000001 is_active false (WM03 script 07)

**Test data** 4199000001, EFT Payment, Branch, Durban

**Steps**
1. POST the transaction

**Expected result**
- 422 ACCOUNT_INACTIVE

**Bruno** WM04/01 TXN Transactions

## TC-TXN-012 Unknown account refused
US-03, TCO-US03-02 | Priority High | Decision table | Bruno | Verdict Single step

**Preconditions** Account 4204999999 does not exist

**Test data** 4204999999

**Steps**
1. POST the transaction

**Expected result**
- 422 UNKNOWN_ACCOUNT

**Bruno** WM04/01 TXN Transactions

## TC-TXN-013 Unknown type, channel and city refused
US-03, TCO-US03-03 | Priority Medium | Equivalence partitions | Bruno | Verdict Every step

**Preconditions** Account 4204000005 active

**Test data** Type Crypto Purchase, channel Fax, city Gqeberha (not in the location table)

**Steps**
1. POST with the unknown type
2. POST with the unknown channel
3. POST with the unknown city

**Expected result**
- 422 UNKNOWN_TRANSACTION_TYPE
- 422 UNKNOWN_CHANNEL
- 422 UNKNOWN_CITY

**Bruno** WM04/01 TXN Transactions

## TC-TXN-014 All 40 type and channel pairs
US-03, TCO-US03-04 | Priority High | Decision table | Bruno | Verdict Single step

**Preconditions** Account 4204000006 active with no history. Pairs 15 minutes apart so no fraud rule breaks

**Test data** 4204000006, 8 types by 5 channels, R20.00, Bloemfontein

**Steps**
1. POST each of the 40 pairs in order (decision table in section WA0102.01.5)

**Expected result**
- 15 allowed pairs give 201 Success
- 25 other pairs give 422 INVALID_TYPE_CHANNEL

**Bruno** WM04/01 TXN Transactions/TC-TXN-014 type and channel pairs

## TC-TXN-015 Date more than 5 minutes ahead refused
US-03, TCO-US03-05 | Priority Medium | Boundary values | Bruno | Verdict Single step

**Preconditions** Laptop clock correct. Account 4204000007 active

**Test data** transactionDate set to the current local time plus 6 minutes when the request runs

**Steps**
1. POST the transaction

**Expected result**
- 422 FUTURE_DATE

**Bruno** WM04/01 TXN Transactions

## TC-TXN-016 Date just inside 5 minutes accepted
US-03, TCO-US03-06 | Priority Medium | Boundary values | Bruno | Verdict Single step

**Preconditions** Laptop clock correct. Account 4204000008 active

**Test data** transactionDate set to the current local time plus 4 minutes

**Steps**
1. POST the transaction

**Expected result**
- 201 Success

**Bruno** WM04/01 TXN Transactions

## TC-TXN-017 Values with spaces around them accepted
US-03, TCO-US03-07 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Account 4204000009 active

**Test data** " 4204000009 ", "  EFT Payment ", " Mobile App", "Durban  "

**Steps**
1. POST the padded request

**Expected result**
- 201 Success
- Response shows the values without the spaces

**Bruno** WM04/01 TXN Transactions

## TC-TXN-018 No row written for any 422
US-03, TCO-US03-08 | Priority High | Data verification | DBeaver and Bruno | Verdict Last step

**Preconditions** No other requests running

**Test data** Requests of TC-TXN-011, TC-TXN-012, TC-TXN-013 and TC-TXN-015

**Steps**
1. Run Q-TXN-018 and note both counts
2. Run TC-TXN-011, TC-TXN-012, TC-TXN-013 and TC-TXN-015 again
3. Run Q-TXN-018 again

**Expected result**
- bank_transaction and audit_log counts are the same before and after

## TC-TXN-019 422 body follows the US-16 format
US-03, TCO-US03-09 | Priority Medium | Error guessing | Bruno | Verdict Last step

**Preconditions** Account 4199000001 inactive

**Test data** 4199000001

**Steps**
1. POST the transaction
2. Check every field of the body

**Expected result**
- 422 with timestamp, status 422, code ACCOUNT_INACTIVE, message and an empty fieldErrors list

**Bruno** WM04/01 TXN Transactions

## TC-TXN-020 Known reference with an alert
US-04, TCO-US04-01 | Priority Medium | Equivalence partitions | Bruno | Verdict Last step

**Preconditions** Account 4204000010 active

**Test data** 4204000010, EFT Payment R25 000.01 to raise an alert

**Steps**
1. POST the transaction that breaks HIGH_AMOUNT
2. GET it by reference

**Expected result**
- 200, alert.alertStatus OPEN, alert.rules holds HIGH_AMOUNT

**Bruno** WM04/01 TXN Transactions

## TC-TXN-021 Known reference without an alert
US-04, TCO-US04-02 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** TC-TXN-001 passed

**Test data** Reference from TC-TXN-001

**Steps**
1. GET the transaction

**Expected result**
- 200 with alert null

**Bruno** WM04/01 TXN Transactions

## TC-TXN-022 Unknown reference returns 404
US-04, TCO-US04-03 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Reference SB999999 not used

**Test data** SB999999

**Steps**
1. GET /api/v1/transactions/SB999999

**Expected result**
- 404 TRANSACTION_NOT_FOUND

**Bruno** WM04/01 TXN Transactions

## TC-TXN-023 Badly formed reference never gives 500
US-04, TCO-US04-04 | Priority Medium | Error guessing | Bruno | Verdict Single step

**Preconditions** None

**Test data** sb200000, SB12, ABC, 300 characters

**Steps**
1. GET each reference

**Expected result**
- Each gives 404 TRANSACTION_NOT_FOUND, never 500

**Bruno** WM04/01 TXN Transactions

## TC-TXN-024 Default page of 20, newest first
US-05, TCO-US05-01 | Priority Medium | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000099 has exactly 25 history rows (WM04 script 03)

**Test data** 4204000099

**Steps**
1. GET /api/v1/accounts/4204000099/transactions

**Expected result**
- 200, size 20, content holds 20 rows, totalElements 25, totalPages 2
- Rows ordered by transactionDate newest first

**Bruno** WM04/01 TXN Transactions

## TC-TXN-025 Size above 100 capped at 100
US-05, TCO-US05-02 | Priority Medium | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000099 with 25 rows

**Test data** size=500

**Steps**
1. GET with size=500

**Expected result**
- 200, size 100, content holds all 25 rows

**Bruno** WM04/01 TXN Transactions

## TC-TXN-026 Unknown account listing returns 404
US-05, TCO-US05-03 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** 4204999999 does not exist

**Test data** 4204999999

**Steps**
1. GET the listing

**Expected result**
- 404 ACCOUNT_NOT_FOUND

**Bruno** WM04/01 TXN Transactions

## TC-TXN-027 Page past the last row is empty
US-05, TCO-US05-04 | Priority Low | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000099 with 25 rows

**Test data** page=5

**Steps**
1. GET with page=5

**Expected result**
- 200, content empty, totalElements 25

**Bruno** WM04/01 TXN Transactions

## TC-TXN-028 Unusable page or size gives 4xx
US-05, TCO-US05-05 | Priority Medium | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000099

**Test data** page=-1, size=0, page=abc, page=1000001

**Steps**
1. GET with each value

**Expected result**
- page=-1 gives 400 naming page
- size=0 gives 400 naming size
- page=abc gives 400 naming page
- page=1000001 gives 400 naming page
- None gives 500

**Bruno** WM04/01 TXN Transactions

## TC-FRD-001 Sixth transaction in 10 minutes breaks VEL_LIMIT
US-06, TCO-US06-01 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000011 with no history

**Test data** 4204000011, six EFT Payments R100 at 0, 2, 4, 6, 8 and 10 minutes, Durban

**Steps**
1. POST the six transactions in order

**Expected result**
- Steps 1 to 5 give 201 Success
- Step 6 gives 201 Flagged, riskLevel Medium, VEL_LIMIT with observed value 6

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-001 sixth in 10 minutes

## TC-FRD-002 Fifth transaction does not break VEL_LIMIT
US-06, TCO-US06-02 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000012 with no history

**Test data** 4204000012, five EFT Payments at 0, 2, 4, 6 and 8 minutes

**Steps**
1. POST the five transactions

**Expected result**
- Step 5 gives 201 Success, riskLevel Low, alert null

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-002 fifth in 10 minutes

## TC-FRD-003 Six transactions over 11 minutes do not break VEL_LIMIT
US-06, TCO-US06-03 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000013 with no history

**Test data** 4204000013, six EFT Payments at 0, 2, 4, 6, 8 and 11 minutes

**Steps**
1. POST the six transactions

**Expected result**
- Step 6 gives 201 Success (window holds 5)

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-003 six over 11 minutes

## TC-FRD-004 VEL_LIMIT threshold read from fraud_rule
US-06, TCO-US06-04 | Priority High | Data driven | DBeaver and Bruno | Verdict Last step

**Preconditions** Run S-01 in DBeaver to set VEL_LIMIT threshold_value 6. Account 4204000014 with no history

**Test data** 4204000014, seven EFT Payments at 0 to 6 minutes

**Steps**
1. Run S-01
2. POST the seven transactions
3. Run 05_reset_rule_baseline.sql

**Expected result**
- Step 6 gives Success with threshold 6
- Step 7 gives Flagged with VEL_LIMIT observed 7
- Baseline restored, threshold 5

**Bruno** WM04/07 MAN Manual precondition/TC-FRD-004 threshold from fraud_rule

## TC-FRD-005 Durban then Cape Town 30 minutes later breaks LOC_MISMATCH
US-07, TCO-US07-01 | Priority High | Boundary values | Bruno | Verdict Last step

**Preconditions** Account 4204000015 with no history

**Test data** 4204000015, Durban at 0 minutes, Cape Town at 30 minutes

**Steps**
1. POST the Durban transaction
2. POST the Cape Town transaction

**Expected result**
- Step 2 gives 201 Flagged, Medium, LOC_MISMATCH observed 30

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-005 Durban then Cape Town 30 min

## TC-FRD-006 Same pair 61 minutes apart does not break
US-07, TCO-US07-02 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000016 with no history

**Test data** 4204000016, Durban at 0, Cape Town at 61 minutes

**Steps**
1. POST both

**Expected result**
- Step 2 gives 201 Success

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-006 61 minutes apart

## TC-FRD-007 First transaction on an account never breaks
US-07, TCO-US07-03 | Priority High | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Account 4204000017 with no history

**Test data** 4204000017, Cape Town

**Steps**
1. POST one transaction

**Expected result**
- 201 Success, no LOC_MISMATCH

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-008 Same city within 60 minutes does not break
US-07, TCO-US07-04 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Account 4204000018 with no history

**Test data** 4204000018, Durban at 0 and Durban at 30 minutes

**Steps**
1. POST both

**Expected result**
- Step 2 gives 201 Success

**Bruno** WM04/02 FRD Fraud rules/TC-FRD-008 same city

## TC-FRD-009 R25 000.01 breaks HIGH_AMOUNT
US-08, TCO-US08-01 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000019 with no history

**Test data** 4204000019, EFT Payment R25 000.01

**Steps**
1. POST the transaction

**Expected result**
- 201 Flagged, Medium, HIGH_AMOUNT observed 25000.01

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-010 R25 000.00 does not break HIGH_AMOUNT
US-08, TCO-US08-02 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000020 with no history

**Test data** 4204000020, EFT Payment R25 000.00

**Steps**
1. POST the transaction

**Expected result**
- 201 Success, Low

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-011 International Payment above R10 000 breaks INTL_HIGH_RISK
US-09, TCO-US09-01 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000021 with no history

**Test data** 4204000021, International Payment, Online Banking, R10 000.01

**Steps**
1. POST the transaction

**Expected result**
- 201 Flagged, Medium, INTL_HIGH_RISK observed 10000.01

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-012 Other type with the same amount does not break
US-09, TCO-US09-02 | Priority High | Decision table | Bruno | Verdict Single step

**Preconditions** Account 4204000022

**Test data** 4204000022, EFT Payment R10 000.01

**Steps**
1. POST the transaction

**Expected result**
- 201 Success

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-013 Exactly R10 000.00 does not break
US-09, TCO-US09-03 | Priority High | Boundary values | Bruno | Verdict Single step

**Preconditions** Account 4204000023

**Test data** 4204000023, International Payment R10 000.00

**Steps**
1. POST the transaction

**Expected result**
- 201 Success

**Bruno** WM04/02 FRD Fraud rules

## TC-FRD-014 Rule switched off is skipped
US-10, TCO-US10-01 | Priority Medium | State based | DBeaver and Bruno | Verdict Last step

**Preconditions** Run S-02 to set INTL_HIGH_RISK is_active false. App not restarted. Account 4204000024

**Test data** 4204000024, International Payment R15 000

**Steps**
1. Run S-02
2. POST the transaction

**Expected result**
- 201 Success, Low, no INTL_HIGH_RISK

**Bruno** WM04/07 MAN Manual precondition/TC-FRD-014 to 016 rule switches

## TC-FRD-015 Changed threshold applies without a restart
US-10, TCO-US10-02 | Priority Medium | Data driven | DBeaver and Bruno | Verdict Last step

**Preconditions** Run S-03 to set HIGH_AMOUNT threshold_value 30000. App not restarted. Account 4204000025

**Test data** 4204000025, EFT Payment R26 000, then R30 000.01 60 minutes later

**Steps**
1. Run S-03
2. POST R26 000
3. POST R30 000.01

**Expected result**
- R26 000 gives Success
- R30 000.01 gives Flagged, HIGH_AMOUNT observed 30000.01

**Bruno** WM04/07 MAN Manual precondition/TC-FRD-014 to 016 rule switches/TC-FRD-015

## TC-FRD-016 Rule switched back on works again
US-10, TCO-US10-03 | Priority Medium | State based | DBeaver and Bruno | Verdict Last step

**Preconditions** Run 05_reset_rule_baseline.sql. App not restarted. Account 4204000026

**Test data** 4204000026, International Payment R15 000

**Steps**
1. Run the reset script
2. POST the transaction

**Expected result**
- 201 Flagged, INTL_HIGH_RISK observed 15000

**Bruno** WM04/07 MAN Manual precondition/TC-FRD-014 to 016 rule switches

## TC-ALR-001 One OPEN alert per flagged transaction
US-11, TCO-US11-01 | Priority High | Decision table | Bruno and DBeaver | Verdict Last step

**Preconditions** Account 4204000027

**Test data** 4204000027, EFT Payment R40 000

**Steps**
1. POST the transaction
2. Run Q-ALR-001 with the reference

**Expected result**
- 201 Flagged, alert.alertStatus OPEN
- Exactly one fraud_alert row for the reference

**Bruno** WM04/03 ALR Alerts

## TC-ALR-002 One alert rule row per broken rule
US-11, TCO-US11-02 | Priority High | Decision table | Bruno and DBeaver | Verdict Last step

**Preconditions** Account 4204000028

**Test data** 4204000028, International Payment R30 000

**Steps**
1. POST the transaction
2. Run Q-ALR-002

**Expected result**
- 201 Flagged, High, rules HIGH_AMOUNT 30000 and INTL_HIGH_RISK 30000
- Two fraud_alert_rule rows with observed_value 30000.00

**Bruno** WM04/03 ALR Alerts

## TC-ALR-003 0, 1, 2 and 3 breaches give Low, Medium, High, High
US-11, TCO-US11-03 | Priority High | Decision table | Bruno | Verdict Last step

**Preconditions** Account 4204000029 with no history

**Test data** 4204000029, five Durban R100 at 0 to 8 minutes, then Cape Town R25 000.01 at 10 minutes

**Steps**
1. POST step 1 (no breach)
2. POST steps 2 to 5
3. POST step 6 breaking VEL_LIMIT, LOC_MISMATCH and HIGH_AMOUNT

**Expected result**
- Step 1 Success, Low
- Step 6 Flagged, High, three rules with VEL_LIMIT 6, LOC_MISMATCH 2, HIGH_AMOUNT 25000.01
- One and two breaches are proved by TC-FRD-009 and TC-ALR-002

**Bruno** WM04/03 ALR Alerts/TC-ALR-003 three breaches

## TC-ALR-004 WARN log line names the alert and rules
US-11, TCO-US11-04 | Priority High | Log verification | Run log | Verdict Last step

**Preconditions** App started with LOGGING_FILE_NAME set (C-13). TC-ALR-002 passed

**Test data** Alert of TC-ALR-002

**Steps**
1. Open the run log file
2. Search for FRAUD ALERT and the reference of TC-ALR-002

**Expected result**
- One WARN line FRAUD ALERT n raised for transaction SB... on account ..., risk High, rules [HIGH_AMOUNT, INTL_HIGH_RISK]

## TC-ALR-005 Clean transaction leaves no alert
US-11, TCO-US11-05 | Priority High | Equivalence partitions | Bruno and DBeaver | Verdict Last step

**Preconditions** Account 4204000030

**Test data** 4204000030, EFT Payment R500

**Steps**
1. POST the transaction
2. Run Q-ALR-005

**Expected result**
- 201 Success, alert null
- No fraud_alert row for the reference

**Bruno** WM04/03 ALR Alerts

## TC-ALR-006 OPEN queue oldest first, at most 100
US-12, TCO-US12-01 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** At least one OPEN alert (TC-ALR-001)

**Test data** status OPEN

**Steps**
1. GET /api/v1/alerts?status=OPEN

**Expected result**
- 200, every alert OPEN, raisedAt ascending, at most 100

**Bruno** WM04/03 ALR Alerts

## TC-ALR-007 Each alert shows reference, risk and rules
US-12, TCO-US12-02 | Priority Medium | Equivalence partitions | Bruno | Verdict Last step

**Preconditions** TC-ALR-001 passed

**Test data** Alert of TC-ALR-001

**Steps**
1. GET the OPEN queue
2. Find the alert of TC-ALR-001

**Expected result**
- The alert shows transactionReference, riskLevel and rules with ruleCode HIGH_AMOUNT

**Bruno** WM04/03 ALR Alerts

## TC-ALR-008 Status filter returns only that status
US-12, TCO-US12-03 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Alert A INVESTIGATING (TC-ALR-010)

**Test data** status INVESTIGATING

**Steps**
1. GET /api/v1/alerts?status=INVESTIGATING

**Expected result**
- 200, every alert INVESTIGATING, alert A listed

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-009 Unknown status value returns 400
US-12, TCO-US12-04 | Priority Low | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** None

**Test data** status PENDING

**Steps**
1. GET /api/v1/alerts?status=PENDING

**Expected result**
- 400 VALIDATION_FAILED naming status, message lists the four valid values

**Bruno** WM04/03 ALR Alerts

## TC-ALR-010 Assign sets assigned_to and INVESTIGATING
US-13, TCO-US13-01 | Priority Medium | State transition | Bruno and DBeaver | Verdict Last step

**Preconditions** Setup requests created OPEN alerts A, B and C

**Test data** Alert A, username analyst.one

**Steps**
1. PATCH /api/v1/alerts/{A}/assign
2. Run Q-ALR-010

**Expected result**
- 200, alertStatus INVESTIGATING, assignedTo analyst.one
- fraud_alert row shows the analyst id and INVESTIGATING

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-011 Unknown username returns 404
US-13, TCO-US13-02 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert B OPEN

**Test data** analyst.nine

**Steps**
1. PATCH assign on alert B

**Expected result**
- 404 USER_NOT_FOUND, alert B still OPEN

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-012 User who is not an analyst returns 422
US-13, TCO-US13-03 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert B OPEN

**Test data** ops.admin (role ADMIN)

**Steps**
1. PATCH assign on alert B

**Expected result**
- 422 USER_NOT_ANALYST

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-013 Assigning a closed alert returns 422
US-13, TCO-US13-04 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert A CLOSED_FRAUD

**Test data** analyst.two

**Steps**
1. PATCH assign on alert A

**Expected result**
- 422 ALERT_ALREADY_CLOSED

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-014 Assign on an unknown alert returns 404
US-13, TCO-US13-05 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Alert 999999 does not exist

**Test data** id 999999, analyst.one

**Steps**
1. PATCH assign on 999999

**Expected result**
- 404 ALERT_NOT_FOUND

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-015 Close as CLOSED_FRAUD sets resolved_at
US-14, TCO-US14-01 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert A INVESTIGATING

**Test data** outcome CLOSED_FRAUD

**Steps**
1. PATCH /api/v1/alerts/{A}/close

**Expected result**
- 200, alertStatus CLOSED_FRAUD, resolvedAt set

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-016 Close as CLOSED_FALSE_POSITIVE sets resolved_at
US-14, TCO-US14-02 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert B OPEN, never assigned

**Test data** outcome CLOSED_FALSE_POSITIVE

**Steps**
1. PATCH close on alert B

**Expected result**
- 200, CLOSED_FALSE_POSITIVE, resolvedAt set, assignedTo null

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-017 Closing a closed alert returns 422
US-14, TCO-US14-03 | Priority Medium | State transition | Bruno | Verdict Single step

**Preconditions** Alert B closed

**Test data** outcome CLOSED_FRAUD

**Steps**
1. PATCH close on alert B again

**Expected result**
- 422 ALERT_ALREADY_CLOSED

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-018 Invalid outcome returns 400
US-14, TCO-US14-04 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Alert C OPEN

**Test data** outcome RESOLVED

**Steps**
1. PATCH close on alert C with RESOLVED

**Expected result**
- 400 VALIDATION_FAILED naming outcome, alert C still OPEN

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-ALR-019 Close on an unknown alert returns 404
US-14, TCO-US14-05 | Priority Medium | Equivalence partitions | Bruno | Verdict Single step

**Preconditions** Alert 999999 does not exist

**Test data** id 999999

**Steps**
1. PATCH close on 999999

**Expected result**
- 404 ALERT_NOT_FOUND

**Bruno** WM04/03 ALR Alerts/TC-ALR-010 to 019 alert life cycle

## TC-AUD-001 One audit row per new transaction
US-15, TCO-US15-01 | Priority High | Data verification | DBeaver | Verdict Single step

**Preconditions** TC-TXN-001 passed

**Test data** Reference of TC-TXN-001

**Steps**
1. Run Q-AUD-001

**Expected result**
- One row, entity_name bank_transaction, action INSERT, new_value amountZar 1500.50

## TC-AUD-002 One audit row per new alert
US-15, TCO-US15-02 | Priority High | Data verification | DBeaver | Verdict Single step

**Preconditions** TC-ALR-001 passed

**Test data** Alert of TC-ALR-001

**Steps**
1. Run Q-AUD-002

**Expected result**
- One row, entity_name fraud_alert, action INSERT, new_value alertStatus OPEN

## TC-AUD-003 One audit row per alert status change
US-15, TCO-US15-03 | Priority High | Data verification | DBeaver | Verdict Single step

**Preconditions** Life cycle folder passed

**Test data** Alerts A and B

**Steps**
1. Run Q-AUD-003

**Expected result**
- Alert A has INSERT, UPDATE OPEN to INVESTIGATING, UPDATE INVESTIGATING to CLOSED_FRAUD. Alert B has INSERT and UPDATE OPEN to CLOSED_FALSE_POSITIVE

## TC-AUD-004 user_id NULL for system actions
US-15, TCO-US15-04 | Priority High | Data verification | DBeaver | Verdict Single step

**Preconditions** TC-AUD-003 passed

**Test data** Alerts A and B

**Steps**
1. Run Q-AUD-004

**Expected result**
- Every INSERT row has user_id NULL. Assign and close of A carry analyst.one. Close of B has user_id NULL

## TC-AUD-005 Audit count matches the changes made
US-15, TCO-US15-05 | Priority High | Data verification | DBeaver | Verdict Single step

**Preconditions** wm04_test reset at the start of the cycle and folders 01 to 03 run

**Test data** All rows written in the cycle

**Steps**
1. Run Q-AUD-005 and compare with the execution log

**Expected result**
- audit_rows equals new_transactions plus new_alerts plus alert_updates, and alert_updates equals the successful assign and close requests in the execution log

## TC-ERR-001 Error bodies for 400, 404, 405, 415 and 422
US-16, TCO-US16-01 | Priority High | Error guessing | Bruno | Verdict Single step

**Preconditions** None

**Test data** One request per status

**Steps**
1. Send each of the five requests

**Expected result**
- Each status with its code
- Every body has timestamp, status, code, message and fieldErrors

**Bruno** WM04/04 ERR Errors

## TC-ERR-002 No stack trace or class name in any response
US-16, TCO-US16-02 | Priority High | Error guessing | Bruno | Verdict Every step

**Preconditions** None

**Test data** The five requests of TC-ERR-001 plus a body that is not JSON

**Steps**
1. Send each request
2. Search each body

**Expected result**
- No body contains Exception, za.co.mindworx, springframework or a stack line

**Bruno** WM04/04 ERR Errors

## TC-ERR-003 Unexpected error gives a safe 500 body
US-16, TCO-US16-03 | Priority High | Error guessing | Bruno | Verdict Last step

**Preconditions** App running. Stop the postgresql-x64-16 service in Windows Services, start it again after the test

**Test data** 4204000032, EFT Payment R10

**Steps**
1. Stop PostgreSQL
2. POST the transaction
3. Start PostgreSQL and check health is UP again

**Expected result**
- 500 INTERNAL_ERROR, message An unexpected error occurred, no details in the body
- Health returns UP after PostgreSQL starts

**Bruno** WM04/07 MAN Manual precondition

## TC-NFR-001 NFR-01 baseline, 50 sequential requests
NFR-01, NFR-01 | Priority High | Measurement | JMeter | Verdict Last step

**Preconditions** App warmed up, other programs closed

**Test data** WM04_NFR01_Baseline.jmx, 1 thread, 50 loops

**Steps**
1. Run the plan in non GUI mode
2. Open the HTML report

**Expected result**
- 50 of 50 passed, p95 under 500 ms

## TC-NFR-002 Database password only from DB_PASSWORD
NFR-04, NFR-04 | Priority Medium | Configuration check | VS Code and Git | Verdict Last step

**Preconditions** Repository at the build under test

**Test data** application.yml, git history

**Steps**
1. Open application.yml
2. Run git log -p and search for password values

**Expected result**
- password is ${DB_PASSWORD} with no default
- No password value in any commit

## TC-NFR-003 Application connects as wm03_app
NFR-05, NFR-05 | Priority Medium | Configuration check | DBeaver | Verdict Single step

**Preconditions** App running

**Test data** pg_stat_activity

**Steps**
1. Run Q-NFR-003

**Expected result**
- Every application connection to wm04_test uses wm03_app, none uses postgres

## TC-NFR-004 API versioned under /api/v1
NFR-07, NFR-07 | Priority Medium | Configuration check | Bruno | Verdict Single step

**Preconditions** None

**Test data** POST /transactions without /api/v1

**Steps**
1. POST to the unversioned path

**Expected result**
- 404 NOT_FOUND

**Bruno** WM04/05 NFR Configuration

## TC-NFR-005 Health reports UP
NFR-08, NFR-08 | Priority Medium | Configuration check | Bruno | Verdict Single step

**Preconditions** App and PostgreSQL running

**Test data** GET /actuator/health

**Steps**
1. GET health

**Expected result**
- 200, status UP

**Bruno** WM04/05 NFR Configuration

## TC-NFR-006 Other Actuator endpoints not exposed
NFR-08, NFR-08 | Priority Medium | Configuration check | Bruno | Verdict Single step

**Preconditions** None

**Test data** /actuator/env, beans, metrics, info, heapdump

**Steps**
1. GET each path

**Expected result**
- Each returns 404

**Bruno** WM04/05 NFR Configuration

## TC-PERF-001 Load, 20 users for 10 minutes
PERF-01, PERF-01 | Priority High | Load profile | JMeter | Verdict Last step

**Preconditions** wm04_test reset, app warmed up, other programs closed

**Test data** WM04_PERF01_Load.jmx, 20 threads, 600 s, 1 s think time, accounts from wm04_load_accounts.csv

**Steps**
1. Run in non GUI mode with the HTML report
2. Read p95, error rate and throughput

**Expected result**
- p95 under 500 ms
- No unexpected errors
- Throughput recorded

## TC-PERF-002 Stress, 10 to 50 users
PERF-02, PERF-02 | Priority Medium | Load profile | JMeter | Verdict Last step

**Preconditions** As TC-PERF-001

**Test data** WM04_PERF02_Stress.jmx, 10 more threads every 2 minutes up to 50

**Steps**
1. Run in non GUI mode
2. Plot p95 per step

**Expected result**
- Step where p95 passes 500 ms recorded
- No 500 responses
- Health UP after the run

## TC-PERF-003 Burst of 10 on one account
PERF-03, PERF-03 | Priority High | Load profile | JMeter and DBeaver | Verdict Last step

**Preconditions** Burst account 4204100999 with no history

**Test data** WM04_PERF03_Burst.jmx, 10 threads released together, same account and the same transactionDate

**Steps**
1. Run the plan
2. Run Q-PERF-003

**Expected result**
- 10 of 10 give 201
- Exactly 5 Success and 5 Flagged
- VEL_LIMIT observed values are 6, 7, 8, 9 and 10, each once

## TC-SEC-001 Passive scan of all API traffic
SEC-01, SEC-01 | Priority Medium | Scan | ZAP | Verdict Last step

**Preconditions** ZAP proxy on 8090, Bruno proxy set to 127.0.0.1 8090

**Test data** Folders 01 to 06 of the WM04 collection

**Steps**
1. Run the folders through the proxy
2. Review ZAP alerts

**Expected result**
- No unresolved High or Medium alert

## TC-SEC-002 Active scan of recorded requests
SEC-02, SEC-02 | Priority Medium | Scan | ZAP | Verdict Last step

**Preconditions** TC-SEC-001 done, wm04_test only

**Test data** Sites tree from TC-SEC-001

**Steps**
1. Run Active Scan on localhost 8080
2. Export the HTML report

**Expected result**
- No High alert
- Medium alerts raised as defects

## TC-SEC-003 No extra endpoints found
SEC-03, SEC-03 | Priority Medium | Scan | ZAP | Verdict Single step

**Preconditions** TC-SEC-002 done

**Test data** ZAP Sites tree

**Steps**
1. Review the Sites tree

**Expected result**
- Only /api/v1 paths and /actuator/health answer with 2xx

## TC-SEC-004 No error disclosure
SEC-04, SEC-04 | Priority High | Scan | ZAP | Verdict Single step

**Preconditions** TC-SEC-002 done

**Test data** ZAP alerts

**Steps**
1. Filter alerts for Application Error Disclosure and Information Disclosure

**Expected result**
- None raised

## TC-SEC-005 Injection strings refused without data change
SEC-05, SEC-05 | Priority Medium | Error guessing | Bruno and DBeaver | Verdict Every step

**Preconditions** Note the location row count (Q-SEC-005)

**Test data** accountNumber 4204000001' OR '1'='1, city Durban'; DROP TABLE location;--, reference SB200000' OR '1'='1

**Steps**
1. POST with the account injection
2. POST with the city injection
3. GET with the reference injection
4. Run Q-SEC-005 again

**Expected result**
- 400 naming accountNumber
- 422 UNKNOWN_CITY
- 404 TRANSACTION_NOT_FOUND
- location still has 7 rows

**Bruno** WM04/06 SEC Security

## TC-SEC-006 Oversized text refused
SEC-06, SEC-06 | Priority Medium | Error guessing | Bruno | Verdict Single step

**Preconditions** None

**Test data** city of 5 000 characters, transactionType of 1 000 characters

**Steps**
1. POST the request

**Expected result**
- 400 VALIDATION_FAILED naming city and transactionType, never 500

**Bruno** WM04/06 SEC Security

## TC-USA-001 Field errors are actionable
USA-01, USA-01 | Priority Low | Checklist | Bruno | Verdict Single step

**Preconditions** Responses saved from folders 01 and 04

**Test data** API usability checklist U1 to U9

**Steps**
1. Review every 400 body against checklist items U1 to U3

**Expected result**
- Each failed field named with a message a developer can act on

## TC-USA-002 Error codes are stable
USA-02, USA-02 | Priority Low | Checklist | Bruno | Verdict Single step

**Preconditions** Responses saved from folders 01, 03 and 04

**Test data** API usability checklist U1 to U9

**Steps**
1. Review every 4xx code against checklist items U4 to U6

**Expected result**
- Same failure gives the same code, codes are upper case text

## TC-USA-003 Response naming is consistent
USA-03, USA-03 | Priority Low | Checklist | Bruno | Verdict Single step

**Preconditions** Responses saved from folders 01 and 03

**Test data** API usability checklist U1 to U9

**Steps**
1. Review every 2xx body against checklist items U7 to U9

**Expected result**
- Same field names and formats across endpoints, dates in one format
