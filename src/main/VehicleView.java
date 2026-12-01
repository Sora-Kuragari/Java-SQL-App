package main;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import model.DatabaseService;
import model.Dispatch;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.JoinType;
import model.QueryStructure.Statement;
import model.Vehicle;
import model.Vehicle.UsePurp;
import model.Vehicle.VehClass;
import static main.Input.ask;
import static main.Input.cut;

/**
 * MEMBER 1: Vehicle management, supporting Dispatch verification workflow, and Report 1.
 */
public class VehicleView {

    private final Scanner sc = Main.sc;
    private final DatabaseService db = Main.DB;

    /* ------------------------------------------------------------------ */
    /* RECORD SEARCHES                                                    */
    /* ------------------------------------------------------------------ */

    private final RecordSearch<Vehicle> vehicleSearch = new RecordSearch<>() {

        protected String title()
        {
            return "vehicles";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.exact("Plate number (complete plate)", "v.plateno"),
                    Filter.like("Owner name (any part)", "o.ownname"),
                    Filter.choice("Category", "v.vehclass", "Private", "ForHire"),
                    Filter.exact("Fleet reference (ForHire only)", "h.fleetno"));
        }

        protected void configure(QueryStructure q)
        {
            configureVehicleQuery(q);
            q.addOrder("v.plateno", "ASC");
        }

        protected Vehicle fromRow(Map<String, String> row)
        {
            return Vehicle.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "Plate", "Make", "Model", "Category", "Current owner",
                    "Fleet #", "Use purpose", "Parking address" };
        }

        protected String[] cells(Vehicle v)
        {
            return new String[] {
                    v.plateno,
                    v.make,
                    v.model,
                    v.vehclass.name(),
                    v.ownname,
                    v.fleetno != null ? v.fleetno : "-",
                    v.usepurp != null ? v.usepurp.name() : "-",
                    v.parkaddr != null ? v.parkaddr : "-"
            };
        }

        protected boolean oneFilterOnly()
        {
            return true;
        }

        protected String choiceName(Filter f)
        {
            return "Vehicle Category";
        }

    };

    /** Restricted to ForHire vehicles only (Private vehicles never appear). */
    private final RecordSearch<Vehicle> forHireSearch = new RecordSearch<>() {

        protected String title()
        {
            return "ForHire vehicles";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    new Filter("Plate number (complete plate)", "v.plateno", true),
                    new Filter("Operator name (any part)", "o.ownname", false),
                    new Filter("Fleet reference", "h.fleetno", true));
        }

        protected void configure(QueryStructure q)
        {
            configureVehicleQuery(q);
            q.addCondition(null, ClauseType.WHERE, "AND",
                    new Statement("v.vehclass", "=", List.of(VehClass.ForHire.name())));
            q.addOrder("v.plateno", "ASC");
        }

        protected Vehicle fromRow(Map<String, String> row)
        {
            return Vehicle.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "Plate", "Make", "Model", "Operator", "Fleet #", "Dispatch #" };
        }

        protected String[] cells(Vehicle v)
        {
            return new String[] {
                    v.plateno,
                    v.make,
                    v.model,
                    v.ownname,
                    v.fleetno != null ? v.fleetno : "-",
                    v.dispnum != null ? v.dispnum : "-"
            };
        }

    };

    private final RecordSearch<Dispatch> dispatchSearch = new RecordSearch<>() {

        protected String title()
        {
            return "dispatch verifications";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.exact("Dispatch reference (complete)", "dp.dispno"),
                    Filter.exact("Vehicle plate (complete)", "dp.plateno"),
                    Filter.like("Run reference (any part)", "dp.runref"),
                    Filter.from("Departure from (YYYY-MM-DD)", "dp.departs"),
                    Filter.until("Departure until (YYYY-MM-DD)", "dp.departs"));
        }

        protected String emptyHint()
        {
            return "Absence of a verification does not prove that a vehicle never operated.";
        }

        protected void configure(QueryStructure q)
        {
            q.addTable("dispatches", "dp", JoinType.JOIN);
            q.addSelect("dp.dispno");
            q.addSelect("dp.plateno");
            q.addSelect("dp.runref");
            q.addSelect("dp.departs");
            q.addSelect("dp.origin");
            q.addSelect("dp.dest");
            q.addSelect("dp.confat");
            q.addOrder("dp.departs", "DESC");
            q.addOrder("dp.dispno", "ASC");
        }

        protected Dispatch fromRow(Map<String, String> row)
        {
            return Dispatch.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "Dispatch #", "Plate", "Run ref", "Departs", "Origin", "Destination", "Confirmed" };
        }

        protected String[] cells(Dispatch d)
        {
            return new String[] {
                    d.dispno,
                    d.plateno,
                    d.runref,
                    Dispatch.formatDateTime(d.departs),
                    d.origin,
                    d.dest,
                    Dispatch.formatDateTime(d.confat)
            };
        }

    };
    /** Used when registering a vehicle: pick an existing owner/operator. */
    private final RecordSearch<Map<String, String>> ownerSearch = new RecordSearch<>() {

        protected String title()
        {
            return "owners";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.like("Owner name (any part)", "o.ownname"),
                    Filter.like("Owner phone (any part)", "o.ownphone"),
                    Filter.exact("Owner ID (complete)", "o.ownerid"));
        }

        protected void configure(QueryStructure q)
        {
            q.addTable("owner", "o", JoinType.JOIN);
            q.addSelect("o.ownerid");
            q.addSelect("o.ownname");
            q.addSelect("o.ownphone");
            q.addSelect("o.ownaddr");
            q.addOrder("o.ownname", "ASC");
            q.addOrder("o.ownerid", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "ID", "Name", "Phone", "Address" };
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] {
                    r.get("ownerid"),
                    r.get("ownname"),
                    r.get("ownphone"),
                    r.get("ownaddr")
            };
        }

        protected boolean oneFilterOnly()
        {
            return true;
        }
    };

    private static final String PLATE_PREFIX = "G03-";

    /**
     * Returns the next free plate (e.g. G03-0421), or null on failure / when 9999 is exceeded.
     * Pass lock = true inside a transaction so two registrations can't get the same number.
     */
    private String nextPlateNo(boolean lock)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("vehicle", "v", JoinType.JOIN);
        q.addSelect("MAX(CAST(SUBSTRING(v.plateno, " + (PLATE_PREFIX.length() + 1) + ") AS UNSIGNED)) AS maxno");
        q.addCondition(null, ClauseType.WHERE, "AND",
                new Statement("v.plateno", "LIKE", List.of(PLATE_PREFIX + "%")));
        q.lockForUpdate = lock;

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }

        String raw = q.resultTable.get(0).get("maxno");   // null when no G03- plates exist yet
        int next = (raw == null ? 0 : Integer.parseInt(raw)) + 1;
        if (next > 9999)
        {
            return null;
        }
        return String.format("%s%04d", PLATE_PREFIX, next);
    }
    private void configureVehicleQuery(QueryStructure q)
    {
        q.addTable("vehicle", "v", JoinType.JOIN);
        q.addTable("owner", "o", JoinType.JOIN);
        q.addCondition("owner", ClauseType.ON, "AND", new Statement("o.ownerid", "=", List.of("v.ownerid")));

        q.addTable("privvehicle", "p", JoinType.LEFTJOIN);
        q.addCondition("privvehicle", ClauseType.ON, "AND", new Statement("p.plateno", "=", List.of("v.plateno")));

        q.addTable("hirevehicle", "h", JoinType.LEFTJOIN);
        q.addCondition("hirevehicle", ClauseType.ON, "AND", new Statement("h.plateno", "=", List.of("v.plateno")));

        q.addSelect("v.plateno");
        q.addSelect("v.make");
        q.addSelect("v.model");
        q.addSelect("v.vehclass");
        q.addSelect("v.ownerid");
        q.addSelect("o.ownname");
        q.addSelect("o.ownphone");
        q.addSelect("o.ownaddr");
        q.addSelect("p.usepurp");
        q.addSelect("p.parkaddr");
        q.addSelect("h.fleetno");
        q.addSelect("h.dispnum");
    }

    /* ------------------------------------------------------------------ */
    /* MENU                                                               */
    /* ------------------------------------------------------------------ */

    public void menu()
    {
        boolean back = false;

        while (!back)
        {
            System.out.println();
            System.out.println("=== Vehicle Management ===");
            System.out.println("[1] - Search / list vehicles");
            System.out.println("[2] - Register a new vehicle");
            System.out.println("[3] - Correct a vehicle's details");
            System.out.println("[4] - Delete a vehicle");
            System.out.println("[5] - Supporting workflow: Dispatch verifications (ForHire)");
            System.out.println("[0] - Back to main menu");
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        searchVehicles();
                        break;
                    case 2:
                        registerVehicle();
                        break;
                    case 3:
                        correctVehicle();
                        break;
                    case 4:
                        deleteVehicle();
                        break;
                    case 5:
                        dispatchMenu();
                        break;
                    case 0:
                        back = true;
                        break;
                    default:
                        System.out.println("Invalid choice. Enter a number from the menu.");
                }
            } catch (Input.Cancelled e)
            {
                System.out.println("Cancelled. Nothing was changed.");
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* VEHICLE MANAGEMENT: SEARCH                                         */
    /* ------------------------------------------------------------------ */

    private void searchVehicles()
    {
        Vehicle chosen = vehicleSearch.find("Search / list vehicles");
        if (chosen == null)
        {
            return;
        }

        System.out.println();
        System.out.println("Saved vehicle details:");
        showVehicle(chosen);

        if (chosen.isForHire())
        {
            List<Dispatch> dispatches = dispatchSearch.query(List.of("", chosen.plateno, "", "", ""));
            System.out.println();
            if (dispatches == null)
            {
                System.out.println("Related dispatch verifications could not be loaded.");
            } else if (dispatches.isEmpty())
            {
                System.out.println("No dispatch verifications recorded for " + chosen.plateno
                        + " (this does not prove the vehicle never operated).");
            } else
            {
                System.out.println("Related dispatch verifications (" + dispatches.size() + "):");
                dispatchSearch.printTable(dispatches, 0, Math.min(dispatches.size(), 15));
                if (dispatches.size() > 15)
                {
                    System.out.println("Showing the first 15 of " + dispatches.size()
                            + ". Use the dispatch search to see the rest.");
                }
            }
        }
    }

    private void showVehicle(Vehicle v)
    {
        System.out.println("  Plate number   : " + v.plateno);
        System.out.println("  Manufacturer   : " + v.make);
        System.out.println("  Model          : " + v.model);
        System.out.println("  Category       : " + v.vehclass.name());
        System.out.println("  Owner ID       : " + v.ownerid);
        System.out.println("  Owner / Op.    : " + v.ownname);
        System.out.println("  Owner phone    : " + v.ownphone);
        System.out.println("  Owner address  : " + v.ownaddr);

        if (v.isPrivate())
        {
            System.out.println("  Use purpose    : " + v.usepurp.name());
            System.out.println("  Parking addr.  : " + v.parkaddr);
        } else
        {
            System.out.println("  Fleet ref      : " + v.fleetno);
            System.out.println("  Dispatch phone : " + v.dispnum);
        }
    }

    /* ------------------------------------------------------------------ */
    /* VEHICLE MANAGEMENT: REGISTER                                       */
    /* ------------------------------------------------------------------ */

    private void registerVehicle()
    {
        System.out.println();
        System.out.println("=== Register a new vehicle ===");
        System.out.println("Type /cancel at any prompt to stop.");

        String plateno = nextPlateNo(false);   // preview only; the real one is assigned on save
        if (plateno == null)
        {
            System.out.println("Could not generate a plate number. Nothing was saved.");
            return;
        }
        System.out.println("Plate number will be assigned automatically (next: " + plateno + ").");

        String make  = askRequired("Manufacturer", Vehicle.MAX_MAKE, false);
        String model = askRequired("Model", Vehicle.MAX_MODEL, false);
        VehClass vehclass = askVehClass();

        // Owner selection: reuse existing owner or register a new one
        int ownerid = 0;
        String ownname;
        String ownphone;
        String ownaddr;

        System.out.println();
        System.out.println("Owner / Operator:");
        System.out.println("  [1] Select an existing owner/operator");
        System.out.println("  [2] Enter a new owner/operator");
        int ownerChoice = Input.askMenu("Enter a number: ", 2);

        if (ownerChoice == 1)
        {
            Map<String, String> ownerRow = pickExistingOwner();
            if (ownerRow == null)
            {
                System.out.println("No owner selected. Nothing was saved.");
                return;
            }
            ownerid  = Integer.parseInt(ownerRow.get("ownerid"));
            ownname  = ownerRow.get("ownname");
            ownphone = ownerRow.get("ownphone");
            ownaddr  = ownerRow.get("ownaddr");
        } else
        {
            ownname  = askRequired("Owner / Operator name", Vehicle.MAX_OWNNAME, false);
            ownphone = askRequired("Owner phone", Vehicle.MAX_OWNPHONE, true);
            ownaddr  = askRequired("Owner address", Vehicle.MAX_OWNADDR, false);
        }

        UsePurp usepurp = null;
        String parkaddr = null;
        String fleetno  = null;
        String dispnum  = null;

        if (vehclass == VehClass.Private)
        {
            usepurp  = askUsePurp(null);
            parkaddr = askRequired("Overnight parking address", Vehicle.MAX_PARKADDR, false);
        } else
        {
            fleetno = askRequired("Fleet reference (unique within operator)", Vehicle.MAX_FLEETNO, false);
            dispnum = askRequired("Dispatch phone", Vehicle.MAX_DISPNUM, true);

            if (ownerid > 0 && fleetExistsForOperator(ownerid, fleetno, null))
            {
                System.out.println("That operator already has a vehicle with fleet reference " + fleetno + ".");
                return;
            }
        }

        Vehicle draft = new Vehicle(
                plateno, make, model, vehclass,
                ownerid, ownname, ownphone, ownaddr,
                usepurp, parkaddr, fleetno, dispnum);

        System.out.println();
        System.out.println("New vehicle:");
        showVehicle(draft);

        if (!Input.confirm("Save this vehicle?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        String err = draft.validate();
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }

        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was saved.");
            return;
        }

        try {
            int finalOwnerId = ownerid;
            if (finalOwnerId == 0)
            {
                finalOwnerId = db.addRecordReturningId("owner", draft.toOwnerRecord());
                if (finalOwnerId <= 0)
                {
                    db.rollback();
                    System.out.println("Failed to save owner. Nothing was saved.");
                    return;
                }
            }

            Vehicle toSave = new Vehicle(
                    plateno, make, model, vehclass,
                    finalOwnerId, ownname, ownphone, ownaddr,
                    usepurp, parkaddr, fleetno, dispnum);

            String subtypeTable = toSave.isPrivate() ? "privvehicle" : "hirevehicle";

            if (!db.addRecord("vehicle", toSave.toVehicleRecord())
                    || !db.addRecord(subtypeTable, toSave.toSubtypeRecord()))
            {
                db.rollback();
                System.out.println("The vehicle was NOT saved (see database message above).");
                return;
            }

            if (db.commit())
            {
                System.out.println("Vehicle " + toSave.plateno + " was registered.");
            } else
            {
                System.out.println("Commit failed. Nothing was saved.");
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    /* ------------------------------------------------------------------ */
    /* VEHICLE MANAGEMENT: CORRECT                                        */
    /* ------------------------------------------------------------------ */

    /**
     * Re-reads one vehicle with SELECT ... FOR UPDATE. Must be called inside a transaction.
     * Returns null if the query failed, or an empty list if the vehicle no longer exists.
     */
    private List<Vehicle> lockVehicleForUpdate(String plateno)
    {
        QueryStructure q = new QueryStructure();
        configureVehicleQuery(q);
        q.addCondition(null, ClauseType.WHERE, "AND",
                new Statement("v.plateno", "=", List.of(plateno)));
        q.lockForUpdate = true;

        if (!db.getQuery(q))
        {
            return null;
        }

        List<Vehicle> out = new java.util.ArrayList<>();
        for (Map<String, String> row : q.resultTable)
        {
            out.add(Vehicle.fromRow(row));
        }
        return out;
    }

    private void correctVehicle()
    {
        Vehicle current = vehicleSearch.find("Correct a vehicle's details");
        if (current == null)
        {
            return;
        }

        int invCount  = countVehicleReferences("involvement", "i", current.plateno);
        int citCount  = countVehicleReferences("citations", "c", current.plateno);
        int dispCount = countVehicleReferences("dispatches", "d", current.plateno);
        if (invCount < 0 || citCount < 0 || dispCount < 0)
        {
            System.out.println("Could not check related records. Nothing was changed.");
            return;
        }
        boolean hasRefs = (invCount > 0 || citCount > 0 || dispCount > 0);

        System.out.println();
        System.out.println("Saved values (plate number is protected and cannot be changed):");
        showVehicle(current);
        System.out.println("Note: owner updates overwrite current registration details, not historical ownership.");
        int ownerVehicles = countOwnerVehicles(current.ownerid);
        if (ownerVehicles > 1)
        {
            System.out.println("Note: this owner is linked to " + ownerVehicles
                    + " vehicles. Changing owner details here changes them for all of those vehicles.");
        }
        if (hasRefs)
        {
            System.out.println("Note: category change is blocked because this vehicle is referenced by existing records.");
        }
        System.out.println("Press Enter to keep a value. Type /cancel to stop.");

        String newMake  = askEdit("Manufacturer", current.make, Vehicle.MAX_MAKE, false);
        String newModel = askEdit("Model", current.model, Vehicle.MAX_MODEL, false);

        VehClass newClass = current.vehclass;
        if (!hasRefs && Input.confirm("Change vehicle category (currently " + current.vehclass.name() + ")?"))
        {
            newClass = (current.vehclass == VehClass.Private) ? VehClass.ForHire : VehClass.Private;
            System.out.println("Category will change to: " + newClass.name());
        }

        // Owner contact details (updates current owner record)
        String newOwnName  = askEdit("Owner / Operator name", current.ownname, Vehicle.MAX_OWNNAME, false);
        String newOwnPhone = askEdit("Owner phone", current.ownphone, Vehicle.MAX_OWNPHONE, true);
        String newOwnAddr  = askEdit("Owner address", current.ownaddr, Vehicle.MAX_OWNADDR, false);

        UsePurp newPurp   = null;
        String newPark    = null;
        String newFleet   = null;
        String newDispNum = null;

        if (newClass == VehClass.Private)
        {
            newPurp = askUsePurp(current.isPrivate() ? current.usepurp : null);
            newPark = current.isPrivate()
                    ? askEdit("Overnight parking address", current.parkaddr, Vehicle.MAX_PARKADDR, false)
                    : askRequired("Overnight parking address", Vehicle.MAX_PARKADDR, false);
        } else
        {
            newFleet = current.isForHire()
                    ? askEdit("Fleet reference", current.fleetno, Vehicle.MAX_FLEETNO, false)
                    : askRequired("Fleet reference", Vehicle.MAX_FLEETNO, false);
            newDispNum = current.isForHire()
                    ? askEdit("Dispatch phone", current.dispnum, Vehicle.MAX_DISPNUM, true)
                    : askRequired("Dispatch phone", Vehicle.MAX_DISPNUM, true);

            if (fleetExistsForOperator(current.ownerid, newFleet, current.plateno))
            {
                System.out.println("That operator already has another vehicle with fleet reference " + newFleet + ".");
                return;
            }
        }

        Vehicle updated = new Vehicle(
                current.plateno, newMake, newModel, newClass,
                current.ownerid, newOwnName, newOwnPhone, newOwnAddr,
                newPurp, newPark, newFleet, newDispNum);

        if (updated.sameValues(current))
        {
            System.out.println("No changes were entered. Nothing was saved.");
            return;
        }

        String err = updated.validate();
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }

        System.out.println();
        System.out.println("Updated vehicle:");
        showVehicle(updated);

        if (!Input.confirm("Save these changes?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was saved.");
            return;
        }

        try {
            // Concurrency check: lock the vehicle, owner and subtype rows, then compare.
            // The locks are held until commit/rollback, so no one can change them in between.
            List<Vehicle> locked = lockVehicleForUpdate(current.plateno);
            if (locked == null)
            {
                db.rollback();
                System.out.println("Could not re-check the vehicle. Nothing was saved.");
                return;
            }
            if (locked.isEmpty() || !locked.get(0).sameValues(current))
            {
                db.rollback();
                System.out.println("NOT saved: someone else modified or removed this vehicle after you loaded it.");
                return;
            }

            // 1. Update owner if owner details changed
            if (!newOwnName.equals(current.ownname)
                    || !newOwnPhone.equals(current.ownphone)
                    || !newOwnAddr.equals(current.ownaddr))
            {
                if (!db.updateRecord("owner", updated.toOwnerRecord(),
                        List.of(new Statement("ownerid", "=", List.of(String.valueOf(current.ownerid))))))
                {
                    db.rollback();
                    System.out.println("Owner update failed. Nothing was saved.");
                    return;
                }
            }

            // 2. Handle category switch vs same-category update
            if (newClass != current.vehclass)
            {
                String oldSubtype = current.isPrivate() ? "privvehicle" : "hirevehicle";
                String newSubtype = updated.isPrivate() ? "privvehicle" : "hirevehicle";

                Map<String, String> vehChanges = new LinkedHashMap<>();
                vehChanges.put("make", updated.make);
                vehChanges.put("model", updated.model);
                vehChanges.put("vehclass", updated.vehclass.name());

                if (!db.deleteRecord(oldSubtype, List.of(new Statement("plateno", "=", List.of(current.plateno))))
                        || !db.updateRecord("vehicle", vehChanges, List.of(new Statement("plateno", "=", List.of(current.plateno))))
                        || !db.addRecord(newSubtype, updated.toSubtypeRecord()))
                {
                    db.rollback();
                    System.out.println("Category change failed. Nothing was saved.");
                    return;
                }
            } else
            {
                Map<String, String> vehChanges = new LinkedHashMap<>();
                if (!updated.make.equals(current.make))   vehChanges.put("make", updated.make);
                if (!updated.model.equals(current.model)) vehChanges.put("model", updated.model);

                if (!vehChanges.isEmpty())
                {
                    if (!db.updateRecord("vehicle", vehChanges,
                            List.of(new Statement("plateno", "=", List.of(current.plateno)))))
                    {
                        db.rollback();
                        System.out.println("Vehicle update failed. Nothing was saved.");
                        return;
                    }
                }

                Map<String, String> subChanges = new LinkedHashMap<>();
                String subTable = updated.isPrivate() ? "privvehicle" : "hirevehicle";
                if (updated.isPrivate())
                {
                    if (updated.usepurp != current.usepurp)       subChanges.put("usepurp", updated.usepurp.name());
                    if (!updated.parkaddr.equals(current.parkaddr)) subChanges.put("parkaddr", updated.parkaddr);
                } else
                {
                    if (!updated.fleetno.equals(current.fleetno)) subChanges.put("fleetno", updated.fleetno);
                    if (!updated.dispnum.equals(current.dispnum)) subChanges.put("dispnum", updated.dispnum);
                }

                if (!subChanges.isEmpty())
                {
                    if (!db.updateRecord(subTable, subChanges,
                            List.of(new Statement("plateno", "=", List.of(current.plateno)))))
                    {
                        db.rollback();
                        System.out.println("Subtype update failed. Nothing was saved.");
                        return;
                    }
                }
            }

            if (db.commit())
            {
                System.out.println("Saved. Vehicle " + updated.plateno + " has been updated.");
            } else
            {
                System.out.println("Commit failed. Nothing was saved.");
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    /* ------------------------------------------------------------------ */
    /* VEHICLE MANAGEMENT: DELETE                                         */
    /* ------------------------------------------------------------------ */

    private void deleteVehicle()
    {
        Vehicle v = vehicleSearch.find("Delete a vehicle");
        if (v == null)
        {
            return;
        }

        System.out.println();
        showVehicle(v);

        int invCount  = countVehicleReferences("involvement", "i", v.plateno);
        int citCount  = countVehicleReferences("citations", "c", v.plateno);
        int dispCount = countVehicleReferences("dispatches", "d", v.plateno);

        if (invCount < 0 || citCount < 0 || dispCount < 0)
        {
            System.out.println("Related records could not be checked. Nothing was deleted.");
            return;
        }

        if (invCount > 0 || citCount > 0 || dispCount > 0)
        {
            System.out.println();
            System.out.println("This vehicle CANNOT be deleted. Records still refer to " + v.plateno + ":");
            System.out.println("  Incident involvements  : " + invCount);
            System.out.println("  Citations              : " + citCount);
            System.out.println("  Dispatch verifications : " + dispCount);
            System.out.println("Nothing was deleted.");
            return;
        }

        if (!Input.confirmByTyping("plate number", v.plateno))
        {
            System.out.println("Deletion cancelled. Nothing was deleted.");
            return;
        }

        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was deleted.");
            return;
        }

        String subtypeTable = v.isPrivate() ? "privvehicle" : "hirevehicle";
        List<Statement> byPlate = List.of(new Statement("plateno", "=", List.of(v.plateno)));

        if (!db.deleteRecord(subtypeTable, byPlate) || !db.deleteRecord("vehicle", byPlate))
        {
            db.rollback();
            System.out.println("The vehicle was NOT deleted (see database message above).");
            return;
        }

        if (db.commit())
        {
            System.out.println("Vehicle " + v.plateno + " was deleted.");
        } else
        {
            System.out.println("Commit failed. Nothing was deleted.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* SUPPORTING WORKFLOW: DISPATCH VERIFICATIONS (FORHIRE ONLY)         */
    /* ------------------------------------------------------------------ */

    private void dispatchMenu()
    {
        boolean back = false;

        while (!back)
        {
            System.out.println();
            System.out.println("=== Dispatch Verifications (ForHire Vehicles Only) ===");
            System.out.println("[1] - Search / list dispatch verifications");
            System.out.println("[2] - Record a new dispatch verification");
            System.out.println("[3] - Correct a dispatch verification");
            System.out.println("[4] - Delete an unreferenced dispatch verification");
            System.out.println("[0] - Back to Vehicle Management");
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        searchDispatches();
                        break;
                    case 2:
                        addDispatch();
                        break;
                    case 3:
                        correctDispatch();
                        break;
                    case 4:
                        deleteDispatch();
                        break;
                    case 0:
                        back = true;
                        break;
                    default:
                        System.out.println("Invalid choice. Enter a number from the menu.");
                }
            } catch (Input.Cancelled e)
            {
                System.out.println("Cancelled. Nothing was changed.");
            }
        }
    }

    private void searchDispatches()
    {
        Dispatch chosen = dispatchSearch.find("Search / list dispatch verifications");
        if (chosen == null)
        {
            return;
        }

        System.out.println();
        System.out.println("Saved dispatch verification:");
        showDispatch(chosen);
    }

    private void addDispatch()
    {
        System.out.println();
        System.out.println("=== Record a new dispatch verification ===");
        System.out.println("Step 1 of 2: select an existing ForHire vehicle (Private vehicles are excluded).");

        Vehicle v = forHireSearch.find("Select a ForHire vehicle");
        if (v == null)
        {
            return;
        }

        System.out.println();
        System.out.println("Selected ForHire vehicle: " + v.plateno + " (" + v.ownname + ", Fleet " + v.fleetno + ")");
        System.out.println("Step 2 of 2: enter verification details. Type /cancel to stop.");

        String dispno = nextDispatchNo(false);   // preview only; the real one is assigned on save
        if (dispno == null)
        {
            System.out.println("Could not generate a dispatch reference. Nothing was saved.");
            return;
        }
        System.out.println("Dispatch reference will be assigned automatically (next: " + dispno + ").");
        String runref        = askRequired("Operator run reference", Dispatch.MAX_RUNREF, false);
        LocalDateTime departs = askDateTime("Reported departure (YYYY-MM-DD HH:MM)", null);
        String origin        = askRequired("Reported origin", Dispatch.MAX_ORIGIN, false);
        String dest          = askRequired("Reported destination", Dispatch.MAX_DEST, false);
        LocalDateTime confat = askDateTime("Office confirmation time (YYYY-MM-DD HH:MM)", null);

        // Check uniqueness for (plateno, runref, DATE(departs))
        if (dispatchRunExists(v.plateno, runref, departs.toLocalDate(), null))
        {
            System.out.println("A verification already exists for " + v.plateno
                    + ", run " + runref + " on " + departs.toLocalDate() + ". Nothing was saved.");
            return;
        }

        Dispatch d = new Dispatch(dispno, v.plateno, runref, departs, origin, dest, confat);
        String err = d.validate();
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }

        System.out.println();
        showDispatch(d);
        if (!Input.confirm("Save this dispatch verification?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was saved.");
            return;
        }

        try {
            String finalNo = nextDispatchNo(true);   // locks the D25 range until commit/rollback
            if (finalNo == null)
            {
                db.rollback();
                System.out.println("Could not generate a dispatch reference. Nothing was saved.");
                return;
            }

            Dispatch toSave = new Dispatch(finalNo, v.plateno, runref, departs, origin, dest, confat);

            if (!db.addRecord("dispatches", toSave.toRecord()))
            {
                db.rollback();
                System.out.println("The dispatch verification was NOT saved (see database message above).");
                return;
            }

            if (db.commit())
            {
                System.out.println("Dispatch verification " + toSave.dispno + " was recorded.");
            } else
            {
                System.out.println("Commit failed. Nothing was saved.");
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    private void correctDispatch()
    {
        Dispatch current = dispatchSearch.find("Correct a dispatch verification");
        if (current == null)
        {
            return;
        }

        int linkedIncidents = countDispatchInvolvements(current.dispno);
        if (linkedIncidents < 0)
        {
            System.out.println("Could not check linked incidents. Nothing was changed.");
            return;
        }

        System.out.println();
        System.out.println("Saved values (dispatch reference and vehicle plate are protected):");
        showDispatch(current);

        if (linkedIncidents > 0)
        {
            System.out.println("WARNING: This dispatch is linked to " + linkedIncidents + " incident involvement(s).");
            if (!Input.confirm("Authorized review required. Proceed with correction?"))
            {
                System.out.println("Nothing was changed.");
                return;
            }
        }

        System.out.println("Press Enter to keep a value. Type /cancel to stop.");

        String newRunRef        = askEdit("Run reference", current.runref, Dispatch.MAX_RUNREF, false);
        LocalDateTime newDeparts = askDateTime("Reported departure (YYYY-MM-DD HH:MM)", current.departs);
        String newOrigin        = askEdit("Reported origin", current.origin, Dispatch.MAX_ORIGIN, false);
        String newDest          = askEdit("Reported destination", current.dest, Dispatch.MAX_DEST, false);
        LocalDateTime newConfat = askDateTime("Office confirmation time (YYYY-MM-DD HH:MM)", current.confat);

        Dispatch updated = new Dispatch(
                current.dispno, current.plateno, newRunRef, newDeparts, newOrigin, newDest, newConfat);

        if (updated.sameValues(current))
        {
            System.out.println("No changes were entered. Nothing was saved.");
            return;
        }

        String err = updated.validate();
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }

        if (dispatchRunExists(updated.plateno, updated.runref, updated.departureDate(), current.dispno))
        {
            System.out.println("Another verification already exists for that vehicle, run reference, and departure date.");
            return;
        }

        // Enforce departure <= incident occurrence for all linked involvements
        if (linkedIncidents > 0)
        {
            LocalDateTime earliestIncident = earliestLinkedIncidentTime(current.dispno);
            if (earliestIncident != null && updated.departs.isAfter(earliestIncident))
            {
                System.out.println("NOT saved: departure (" + Dispatch.formatDateTime(updated.departs)
                        + ") cannot be later than linked incident occurrence ("
                        + Dispatch.formatDateTime(earliestIncident) + ").");
                return;
            }
        }

        if (!Input.confirm("Save these changes?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Concurrency-safe update
        Map<String, String> changes = new LinkedHashMap<>();
        if (!updated.runref.equals(current.runref))   changes.put("runref", updated.runref);
        if (!updated.departs.equals(current.departs)) changes.put("departs", Dispatch.formatDateTime(updated.departs));
        if (!updated.origin.equals(current.origin))   changes.put("origin", updated.origin);
        if (!updated.dest.equals(current.dest))       changes.put("dest", updated.dest);
        if (!updated.confat.equals(current.confat))   changes.put("confat", Dispatch.formatDateTime(updated.confat));

        List<Statement> stillUnchanged = List.of(
                new Statement("dispno", "=", List.of(current.dispno)),
                new Statement("runref", "=", List.of(current.runref)),
                new Statement("departs", "=", List.of(Dispatch.formatDateTime(current.departs))),
                new Statement("origin", "=", List.of(current.origin)),
                new Statement("dest", "=", List.of(current.dest)),
                new Statement("confat", "=", List.of(Dispatch.formatDateTime(current.confat))));

        boolean executed = db.updateRecord("dispatches", changes, stillUnchanged);
        List<Dispatch> after = dispatchSearch.query(List.of(current.dispno, "", "", "", ""));

        if (after != null && !after.isEmpty() && after.get(0).sameValues(updated))
        {
            System.out.println("Saved. Dispatch verification " + current.dispno + " has been updated.");
        } else if (executed)
        {
            System.out.println("NOT saved: someone else modified this dispatch after you loaded it.");
        } else
        {
            System.out.println("The correction was NOT saved (see database message above).");
        }
    }

    private void deleteDispatch()
    {
        Dispatch d = dispatchSearch.find("Delete an unreferenced dispatch verification");
        if (d == null)
        {
            return;
        }

        System.out.println();
        showDispatch(d);

        int linked = countDispatchInvolvements(d.dispno);
        if (linked < 0)
        {
            System.out.println("Could not check linked incidents. Nothing was deleted.");
            return;
        }
        if (linked > 0)
        {
            System.out.println("This dispatch CANNOT be deleted because it is linked to "
                    + linked + " incident involvement(s).");
            return;
        }

        if (!Input.confirmByTyping("dispatch reference", d.dispno))
        {
            System.out.println("Deletion cancelled. Nothing was deleted.");
            return;
        }

        db.deleteRecord("dispatches", List.of(new Statement("dispno", "=", List.of(d.dispno))));
        List<Dispatch> check = dispatchSearch.query(List.of(d.dispno, "", "", "", ""));
        if (check != null && check.isEmpty())
        {
            System.out.println("Dispatch verification " + d.dispno + " was deleted.");
        } else
        {
            System.out.println("The dispatch was NOT deleted (see database message above).");
        }
    }

    private void showDispatch(Dispatch d)
    {
        System.out.println("  Dispatch ref : " + d.dispno);
        System.out.println("  Vehicle plate: " + d.plateno);
        System.out.println("  Run ref      : " + d.runref);
        System.out.println("  Departs      : " + Dispatch.formatDateTime(d.departs));
        System.out.println("  Origin       : " + d.origin);
        System.out.println("  Destination  : " + d.dest);
        System.out.println("  Confirmed at : " + Dispatch.formatDateTime(d.confat));
    }

    /* ------------------------------------------------------------------ */
    /* REPORT 1: VEHICLE INCIDENT INVOLVEMENT                             */
    /* ------------------------------------------------------------------ */

    /** Public so the Reports menu in Main can call it too. */
    public void report()
    {
        try {
            runReport();
        } catch (Input.Cancelled e)
        {
            System.out.println("Report cancelled.");
        }
    }

    private void runReport()
    {
        System.out.println();
        System.out.println("=== Report 1: Vehicle Incident Involvement ===");
        System.out.println("Type /cancel at any prompt to stop.");

        Input.Period period = Input.askPeriod("Occurred from", "Occurred until, whole day included");
        LocalDate start = period.start();
        LocalDate end   = period.end();

        System.out.println("Vehicle category (enter a number):");
        System.out.println("  [1] Private");
        System.out.println("  [2] ForHire");
        System.out.println("  [3] All vehicles");
        int catChoice = Input.askMenu("Enter a number: ", 3);
        VehClass category = (catChoice == 1) ? VehClass.Private : (catChoice == 2 ? VehClass.ForHire : null);

        String ownerFilter = ask("Owner name filter (press Enter for all owners): ").trim();
        int minimum = Input.askMinimum("Minimum incident count (press Enter or 0 to include zero-incident vehicles): ");

        // LEFT JOIN involvement and incidents (date range in ON clause so zero-incident vehicles are kept)
        QueryStructure q = new QueryStructure();
        q.addTable("vehicle", "v", JoinType.JOIN);
        q.addTable("owner", "o", JoinType.JOIN);
        q.addCondition("owner", ClauseType.ON, "AND", new Statement("o.ownerid", "=", List.of("v.ownerid")));

        q.addTable("involvement", "inv", JoinType.LEFTJOIN);
        q.addCondition("involvement", ClauseType.ON, "AND", new Statement("inv.plateno", "=", List.of("v.plateno")));

        q.addTable("incidents", "inc", JoinType.LEFTJOIN);
        q.addCondition("incidents", ClauseType.ON, "AND", new Statement("inc.incno", "=", List.of("inv.incno")));
        q.addCondition("incidents", ClauseType.ON, "AND", new Statement("inc.occurat", ">=", List.of(start.toString())));
        q.addCondition("incidents", ClauseType.ON, "AND", new Statement("inc.occurat", "<", List.of(end.plusDays(1).toString())));

        q.addSelect("v.plateno");
        q.addSelect("v.vehclass");
        q.addSelect("o.ownname");
        q.addSelect("COUNT(DISTINCT inc.incno) AS incident_count");

        if (category != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("v.vehclass", "=", List.of(category.name())));
        }
        if (!ownerFilter.isEmpty())
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("o.ownname", "LIKE", List.of("%" + escapeLike(ownerFilter) + "%")));
        }

        q.addGroup("v.plateno");
        q.addGroup("v.vehclass");
        q.addGroup("o.ownname");

        if (minimum > 0)
        {
            q.addCondition(null, ClauseType.HAVING, "AND",
                    new Statement("COUNT(DISTINCT inc.incno)", ">=", List.of(String.valueOf(minimum))));
        }

        q.addOrder("COUNT(DISTINCT inc.incno)", "DESC");
        q.addOrder("v.plateno", "ASC");

        boolean ok = db.getQuery(q);

        System.out.println();
        System.out.println("=== Report 1: Vehicle Incident Involvement ===");
        System.out.println("Occurrence period : " + start + " to " + end + " (both days included)");
        System.out.println("Vehicle category  : " + (category == null ? "All" : category.name()));
        System.out.println("Owner filter      : " + (ownerFilter.isEmpty() ? "none" : ownerFilter));
        System.out.println("Minimum incidents : " + (minimum == 0 ? "none (includes 0)" : minimum));
        System.out.println("Note              : Owner reflects CURRENT registration, not ownership at incident time.");
        System.out.println();

        if (!ok)
        {
            System.out.println("The report could not be generated. See database message above.");
            return;
        }

        if (q.resultTable.isEmpty())
        {
            System.out.println("No registered vehicles match these filters.");
            return;
        }

        System.out.printf("%-14s %-10s %-30s %10s%n", "Plate", "Category", "Current owner", "Incidents");
        System.out.println("-".repeat(68));

        int totalIncidents = 0;
        for (Map<String, String> row : q.resultTable)
        {
            int count = Integer.parseInt(row.get("incident_count"));
            totalIncidents += count;
            System.out.printf("%-14s %-10s %-30s %10d%n",
                    cut(row.get("plateno"), 14),
                    cut(row.get("vehclass"), 10),
                    cut(row.get("ownname"), 30),
                    count);
        }

        System.out.println("-".repeat(68));
        System.out.println("Vehicles listed: " + q.resultTable.size()
                + " | Total vehicle-incident counts: " + totalIncidents);
    }

    /* ------------------------------------------------------------------ */
    /* QUERY & INPUT HELPERS                                              */
    /* ------------------------------------------------------------------ */

    private Map<String, String> pickExistingOwner()
    {
        return ownerSearch.find("Select an owner / operator");
    }

    private boolean fleetExistsForOperator(int ownerid, String fleetno, String excludePlate)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("hirevehicle", "h", JoinType.JOIN);
        q.addSelect("h.plateno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("h.ownerid", "=", List.of(String.valueOf(ownerid))));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("h.fleetno", "=", List.of(fleetno)));
        if (excludePlate != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("h.plateno", "!=", List.of(excludePlate)));
        }
        if (!db.getQuery(q))
        {
            System.out.println("Could not check fleet references. Treating this as a conflict; nothing was saved.");
            return true;
        }
        return !q.resultTable.isEmpty();
    }

    private boolean dispatchRunExists(String plateno, String runref, LocalDate depDate, String excludeDispno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addSelect("dp.dispno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.plateno", "=", List.of(plateno)));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.runref", "=", List.of(runref)));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.departs", ">=", List.of(depDate.toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.departs", "<", List.of(depDate.plusDays(1).toString())));
        if (excludeDispno != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.dispno", "!=", List.of(excludeDispno)));
        }
        if (!db.getQuery(q))
        {
            System.out.println("Could not check existing dispatches. Treating this as a conflict; nothing was saved.");
            return true;
        }
        return !q.resultTable.isEmpty();
    }

    private boolean dispatchNoExists(String dispno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addSelect("dp.dispno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.dispno", "=", List.of(dispno)));
        if (!db.getQuery(q))
        {
            System.out.println("Could not check existing dispatch references. Nothing was saved.");
            return true;
        }
        return !q.resultTable.isEmpty();
    }
    private static final String DISPATCH_PREFIX = "D25";

    /**
     * Returns the next free dispatch reference (e.g. D25009002), or null on failure / overflow.
     * Pass lock = true inside a transaction so two users can't get the same number.
     */
    private String nextDispatchNo(boolean lock)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addSelect("MAX(CAST(SUBSTRING(dp.dispno, " + (DISPATCH_PREFIX.length() + 1) + ") AS UNSIGNED)) AS maxno");
        q.addCondition(null, ClauseType.WHERE, "AND",
                new Statement("dp.dispno", "LIKE", List.of(DISPATCH_PREFIX + "%")));
        q.lockForUpdate = lock;

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }

        String raw = q.resultTable.get(0).get("maxno");   // null when no D25 references exist yet
        int next = (raw == null ? 0 : Integer.parseInt(raw)) + 1;
        if (next > 999999)
        {
            return null;
        }
        return String.format("%s%06d", DISPATCH_PREFIX, next);
    }

    private int countOwnerVehicles(int ownerid)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("vehicle", "v", JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("v.ownerid", "=", List.of(String.valueOf(ownerid))));
        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }
        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    // escapes \, % and _ so user input is matched literally in LIKE
    private static String escapeLike(String raw)
    {
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private int countVehicleReferences(String table, String abbr, String plateno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable(table, abbr, JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement(abbr + ".plateno", "=", List.of(plateno)));
        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }
        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    private int countDispatchInvolvements(String dispno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("involvement", "i", JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("i.dispno", "=", List.of(dispno)));
        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }
        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    private LocalDateTime earliestLinkedIncidentTime(String dispno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("involvement", "inv", JoinType.JOIN);
        q.addTable("incidents", "inc", JoinType.JOIN);
        q.addCondition("incidents", ClauseType.ON, "AND", new Statement("inc.incno", "=", List.of("inv.incno")));
        q.addSelect("MIN(inc.occurat) AS earliest");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inv.dispno", "=", List.of(dispno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }
        String raw = q.resultTable.get(0).get("earliest");
        return raw != null ? Dispatch.parseDateTime(raw) : null;
    }

    private VehClass askVehClass()
    {
        System.out.println("Vehicle category:");
        System.out.println("  [1] Private");
        System.out.println("  [2] ForHire");
        return Input.askMenu("Enter a number: ", 2) == 1 ? VehClass.Private : VehClass.ForHire;
    }

    private UsePurp askUsePurp(UsePurp current)
    {
        System.out.println("Personal-use purpose" + (current != null ? " [" + current.name() + "]" : "") + ":");
        System.out.println("  [1] Household");
        System.out.println("  [2] PersonalBusiness");
        return Input.askMenu("Enter a number: ", 2) == 1 ? UsePurp.Household : UsePurp.PersonalBusiness;
    }

    private String askRequired(String label, int max, boolean isPhone)
    {
        while (true)
        {
            String value = ask(label + ": ");
            String err = isPhone ? Vehicle.checkPhone(label, value, max) : Vehicle.checkText(label, value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    private String askEdit(String label, String current, int max, boolean isPhone)
    {
        while (true)
        {
            String value = ask(label + " [" + current + "]: ");
            if (value.isEmpty())
            {
                return current;
            }
            String err = isPhone ? Vehicle.checkPhone(label, value, max) : Vehicle.checkText(label, value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    private LocalDateTime askDateTime(String label, LocalDateTime current)
    {
        while (true)
        {
            String prompt = (current == null)
                    ? label + ": "
                    : label + " [" + Dispatch.formatDateTime(current) + "]: ";
            String value = ask(prompt);
            if (value.isEmpty() && current != null)
            {
                return current;
            }
            try {
                return Dispatch.parseDateTime(value);
            } catch (IllegalArgumentException e)
            {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    private int readChoice()
    {
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e)
        {
            return -1;
        }
    }
}