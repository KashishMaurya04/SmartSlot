# SmartSlot — Scheduling Feasibility Report

## Scope

This report covers the **primary weekly academic dataset** prepared for Stage 2D. It is a feasibility engineering artifact, not a production solver result.

## Weekly demand summary

### By batch

| Batch | Weekly occupied periods |
|---|---:|
| MCA-S1-A | 13 |
| MCA-S3-A | 12 |
| CS-S1-A | 12 |
| CS-S3-A | 13 |
| IT-S3-A | 13 |

All five batches are well below the 35-period weekly ceiling.

### By assigned faculty in the witness

| Faculty | Witness periods | Max allowed |
|---|---:|---:|
| FAC001 | 5 | 18 |
| FAC002 | 5 | 20 |
| FAC003 | 2 | 18 |
| FAC004 | 2 | 16 |
| FAC005 | 3 | 18 |
| FAC006 | 3 | 20 |
| FAC007 | 5 | 18 |
| FAC008 | 4 | 16 |
| FAC009 | 3 | 20 |
| FAC010 | 8 | 18 |
| FAC011 | 5 | 16 |
| FAC012 | 5 | 18 |
| FAC013 | 3 | 20 |
| FAC014 | 5 | 16 |
| FAC015 | 5 | 18 |

No faculty load exceeds configured capacity.

### By room type

| Room type | Weekly occupied periods |
|---|---:|
| CLASSROOM | 53 |
| LABORATORY | 10 |

Weekly room-period capacity:

- Classrooms: 5 x 35 = 175
- Laboratories: 3 x 35 = 105

Demand is comfortably below aggregate capacity.

## Practical-session feasibility

Practical requirements use only contiguous legal windows:

| Requirement | Batch | Faculty | Room | Window |
|---|---|---|---|---|
| R02 | MCA-S1-A Java Lab | FAC001 | LAB201 | Wed P1-P2 |
| R07 | MCA-S3-A DBMS Lab | FAC002 | LAB202 | Tue P5-P6 |
| R12 | CS-S1-A DSA Lab | FAC007 | LAB203 | Tue P5-P6 |
| R19 | CS-S3-A Web Lab | FAC011 | LAB202 | Tue P1-P2 |
| R24 | IT-S3-A Python Lab | FAC008 | LAB201 | Tue P5-P6 |

No practical crosses lunch or a day boundary.

## Constructive witness

Witness artifact:

`database/fixtures/feasibility/primary_dataset_witness.csv`

Offline validator:

`database/fixtures/feasibility/validate_primary_dataset_witness.ps1`

Validation result from local execution:

- Required occupied periods: **63**
- Witness rows: **63**
- Requirement count: **25**
- Validation errors: **0**
- Witness valid: **TRUE**

The validator checks:

- Every required occurrence is scheduled
- No extra periods exist
- Multi-period continuity and period offsets
- Batch, faculty, and room non-overlap
- Faculty qualification
- Assigned-faculty policy
- Room type and room capacity
- Faculty availability against the explicit availability matrix
- Faculty load against max weekly periods

## What this proves

The witness proves that the **specific Stage 2D primary weekly dataset is constructively feasible** under the validated hard constraints modeled by the witness validator.

## What this does not prove

- It does **not** prove the future production scheduling engine works.
- It does **not** prove optimality.
- It does **not** replace Stage 2G behavioral database integration testing.
- It does **not** simulate date-specific leave substitutions in live timetable rows.
- The witness CSV is an external feasibility artifact and was **not** inserted into `timetable_entries`.

## Stage 2D database outcome

The corresponding seed dataset has been committed and independently verified (687 records). Feasibility witness validation remains offline evidence only.
