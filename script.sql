-- MySQL Workbench Forward Engineering

SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0;
SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0;
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';

-- -----------------------------------------------------
-- Schema mydb
-- -----------------------------------------------------
-- -----------------------------------------------------
-- Schema G03_vehincident
-- -----------------------------------------------------
DROP SCHEMA IF EXISTS `G03_vehincident` ;

-- -----------------------------------------------------
-- Schema G03_vehincident
-- -----------------------------------------------------
CREATE SCHEMA IF NOT EXISTS `G03_vehincident` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci ;
USE `G03_vehincident` ;

-- -----------------------------------------------------
-- Table `G03_vehincident`.`drivers`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`drivers` (
  `licno` VARCHAR(20) NOT NULL,
  `fullname` VARCHAR(120) NOT NULL,
  `birthdt` DATE NOT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `address` VARCHAR(200) NOT NULL,
  PRIMARY KEY (`licno`),
  INDEX `ix_driver_name` (`fullname` ASC) VISIBLE,
  INDEX `ix_driver_phone` (`phone` ASC) VISIBLE)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


-- -----------------------------------------------------
-- Table `G03_vehincident`.`vehicles`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`vehicles` (
  `plateno` VARCHAR(12) NOT NULL,
  `make` VARCHAR(40) NOT NULL,
  `model` VARCHAR(60) NOT NULL,
  `vehclass` ENUM('Private', 'ForHire') NOT NULL,
  `ownname` VARCHAR(120) NOT NULL,
  `ownphone` VARCHAR(20) NOT NULL,
  `ownaddr` VARCHAR(200) NOT NULL,
  `usepurp` ENUM('Household', 'PersonalBusiness') NULL DEFAULT NULL,
  `parkaddr` VARCHAR(200) NULL DEFAULT NULL,
  `fleetno` VARCHAR(12) NULL DEFAULT NULL,
  `dispnum` VARCHAR(20) NULL DEFAULT NULL,
  PRIMARY KEY (`plateno`),
  INDEX `ix_vehicle_owner` (`ownname` ASC) VISIBLE)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


-- -----------------------------------------------------
-- Table `G03_vehincident`.`dispatches`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`dispatches` (
  `dispno` VARCHAR(12) NOT NULL,
  `plateno` VARCHAR(12) NOT NULL,
  `runref` VARCHAR(20) NOT NULL,
  `departs` DATETIME NOT NULL,
  `origin` VARCHAR(100) NOT NULL,
  `dest` VARCHAR(100) NOT NULL,
  `confat` DATETIME NOT NULL,
  PRIMARY KEY (`dispno`),
  UNIQUE INDEX `uq_dispatch_run` (`plateno` ASC, `runref` ASC) VISIBLE,
  CONSTRAINT `fk_dispatch_vehicle`
    FOREIGN KEY (`plateno`)
    REFERENCES `G03_vehincident`.`vehicles` (`plateno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


-- -----------------------------------------------------
-- Table `G03_vehincident`.`incidents`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`incidents` (
  `incno` VARCHAR(12) NOT NULL,
  `occurat` DATETIME NOT NULL,
  `brgycode` VARCHAR(8) NOT NULL,
  `brgyname` VARCHAR(80) NOT NULL,
  `location` VARCHAR(200) NOT NULL,
  `inctype` ENUM('Collision', 'SingleVehicle', 'PropertyDamage') NOT NULL,
  `summary` VARCHAR(500) NOT NULL,
  `incstat` ENUM('Open', 'Closed') NOT NULL DEFAULT 'Open',
  PRIMARY KEY (`incno`),
  INDEX `ix_incident_date` (`occurat` ASC) VISIBLE,
  INDEX `ix_incident_brgy` (`brgycode` ASC, `occurat` ASC) VISIBLE)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


-- -----------------------------------------------------
-- Table `G03_vehincident`.`involvement`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`involvement` (
  `incno` VARCHAR(12) NOT NULL,
  `plateno` VARCHAR(12) NOT NULL,
  `licno` VARCHAR(20) NULL DEFAULT NULL,
  `role` ENUM('Moving', 'Parked', 'Other') NOT NULL,
  `remarks` VARCHAR(255) NULL DEFAULT NULL,
  `dispno` VARCHAR(12) NULL DEFAULT NULL,
  PRIMARY KEY (`incno`, `plateno`),
  INDEX `ix_involve_vehicle` (`plateno` ASC) VISIBLE,
  INDEX `ix_involve_driver` (`licno` ASC) VISIBLE,
  INDEX `ix_involve_dispatch` (`dispno` ASC) VISIBLE,
  CONSTRAINT `fk_involve_dispatch`
    FOREIGN KEY (`dispno`)
    REFERENCES `G03_vehincident`.`dispatches` (`dispno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT,
  CONSTRAINT `fk_involve_driver`
    FOREIGN KEY (`licno`)
    REFERENCES `G03_vehincident`.`drivers` (`licno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT,
  CONSTRAINT `fk_involve_incident`
    FOREIGN KEY (`incno`)
    REFERENCES `G03_vehincident`.`incidents` (`incno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT,
  CONSTRAINT `fk_involve_vehicle`
    FOREIGN KEY (`plateno`)
    REFERENCES `G03_vehincident`.`vehicles` (`plateno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


-- -----------------------------------------------------
-- Table `G03_vehincident`.`citations`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `G03_vehincident`.`citations` (
  `citno` VARCHAR(12) NOT NULL,
  `licno` VARCHAR(20) NOT NULL,
  `plateno` VARCHAR(12) NOT NULL,
  `incno` VARCHAR(12) NULL DEFAULT NULL,
  `issuedat` DATETIME NOT NULL,
  `violtype` ENUM('Obstruction', 'IllegalParking', 'SignDisregard') NOT NULL,
  `fineamt` DECIMAL(10,2) NOT NULL,
  `citstat` ENUM('Pending', 'Paid', 'Voided') NOT NULL DEFAULT 'Pending',
  `paidat` DATETIME NULL DEFAULT NULL,
  `paymeth` ENUM('Cash', 'Electronic') NULL DEFAULT NULL,
  `receipt` VARCHAR(30) NULL DEFAULT NULL,
  PRIMARY KEY (`citno`),
  UNIQUE INDEX `uq_citation_receipt` (`receipt` ASC) VISIBLE,
  INDEX `ix_citation_driver` (`licno` ASC, `issuedat` ASC) VISIBLE,
  INDEX `ix_citation_vehicle` (`plateno` ASC) VISIBLE,
  INDEX `ix_citation_involve` (`incno` ASC, `plateno` ASC) VISIBLE,
  INDEX `ix_citation_issue` (`issuedat` ASC) VISIBLE,
  INDEX `ix_citation_paid` (`paidat` ASC) VISIBLE,
  CONSTRAINT `fk_citation_driver`
    FOREIGN KEY (`licno`)
    REFERENCES `G03_vehincident`.`drivers` (`licno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT,
  CONSTRAINT `fk_citation_involve`
    FOREIGN KEY (`incno` , `plateno`)
    REFERENCES `G03_vehincident`.`involvement` (`incno` , `plateno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT,
  CONSTRAINT `fk_citation_vehicle`
    FOREIGN KEY (`plateno`)
    REFERENCES `G03_vehincident`.`vehicles` (`plateno`)
    ON DELETE RESTRICT
    ON UPDATE RESTRICT)
ENGINE = InnoDB
DEFAULT CHARACTER SET = utf8mb4
COLLATE = utf8mb4_0900_ai_ci;


SET SQL_MODE=@OLD_SQL_MODE;
SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS;
SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS;
