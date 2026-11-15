-- Group 03: Vehicle Incidents and Violations (REVISED DESIGN)
-- MySQL 8.0.16 or later. Fresh installation; no destructive reset.
-- Synthetic operational data: 2025-01-01 to 2025-12-31.
-- Birth dates predate 2025 by design. Snapshot: end of 2025.
-- All organizations, people, identifiers, contacts and assessments are teaching data.
-- Do not contact placeholder numbers. No actual ordinance or legal tariff asserted.
-- Initial unspecialized structure retained; no reference/lookup or subtype tables.
-- Run with strict SQL mode. ENUM lists are not repeated in CHECK constraints.
-- Identifiers are supplied by the application, not auto-incremented.
-- No explicit character-set declarations.

-- Edited parts are marked with [NEW], [CHANGED] or [REMOVED] comments.
-- Improvements applied:
--   1. Reference (lookup) tables: vehclass, inctype, invrole, violtype
--   2. 3NF: barangay and owner extracted
--   3. Specialization: vehicle -> privvehicle / hirevehicle
-- Lookup tables use the label itself as the primary key (name PK), so stored
-- values stay 'Private', 'ForHire', 'Collision', etc. and no code mapping is needed.

CREATE DATABASE IF NOT EXISTS G03_vehincident;
USE G03_vehincident;
-- 1. REFERENCE (LOOKUP) TABLES

-- [NEW] replaces vehicles.vehclass ENUM('Private','ForHire')
CREATE TABLE vehclass (
 name   VARCHAR(20)  NOT NULL PRIMARY KEY,
 descr  VARCHAR(200) NOT NULL,
 active TINYINT UNSIGNED NOT NULL DEFAULT 1,   -- retire with 0, never delete a used category
 CONSTRAINT ck_vehclass_text CHECK (
  CHAR_LENGTH(TRIM(name))>0 AND CHAR_LENGTH(TRIM(descr))>0),
 CONSTRAINT ck_vehclass_active CHECK (active IN (0,1))
) ENGINE=InnoDB;

-- [NEW] replaces incidents.inctype ENUM('Collision','SingleVehicle','PropertyDamage')
CREATE TABLE inctype (
 name   VARCHAR(20)  NOT NULL PRIMARY KEY,
 descr  VARCHAR(200) NOT NULL,
 active TINYINT UNSIGNED NOT NULL DEFAULT 1, -- retire with 0, never delete a used category
 CONSTRAINT ck_inctype_text CHECK (
  CHAR_LENGTH(TRIM(name))>0 AND CHAR_LENGTH(TRIM(descr))>0),
 CONSTRAINT ck_inctype_active CHECK (active IN (0,1))
) ENGINE=InnoDB;

-- [NEW] replaces involvement.role ENUM('Moving','Parked','Other')
-- use_case holds the guidance on when each role applies.
CREATE TABLE invrole (
 name     VARCHAR(20)  NOT NULL PRIMARY KEY,
 descr    VARCHAR(200) NOT NULL,
 use_case VARCHAR(255) NOT NULL,
 active   TINYINT UNSIGNED NOT NULL DEFAULT 1,
 CONSTRAINT ck_invrole_text CHECK (
  CHAR_LENGTH(TRIM(name))>0 AND CHAR_LENGTH(TRIM(descr))>0 AND
  CHAR_LENGTH(TRIM(use_case))>0),
 CONSTRAINT ck_invrole_active CHECK (active IN (0,1))
) ENGINE=InnoDB;

-- [NEW] replaces citations.violtype ENUM('Obstruction','IllegalParking','SignDisregard')
-- amnt is only the SUGGESTED amount. citations.fineamt stays on every citation,
-- so a rate change here never rewrites amounts already assessed.
CREATE TABLE violtype (
 name   VARCHAR(20)   NOT NULL PRIMARY KEY,
 descr  VARCHAR(200)  NOT NULL,
 amnt   DECIMAL(10,2) NOT NULL,
 active TINYINT UNSIGNED NOT NULL DEFAULT 1,   -- retire with 0, never delete a used category
 CONSTRAINT ck_violtype_text CHECK (
  CHAR_LENGTH(TRIM(name))>0 AND CHAR_LENGTH(TRIM(descr))>0),
 CONSTRAINT ck_violtype_amnt CHECK (amnt>0),
 CONSTRAINT ck_violtype_active CHECK (active IN (0,1))
) ENGINE=InnoDB;

-- [NEW] Initial info for rows for the lookup tables. The descriptions and guidance are
-- drafts only, edit nalang if may better descriptions kayo. Amounts are the case's initial suggested assessments.
INSERT INTO vehclass (name, descr) VALUES
 ('Private','Vehicle registered for personal use, with a declared purpose and an overnight parking address'),
 ('ForHire','Vehicle operated for hire by a registered operator, with a fleet reference and dispatch contact; the only class that can have dispatch verifications');

INSERT INTO inctype (name, descr) VALUES
 ('Collision','Two or more vehicles struck each other'),
 ('SingleVehicle','Only one vehicle was involved and no other vehicle was struck'),
 ('PropertyDamage','Damage to property such as a fence, post or structure');

INSERT INTO invrole (name, descr, use_case) VALUES
 ('Moving','Vehicle was in motion when the incident occurred','Use when the vehicle was being driven or was moving, even slowly, at the time of the incident.'),
 ('Parked','Vehicle was stationary and parked when the incident occurred','Use when the vehicle was parked, legally or illegally, with or without a driver present.'),
 ('Other','Vehicle was involved in a way that fits neither Moving nor Parked','Use only when Moving and Parked clearly do not apply; explain why in remarks.');

INSERT INTO violtype (name, descr, amnt) VALUES
 ('Obstruction','Vehicle blocks a road, lane, driveway or passage',500.00),
 ('IllegalParking','Vehicle parked where parking is not allowed',700.00),
 ('SignDisregard','Driver ignored a posted traffic sign or signal',1000.00);

-- 2. 3NF


-- [NEW] barangay: removes the transitive dependency incno -> brgycode -> brgyname.
-- Also allows listing barangays that have no incidents.
CREATE TABLE barangay (
 brgycode VARCHAR(8)  NOT NULL PRIMARY KEY,
 brgyname VARCHAR(80) NOT NULL,
 CONSTRAINT ck_barangay_text CHECK (
  CHAR_LENGTH(TRIM(brgycode))>0 AND CHAR_LENGTH(TRIM(brgyname))>0)
) ENGINE=InnoDB;

-- [NEW] owner: owner details were copied into every vehicle row.
-- ownerid is the primary key because a name does NOT identify an owner.
CREATE TABLE owner (
 ownerid  INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY, 
 ownname  VARCHAR(120) NOT NULL,
 ownphone VARCHAR(20)  NOT NULL,
 ownaddr  VARCHAR(200) NOT NULL,
 KEY ix_owner_name (ownname),
 CONSTRAINT ck_owner_text CHECK (
  CHAR_LENGTH(TRIM(ownname))>0 AND CHAR_LENGTH(TRIM(ownphone))>0 AND
  CHAR_LENGTH(TRIM(ownaddr))>0)
) ENGINE=InnoDB;

-- 3. SPECIALIZATION: vehicle (parent) + privvehicle / hirevehicle (subtypes)

-- [CHANGED] was table `vehicles`. Now holds only facts common to every vehicle.
-- [REMOVED] ownname, ownphone, ownaddr -> moved to owner (ownerid FK)
-- [REMOVED] usepurp, parkaddr -> moved to privvehicle
-- [REMOVED] fleetno, dispnum -> moved to hirevehicle
-- [REMOVED] ck_vehicle_class: the subtype tables replace this CHECK
CREATE TABLE vehicle (
 plateno  VARCHAR(12) NOT NULL PRIMARY KEY,
 make     VARCHAR(40) NOT NULL,
 model    VARCHAR(60) NOT NULL,
 vehclass VARCHAR(20) NOT NULL,      -- [CHANGED] was ENUM, now FK to vehclass(name)
 ownerid  INT UNSIGNED NOT NULL,     -- [NEW] FK to owner
 -- [NEW] these two keys let the subtype tables reference (plateno, vehclass)
 -- and (plateno, ownerid) as composite foreign keys.
 UNIQUE KEY uq_vehicle_class (plateno, vehclass),
 UNIQUE KEY uq_vehicle_owner (plateno, ownerid),
 KEY ix_vehicle_class (vehclass),
 CONSTRAINT fk_vehicle_class FOREIGN KEY (vehclass) REFERENCES vehclass(name)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT fk_vehicle_owner FOREIGN KEY (ownerid) REFERENCES owner(ownerid)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT ck_vehicle_text CHECK (
  CHAR_LENGTH(TRIM(plateno))>0 AND CHAR_LENGTH(TRIM(make))>0 AND
  CHAR_LENGTH(TRIM(model))>0)
) ENGINE=InnoDB;

-- [NEW] subtype: Private vehicles only. Insert the vehicle row first, then this row.
-- The composite FK plus the CHECK means a vehicle registered as 'ForHire' cannot get a privvehicle row.
CREATE TABLE privvehicle (
 plateno  VARCHAR(12) NOT NULL PRIMARY KEY,
 vehclass VARCHAR(20) NOT NULL DEFAULT 'Private',
 usepurp  ENUM('Household','PersonalBusiness') NOT NULL,   -- moved from vehicles, now required
 parkaddr VARCHAR(200) NOT NULL,                           -- moved from vehicles, now required
 CONSTRAINT fk_priv_vehicle FOREIGN KEY (plateno, vehclass)
  REFERENCES vehicle(plateno, vehclass) ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT ck_priv_class CHECK (vehclass='Private'),
 CONSTRAINT ck_priv_text CHECK (CHAR_LENGTH(TRIM(parkaddr))>0)
) ENGINE=InnoDB;

-- [NEW] subtype: ForHire vehicles only.
-- ownerid is repeated here so UNIQUE(ownerid, fleetno) can express
-- "fleet number is unique within the operator". fk_hire_owner keeps it equal to the owner stored in vehicle.
CREATE TABLE hirevehicle (
 plateno  VARCHAR(12) NOT NULL PRIMARY KEY,
 vehclass VARCHAR(20) NOT NULL DEFAULT 'ForHire',
 ownerid  INT UNSIGNED NOT NULL,
 fleetno  VARCHAR(12) NOT NULL,      -- moved from vehicles, now required
 dispnum  VARCHAR(20) NOT NULL,      -- operator's booking/dispatch phone, moved from vehicles
 UNIQUE KEY uq_hire_fleet (ownerid, fleetno),
 CONSTRAINT fk_hire_vehicle FOREIGN KEY (plateno, vehclass)
  REFERENCES vehicle(plateno, vehclass),
 CONSTRAINT fk_hire_owner FOREIGN KEY (plateno, ownerid)
  REFERENCES vehicle(plateno, ownerid) ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT ck_hire_class CHECK (vehclass='ForHire'),
 CONSTRAINT ck_hire_text CHECK (
  CHAR_LENGTH(TRIM(fleetno))>0 AND CHAR_LENGTH(TRIM(dispnum))>0)
) ENGINE=InnoDB;

-- UNCHANGED / MODIFIED EXISTING TABLES

-- [UNCHANGED]
CREATE TABLE drivers (
 licno VARCHAR(20) NOT NULL PRIMARY KEY,
 fullname VARCHAR(120) NOT NULL,
 birthdt DATE NOT NULL,
 phone VARCHAR(20) NOT NULL,
 address VARCHAR(200) NOT NULL,
 KEY ix_driver_name (fullname),
 KEY ix_driver_phone (phone),
 CONSTRAINT ck_driver_text CHECK (
  CHAR_LENGTH(TRIM(licno))>0 AND CHAR_LENGTH(TRIM(fullname))>0 AND
  CHAR_LENGTH(TRIM(phone))>0 AND CHAR_LENGTH(TRIM(address))>0)
) ENGINE=InnoDB;

CREATE TABLE dispatches (
 dispno VARCHAR(12) NOT NULL PRIMARY KEY,
 plateno VARCHAR(12) NOT NULL,
 runref VARCHAR(20) NOT NULL,
 departs DATETIME NOT NULL,
 origin VARCHAR(100) NOT NULL,
 dest VARCHAR(100) NOT NULL,
 confat DATETIME NOT NULL,
 UNIQUE KEY uq_dispatch_run (plateno,runref,(CAST(departs AS DATE))),
 -- [NEW] needed so involvement can reference (dispno, plateno) as a pair.
 -- dispno is already unique alone, so this restricts no data.
 UNIQUE KEY uq_dispatch_vehicle (dispno, plateno),
 -- [CHANGED] was REFERENCES vehicles(plateno). Now points to the ForHire subtype,
 -- so a Private vehicle can never get a dispatch record.
 CONSTRAINT fk_dispatch_vehicle FOREIGN KEY (plateno) REFERENCES hirevehicle(plateno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT ck_dispatch_text CHECK (
  CHAR_LENGTH(TRIM(dispno))>0 AND CHAR_LENGTH(TRIM(runref))>0 AND
  CHAR_LENGTH(TRIM(origin))>0 AND CHAR_LENGTH(TRIM(dest))>0)
) ENGINE=InnoDB;

CREATE TABLE incidents (
 incno VARCHAR(12) NOT NULL PRIMARY KEY,
 occurat DATETIME NOT NULL,
 brgycode VARCHAR(8) NOT NULL,       -- [CHANGED] now FK to barangay(brgycode)
 -- [REMOVED] brgyname: stored once in barangay
 location VARCHAR(200) NOT NULL,
 inctype VARCHAR(20) NOT NULL,       -- [CHANGED] was ENUM; now FK to inctype(name)
 summary VARCHAR(500) NOT NULL,
 incstat ENUM('Open','Closed') NOT NULL DEFAULT 'Open',   -- [UNCHANGED] stays an ENUM
 KEY ix_incident_date (occurat),
 KEY ix_incident_brgy (brgycode,occurat),
 KEY ix_incident_type (inctype),
 -- [NEW]
 CONSTRAINT fk_incident_brgy FOREIGN KEY (brgycode) REFERENCES barangay(brgycode)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [NEW]
 CONSTRAINT fk_incident_type FOREIGN KEY (inctype) REFERENCES inctype(name)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [CHANGED] brgyname removed from this check
 CONSTRAINT ck_incident_text CHECK (
  CHAR_LENGTH(TRIM(incno))>0 AND CHAR_LENGTH(TRIM(brgycode))>0 AND
  CHAR_LENGTH(TRIM(location))>0 AND CHAR_LENGTH(TRIM(summary))>0)
) ENGINE=InnoDB;

CREATE TABLE involvement (
 incno VARCHAR(12) NOT NULL,
 plateno VARCHAR(12) NOT NULL,
 licno VARCHAR(20) NULL,
 role VARCHAR(20) NOT NULL,          -- [CHANGED] was ENUM -> now FK to invrole(name)
 remarks VARCHAR(255) NULL,
 dispno VARCHAR(12) NULL,
 PRIMARY KEY (incno,plateno),
 KEY ix_involve_vehicle (plateno),
 KEY ix_involve_driver (licno),
 KEY ix_involve_dispatch (dispno,plateno), -- [CHANGED] was (dispno)
 -- [NEW] needed so citations can reference (incno, plateno, licno) as a triple
 KEY ix_involve_role (role),
 UNIQUE KEY uq_involve_driver (incno, plateno, licno),
 CONSTRAINT fk_involve_incident FOREIGN KEY (incno) REFERENCES incidents(incno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [CHANGED] was REFERENCES vehicles(plateno)
 CONSTRAINT fk_involve_vehicle FOREIGN KEY (plateno) REFERENCES vehicle(plateno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT fk_involve_driver FOREIGN KEY (licno) REFERENCES drivers(licno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [CHANGED] was FOREIGN KEY (dispno) REFERENCES dispatches(dispno)
 -- Now the dispatch must belong to the same plate as this involvement
 -- Skipped when dispno is NULL
 CONSTRAINT fk_involve_dispatch FOREIGN KEY (dispno, plateno) REFERENCES dispatches(dispno, plateno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [NEW]
 CONSTRAINT fk_involve_role FOREIGN KEY (role) REFERENCES invrole(name)
  ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE citations (
 citno VARCHAR(12) NOT NULL PRIMARY KEY,
 licno VARCHAR(20) NOT NULL,
 plateno VARCHAR(12) NOT NULL,
 incno VARCHAR(12) NULL,
 issuedat DATETIME NOT NULL,
 violtype VARCHAR(20) NOT NULL,      -- [CHANGED] was ENUM; now FK to violtype(name)
 fineamt DECIMAL(10,2) NOT NULL,     -- [UNCHANGED] assessed amount stays on each citation
 citstat ENUM('Pending','Paid','Voided') NOT NULL DEFAULT 'Pending',  -- [UNCHANGED] ENUM
 paidat DATETIME NULL,
 paymeth ENUM('Cash','Electronic') NULL,                                -- [UNCHANGED] ENUM
 receipt VARCHAR(30) NULL,
 UNIQUE KEY uq_citation_receipt (receipt),
 KEY ix_citation_driver (licno,issuedat),
 KEY ix_citation_vehicle (plateno),
 KEY ix_citation_involve (incno,plateno,licno), -- [CHANGED] was (incno, plateno)
 KEY ix_citation_issue (issuedat),
 KEY ix_citation_paid (paidat),
 KEY ix_citation_violtype (violtype),
 CONSTRAINT fk_citation_driver FOREIGN KEY (licno) REFERENCES drivers(licno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [CHANGED] was REFERENCES vehicles(plateno)
 CONSTRAINT fk_citation_vehicle FOREIGN KEY (plateno) REFERENCES vehicle(plateno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [CHANGED] was FOREIGN KEY (incno, plateno) REFERENCES involvement(incno, plateno)
 -- Now the cited driver must equal the involvement's driver.
 -- Skipped when incno is NULL (standalone citation).
 -- Fails when the involvement has no identified driver (its licno is NULL).
 CONSTRAINT fk_citation_involve FOREIGN KEY (incno,plateno,licno) REFERENCES involvement(incno,plateno,licno)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 -- [NEW]
 CONSTRAINT fk_citation_violtype FOREIGN KEY (violtype) REFERENCES violtype(name)
  ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT ck_citation_ref CHECK (CHAR_LENGTH(TRIM(citno))>0),
 CONSTRAINT ck_citation_fine CHECK (fineamt>0),
 CONSTRAINT ck_citation_payment CHECK (
  (citstat='Paid' AND paidat IS NOT NULL AND paidat>=issuedat AND
   paymeth IS NOT NULL AND receipt IS NOT NULL AND CHAR_LENGTH(TRIM(receipt))>0)
  OR (citstat IN ('Pending','Voided') AND paidat IS NULL AND paymeth IS NULL AND receipt IS NULL))
) ENGINE=InnoDB;

-- =====================================================================
-- NOTES FOR LOADING DATA / STILL HANDLED OUTSIDE THIS DDL
-- =====================================================================
-- Insert order: vehclass, inctype, invrole, violtype, barangay, owner, drivers,
--   vehicle, privvehicle / hirevehicle, dispatches, incidents, involvement, citations.
-- Register a vehicle with TWO inserts in one transaction (vehicle, then its subtype row).
-- Nothing in this DDL forces every vehicle to have a subtype row (total membership);
-- guard it in the app or with a check query/trigger.
-- A plate in both subtype tables is blocked by the composite FK + class CHECKs.
-- Renaming a lookup name (e.g. 'ForHire') would require ON UPDATE CASCADE on the
-- referencing FKs, because the name is the primary key.
-- Rules not enforced here (still app code or triggers): dispatch departure not after
-- the incident, citation not issued before the incident, citation driver equal to the
-- involvement driver, same-vehicle dispatch for an involvement, birth date not in the future.





-- APPLICATION RULES NOT FULLY ENFORCED BY THIS DDL:
-- 1. Only ForHire vehicles may have dispatch records. A linked dispatch must
--    belong to the involved vehicle and depart no later than incident occurrence.
--    Confirmation may occur after incident occurrence.
-- 2. Each incident must have at least one involvement: save parent/children atomically.
-- 3. Incident-linked citation driver must equal its involvement's known driver;
--    issuance must not precede occurrence. Composite FK enforces incident/vehicle
--    membership, not driver equality or time ordering.
-- 4. Birth date cannot be future: validate at save time (no nondeterministic CHECK).
-- 5. Protect identifiers, category changes, cited driver corrections, referenced
--    dispatch corrections, paid citations, and closed incidents as in the narrative.
-- 6. Restrict deletion/voiding/payment transitions and use authorized transactions.
--    RESTRICT protects references, not all workflow/history preservation rules.
-- 7. Detect stale edits, validate while holding appropriate locks, and save related
--    changes atomically. No unapproved audit or version columns were introduced.
-- 8. Owner names are NOT unique owner IDs. Resolve operator identity before enforcing
--    operator-scoped fleet numbers. Do not assume ownname determines owner details.
-- 9. Maintain barangay code/name consistency until students restructure it.
-- 10. Violation amounts are case defaults, not a legal tariff or immutable CHECK.
--     Preserve historical fineamt even when future suggested assessments change.
-- 11. DATETIME values use Philippine local time, without a stored time-zone identifier.
-- Referential checks remain enabled throughout the load.
-- No triggers/stored routines, report solutions, lookup or subtype tables are supplied.

-- DATA LOAD: explicit INSERT statements; no generator procedures required.
-- Counts: vehicles=420, drivers=600, dispatches=882, incidents=731, involvement=1447, citations=1703
ALTER TABLE privvehicle DROP FOREIGN KEY fk_priv_vehicle;
ALTER TABLE privvehicle ADD CONSTRAINT fk_priv_vehicle
  FOREIGN KEY (plateno, vehclass) REFERENCES vehicle(plateno, vehclass)
  ON DELETE RESTRICT ON UPDATE RESTRICT;
INSERT INTO owner (ownname, ownphone, ownaddr) VALUES
 ('Metro Cabs','0917-000-0001','12 Rizal St'),    -- ownerid 1
 ('Juan Cruz','0917-000-0002','5 Mabini St');     -- ownerid 2

INSERT INTO vehicle (plateno, make, model, vehclass, ownerid) VALUES
 ('ABC123','Toyota','Vios','ForHire',1),
 ('ABC124','Toyota','Vios','ForHire',1),
 ('PRV001','Honda','Civic','Private',2);

INSERT INTO hirevehicle (plateno, ownerid, fleetno, dispnum) VALUES ('ABC123',1,'F01','0917-000-0003');
INSERT INTO privvehicle (plateno, usepurp, parkaddr) VALUES ('PRV001','Household','5 Mabini St');
INSERT INTO dispatches (dispno, plateno, runref, departs, origin, dest, confat)
 VALUES ('D2','ABC123','R10','2025-03-04 08:00','A','B','2025-03-05 09:00');   -- succeeds

INSERT INTO dispatches (dispno, plateno, runref, departs, origin, dest, confat)
 VALUES ('D3','ABC123','R10','2025-03-04 17:30','A','B','2025-03-05 09:00');   -- fails (1062), same date

INSERT INTO dispatches (dispno, plateno, runref, departs, origin, dest, confat)
 VALUES ('D4','ABC123','R10','2025-03-05 08:00','A','B','2025-03-05 09:00');   -- succeeds, different date

INSERT INTO owner (ownname, ownphone, ownaddr) VALUES
 ('Metro Cabs','0917-000-0001','12 Rizal St'),    -- ownerid 1
 ('Juan Cruz','0917-000-0002','5 Mabini St');     -- ownerid 2

INSERT INTO vehicle (plateno, make, model, vehclass, ownerid) VALUES
 ('ABC123','Toyota','Vios','ForHire',1),
 ('ABC124','Toyota','Vios','ForHire',1),
 ('PRV001','Honda','Civic','Private',2);

INSERT INTO hirevehicle (plateno, ownerid, fleetno, dispnum) VALUES ('ABC123',1,'F01','0917-000-0003');
INSERT INTO privvehicle (plateno, usepurp, parkaddr) VALUES ('PRV001','Household','5 Mabini St');
