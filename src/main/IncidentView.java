package main;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import model.DatabaseService;
import model.Dispatch;
import model.Driver;
import model.Incident;
import model.Incident.IncStat;
import model.Involvement;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.JoinType;
import model.QueryStructure.Statement;
import model.Vehicle;
import static main.Input.ask;
import static main.Input.cut;


public class IncidentView {

    private final Scanner sc = Main.sc;
    private final DatabaseService db = Main.DB;

    /* ------------------------------------------------------------------ */
    /* RECORD SEARCHES                                                    */
    /* ------------------------------------------------------------------ */

    /**
     * Incident search supporting all documented filters:
     *   Incident Reference, Occurrence Date Range, Barangay, Incident Category,
     *   Review Status, and Involved Vehicle Plate Number.
     * Joins involvement ONLY when a plate filter is supplied so rows are never duplicated.
     */
    private final RecordSearch<Incident> incidentSearch = new RecordSearch<>() {

        protected String title()
        {
            return "incidents";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.exact("Incident Reference (complete reference)", "i.incno"),
                    Filter.from("Occurred From (YYYY-MM-DD)", "i.occurat"),
                    Filter.until("Occurred Until (YYYY-MM-DD)", "i.occurat"),
                    Filter.choice("Barangay", "i.brgycode", lookup("barangay", "brgycode", "brgyname")),
                    Filter.choice("Incident Category", "i.inctype", lookup("inctype", "name", "name")),
                    Filter.choice("Review Status", "i.incstat", "Open", "Closed"),
                    Filter.exact("Involved Vehicle Plate Number (complete plate)", "inv.plateno"));
        }

        protected void configure(QueryStructure q, List<String> values)
        {
            q.addTable("incidents", "i", JoinType.JOIN);
            q.addTable("barangay", "b", JoinType.JOIN);
            q.addCondition("barangay", ClauseType.ON, "AND",
                    new Statement("b.brgycode", "=", List.of("i.brgycode")));

            // Join involvement only when filtering by an involved vehicle plate
            String plateFilter = values.get(6);
            if (plateFilter != null && !plateFilter.trim().isEmpty())
            {
                q.addTable("involvement", "inv", JoinType.JOIN);
                q.addCondition("involvement", ClauseType.ON, "AND",
                        new Statement("inv.incno", "=", List.of("i.incno")));
            }

            q.addSelect("i.incno");
            q.addSelect("i.occurat");
            q.addSelect("i.brgycode");
            q.addSelect("b.brgyname");
            q.addSelect("i.location");
            q.addSelect("i.inctype");
            q.addSelect("i.summary");
            q.addSelect("i.incstat");

            q.addOrder("i.occurat", "DESC");
            q.addOrder("i.incno", "ASC");
        }

        protected Incident fromRow(Map<String, String> row)
        {
            return Incident.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] {
                    "Incident Ref", "Occurrence Date & Time", "Barangay",
                    "Specific Location", "Category", "Review Status"
            };
        }

        protected String[] cells(Incident inc)
        {
            return new String[] {
                    inc.incno,
                    Incident.formatDateTime(inc.occurat),
                    inc.brgyname != null ? inc.brgyname + " (" + inc.brgycode + ")" : inc.brgycode,
                    inc.location,
                    inc.inctype,
                    inc.incstat.name()
            };
        }

        protected String emptyHint()
        {
            return "No saved incident matches these filters. A blank result does not prove no incidents occurred outside the selected records.";
        }
    };

    // Vehicle lookup for adding an involved vehicle to an incident
    private final RecordSearch<Vehicle> vehiclePicker = new RecordSearch<>() {

        protected String title()
        {
            return "vehicles";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.exact("Vehicle Plate Number (complete plate)", "v.plateno"),
                    Filter.like("Owner / Operator Name (any part)", "o.ownname"),
                    Filter.choice("Vehicle Category", "v.vehclass", "Private", "ForHire"));
        }

        protected void configure(QueryStructure q)
        {
            q.addTable("vehicle", "v", JoinType.JOIN);
            q.addTable("owner", "o", JoinType.JOIN);
            q.addCondition("owner", ClauseType.ON, "AND",
                    new Statement("o.ownerid", "=", List.of("v.ownerid")));
            q.addTable("privvehicle", "p", JoinType.LEFTJOIN);
            q.addCondition("privvehicle", ClauseType.ON, "AND",
                    new Statement("p.plateno", "=", List.of("v.plateno")));
            q.addTable("hirevehicle", "h", JoinType.LEFTJOIN);
            q.addCondition("hirevehicle", ClauseType.ON, "AND",
                    new Statement("h.plateno", "=", List.of("v.plateno")));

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

            q.addOrder("v.plateno", "ASC");
        }

        protected Vehicle fromRow(Map<String, String> row)
        {
            return Vehicle.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "Plate Number", "Manufacturer", "Model", "Category", "Current Owner" };
        }

        protected String[] cells(Vehicle v)
        {
            return new String[] { v.plateno, v.make, v.model, v.vehclass.name(), v.ownname };
        }
    };

    // Driver lookup for selecting an identified driver on an involvement
    private final RecordSearch<Driver> driverPicker = new RecordSearch<>() {

        protected String title()
        {
            return "drivers";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    Filter.exact("Driver License Number (complete number)", "d.licno"),
                    Filter.like("Driver Full Name (any part)", "d.fullname"),
                    Filter.like("Telephone Number (any part)", "d.phone"));
        }

        protected void configure(QueryStructure q)
        {
            q.addTable("drivers", "d", JoinType.JOIN);
            q.addSelect("d.licno");
            q.addSelect("d.fullname");
            q.addSelect("d.birthdt");
            q.addSelect("d.phone");
            q.addSelect("d.address");
            q.addOrder("d.fullname", "ASC");
            q.addOrder("d.licno", "ASC");
        }

        protected Driver fromRow(Map<String, String> row)
        {
            return Driver.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "Driver License Number", "Full Name", "Birth Date", "Telephone" };
        }

        protected String[] cells(Driver d)
        {
            return new String[] { d.licno, d.fullname, d.birthdt.toString(), d.phone };
        }

        protected boolean oneFilterOnly()
        {
            return true;
        }
    };

    // Main Menu
    public void menu()
    {
        boolean back = false;

        while (!back)
        {
            System.out.println();
            System.out.println("=== Incident & Involvement Management ===");
            System.out.println("[1] - Search / list incidents (view details & manage involvements)");
            System.out.println("[2] - Record a new incident (with involved vehicles)");
            System.out.println("[3] - Correct, close, or reopen an incident");
            System.out.println("[4] - Delete an open incident");
            System.out.println("[5] - Report 3: Barangay Incident Summary");
            System.out.println("[0] - Back to main menu");
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        searchAndOpenIncident();
                        break;
                    case 2:
                        createIncident();
                        break;
                    case 3:
                        Incident toEdit = incidentSearch.find("Select an incident to correct, close, or reopen");
                        if (toEdit != null)
                        {
                            openIncidentWorkspace(toEdit.incno);
                        }
                        break;
                    case 4:
                        Incident toDelete = incidentSearch.find("Select an open incident to delete");
                        if (toDelete != null)
                        {
                            deleteIncident(toDelete);
                        }
                        break;
                    case 5:
                        report();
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

    private void searchAndOpenIncident()
    {
        Incident chosen = incidentSearch.find("Search / list incidents");
        if (chosen == null)
        {
            return;
        }
        openIncidentWorkspace(chosen.incno);
    }

    private void openIncidentWorkspace(String incno)
    {
        boolean back = false;

        while (!back)
        {
            Incident current = loadIncidentById(incno);
            if (current == null)
            {
                System.out.println("Incident " + incno + " no longer exists.");
                return;
            }

            List<Involvement> involvements = loadInvolvements(incno);

            System.out.println();
            System.out.println("=== Incident Details ===");
            showIncident(current);
            System.out.println();
            System.out.println("=== Involved Vehicles (" + involvements.size() + ") ===");
            printInvolvementTable(involvements);

            System.out.println();
            System.out.println("Actions for Incident " + current.incno + ":");
            if (current.isOpen())
            {
                System.out.println("  [1] - Correct incident details");
                System.out.println("  [2] - Close incident");
                System.out.println("  [3] - Manage involved vehicles (Add / Correct / Remove)");
                System.out.println("  [4] - Delete incident");
                System.out.println("  [0] - Back");
            } else
            {
                System.out.println("  [1] - Correct incident details (locked while Closed)");
                System.out.println("  [2] - Reopen incident (requires authorized review)");
                System.out.println("  [3] - Manage involved vehicles (locked while Closed)");
                System.out.println("  [4] - Delete incident (blocked while Closed)");
                System.out.println("  [0] - Back");
            }
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        correctIncident(current);
                        break;
                    case 2:
                        if (current.isOpen())
                        {
                            changeIncidentStatus(current, IncStat.Closed);
                        } else
                        {
                            changeIncidentStatus(current, IncStat.Open);
                        }
                        break;
                    case 3:
                        if (current.isClosed())
                        {
                            System.out.println("This incident is Closed. Reopen it through authorized review before modifying involved vehicles.");
                        } else
                        {
                            manageInvolvements(current.incno);
                        }
                        break;
                    case 4:
                        if (deleteIncident(current))
                        {
                            back = true;
                        }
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

    private void showIncident(Incident inc)
    {
        String brgyDisplay = inc.brgyname != null
                ? inc.brgyname + " (" + inc.brgycode + ")"
                : inc.brgycode;

        System.out.println("  Incident Reference     : " + inc.incno);
        System.out.println("  Occurrence Date & Time : " + Incident.formatDateTime(inc.occurat));
        System.out.println("  Barangay               : " + brgyDisplay);
        System.out.println("  Specific Location      : " + inc.location);
        System.out.println("  Incident Category      : " + inc.inctype);
        System.out.println("  Factual Summary        : " + inc.summary);
        System.out.println("  Review Status          : " + inc.incstat.name());
    }

    private void printInvolvementTable(List<Involvement> list)
    {
        if (list.isEmpty())
        {
            System.out.println("  (No involved vehicles recorded — this incident requires record correction.)");
            return;
        }

        System.out.printf("  %-4s %-14s %-18s %-12s %-28s %-14s%n",
                "No.", "Vehicle Plate", "Driver License", "Role", "Observations", "Dispatch Ref");
        System.out.println("  " + "-".repeat(94));

        for (int i = 0; i < list.size(); i++)
        {
            Involvement inv = list.get(i);
            String driverText = inv.licno != null ? inv.licno : "Unidentified";
            String remarksText = inv.remarks != null ? inv.remarks : "-";
            String dispatchText = inv.dispno != null ? inv.dispno : "-";

            System.out.printf("  %-4d %-14s %-18s %-12s %-28s %-14s%n",
                    i + 1,
                    cut(inv.plateno, 14),
                    cut(driverText, 18),
                    cut(inv.role, 12),
                    cut(remarksText, 28),
                    cut(dispatchText, 14));
        }
    }

    private void createIncident()
    {
        System.out.println();
        System.out.println("=== Record a New Incident ===");
        System.out.println("Fields marked with * are required. Type /cancel at any prompt to stop.");
        System.out.println("Note: An incident must include at least one involved vehicle; both save together.");

        // Incident header fields
        String suggestedId = suggestNextIncidentId();
        String incno = askIncidentReference(suggestedId);

        LocalDateTime occurat = askOccurrenceDateTime(null);
        Map<String, String> barangay = askBarangay(null);
        if (barangay == null)
        {
            System.out.println("No barangays are available in the database. Cannot create incident.");
            return;
        }
        String brgycode = barangay.get("brgycode");
        String brgyname = barangay.get("brgyname");

        String location = askRequiredText("* Specific Location (road or landmark)", "Specific Location", Incident.MAX_LOCATION);
        String inctype = askIncidentCategory(null);
        if (inctype == null)
        {
            System.out.println("No active incident categories are available. Cannot create incident.");
            return;
        }
        String summary = askRequiredText("* Factual Summary", "Factual Summary", Incident.MAX_SUMMARY);

        Incident draftIncident = new Incident(
                incno, occurat, brgycode, brgyname, location, inctype, summary, IncStat.Open);

        // At least one involved vehicle
        System.out.println();
        System.out.println("--- Add Involved Vehicles (* at least 1 vehicle is required) ---");

        List<Involvement> draftInvolvements = new ArrayList<>();
        Map<String, Boolean> vehicleIsPrivateMap = new LinkedHashMap<>();

        while (true)
        {
            System.out.println();
            System.out.println("Currently staged involved vehicles: " + draftInvolvements.size());
            if (!draftInvolvements.isEmpty())
            {
                printInvolvementTable(draftInvolvements);
                System.out.println("  [1] - Add another involved vehicle");
                System.out.println("  [2] - Remove a staged vehicle from this draft");
                System.out.println("  [3] - Proceed to review and save");
                int nextAction = Input.askMenu("Enter a number: ", 3);

                if (nextAction == 2)
                {
                    int removeIdx = Input.askMenu("Enter the row number to remove (1-" + draftInvolvements.size() + "): ",
                            draftInvolvements.size()) - 1;
                    Involvement removed = draftInvolvements.remove(removeIdx);
                    vehicleIsPrivateMap.remove(removed.plateno);
                    System.out.println("Removed vehicle " + removed.plateno + " from draft.");
                    continue;
                } else if (nextAction == 3)
                {
                    break;
                }
            }

            // Pick an existing vehicle
            Vehicle chosenVehicle = vehiclePicker.find("Select an Involved Vehicle (* required)");
            if (chosenVehicle == null)
            {
                if (draftInvolvements.isEmpty())
                {
                    if (!Input.confirm("At least one involved vehicle is required. Try selecting a vehicle again?"))
                    {
                        System.out.println("Creation cancelled. Nothing was saved.");
                        return;
                    }
                }
                continue;
            }

            // Block duplicate vehicle in the same incident
            if (vehicleIsPrivateMap.containsKey(chosenVehicle.plateno))
            {
                System.out.println("Invalid [Vehicle Plate Number]: Vehicle " + chosenVehicle.plateno
                        + " is already added to this incident. Each vehicle may appear at most once per incident.");
                continue;
            }

            Involvement inv = promptInvolvementDetails(incno, occurat, chosenVehicle, null);
            if (inv != null)
            {
                draftInvolvements.add(inv);
                vehicleIsPrivateMap.put(chosenVehicle.plateno, chosenVehicle.isPrivate());
                System.out.println("Added vehicle " + chosenVehicle.plateno + " to incident draft.");
            }
        }

        if (draftInvolvements.isEmpty())
        {
            System.out.println("Invalid [Involved Vehicles]: At least one involved vehicle is required. Nothing was saved.");
            return;
        }

        // Review & confirm
        System.out.println();
        System.out.println("=== Review New Incident ===");
        showIncident(draftIncident);
        System.out.println();
        System.out.println("=== Staged Involved Vehicles (" + draftInvolvements.size() + ") ===");
        printInvolvementTable(draftInvolvements);

        if (!Input.confirm("Save this incident and its involved vehicle(s) together?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Save-time validation
        String incErr = draftIncident.validate();
        if (incErr != null)
        {
            System.out.println("Not saved. " + incErr);
            return;
        }
        if (loadIncidentById(draftIncident.incno) != null)
        {
            System.out.println("Not saved. Invalid [Incident Reference]: Incident " + draftIncident.incno + " already exists.");
            return;
        }

        for (Involvement inv : draftInvolvements)
        {
            boolean isPriv = Boolean.TRUE.equals(vehicleIsPrivateMap.get(inv.plateno));
            String invErr = inv.validate(isPriv);
            if (invErr != null)
            {
                System.out.println("Not saved. " + invErr);
                return;
            }
            if (inv.dispno != null)
            {
                String dispErr = validateDispatchLink(inv.dispno, inv.plateno, draftIncident.occurat);
                if (dispErr != null)
                {
                    System.out.println("Not saved. " + dispErr);
                    return;
                }
            }
        }

        // Atomic transaction (incidents + all involvement rows)
        if (!db.beginTransaction())
        {
            System.out.println("Could not start database transaction. Nothing was saved.");
            return;
        }

        try {
            if (!db.addRecord("incidents", draftIncident.toRecord()))
            {
                db.rollback();
                System.out.println("The incident was NOT saved (see database message above).");
                return;
            }

            for (Involvement inv : draftInvolvements)
            {
                if (!db.addRecord("involvement", inv.toRecord()))
                {
                    db.rollback();
                    System.out.println("Failed to save involved vehicle " + inv.plateno
                            + ". Entire incident creation rolled back.");
                    return;
                }
            }

            if (db.commit())
            {
                System.out.println("Incident " + draftIncident.incno + " and "
                        + draftInvolvements.size() + " involved vehicle(s) were saved.");
            } else
            {
                System.out.println("Commit failed. Nothing was saved.");
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error while saving: " + e.getMessage());
        }
    }

    private void correctIncident(Incident current)
    {
        if (current.isClosed())
        {
            System.out.println("Cannot edit a Closed incident. Reopen it through authorized review first.");
            return;
        }

        System.out.println();
        System.out.println("=== Correct Incident Details ===");
        System.out.println("Saved values (Incident Reference is protected and cannot be changed):");
        showIncident(current);
        System.out.println();
        System.out.println("Press Enter to keep a value. Type /cancel to stop.");

        LocalDateTime newOccurat = askOccurrenceDateTime(current.occurat);

        String newBrgyCode = current.brgycode;
        String newBrgyName = current.brgyname;
        if (Input.confirm("Change Barangay (currently " + current.brgyname + " [" + current.brgycode + "])?"))
        {
            Map<String, String> brgy = askBarangay(current.brgycode);
            if (brgy != null)
            {
                newBrgyCode = brgy.get("brgycode");
                newBrgyName = brgy.get("brgyname");
            }
        }

        String newLocation = askEditText("Specific Location", current.location, Incident.MAX_LOCATION);

        String newIncType = current.inctype;
        if (Input.confirm("Change Incident Category (currently " + current.inctype + ")?"))
        {
            String pickedType = askIncidentCategory(current.inctype);
            if (pickedType != null)
            {
                newIncType = pickedType;
            }
        }

        String newSummary = askEditText("Factual Summary", current.summary, Incident.MAX_SUMMARY);

        Incident updated = new Incident(
                current.incno, newOccurat, newBrgyCode, newBrgyName,
                newLocation, newIncType, newSummary, current.incstat);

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

        // If occurrence timestamp changed, verify consistency with linked dispatches and citations
        if (!updated.occurat.equals(current.occurat))
        {
            LocalDateTime latestDispatchDeparts = latestLinkedDispatchDeparture(current.incno);
            if (latestDispatchDeparts != null && latestDispatchDeparts.isAfter(updated.occurat))
            {
                System.out.println("Not saved. Invalid [Occurrence Date & Time]: Cannot be earlier than a linked dispatch departure ("
                        + Incident.formatDateTime(latestDispatchDeparts) + ").");
                return;
            }

            LocalDateTime earliestCitationIssued = earliestLinkedCitationTime(current.incno);
            if (earliestCitationIssued != null && updated.occurat.isAfter(earliestCitationIssued))
            {
                System.out.println("Not saved. Invalid [Occurrence Date & Time]: Cannot be later than a linked citation issuance ("
                        + Incident.formatDateTime(earliestCitationIssued) + ").");
                return;
            }
        }

        // Show user-friendly change summary
        Map<String, String> dbChanges = new LinkedHashMap<>();
        System.out.println();
        System.out.println("Changes to save for Incident " + current.incno + ":");
        if (!updated.occurat.equals(current.occurat))
        {
            dbChanges.put("occurat", Incident.formatDateTime(updated.occurat));
            System.out.println("  Occurrence Date & Time -> " + Incident.formatDateTime(updated.occurat));
        }
        if (!updated.brgycode.equals(current.brgycode))
        {
            dbChanges.put("brgycode", updated.brgycode);
            System.out.println("  Barangay               -> " + updated.brgyname + " (" + updated.brgycode + ")");
        }
        if (!updated.location.equals(current.location))
        {
            dbChanges.put("location", updated.location);
            System.out.println("  Specific Location      -> " + updated.location);
        }
        if (!updated.inctype.equals(current.inctype))
        {
            dbChanges.put("inctype", updated.inctype);
            System.out.println("  Incident Category      -> " + updated.inctype);
        }
        if (!updated.summary.equals(current.summary))
        {
            dbChanges.put("summary", updated.summary);
            System.out.println("  Factual Summary        -> " + updated.summary);
        }

        if (!Input.confirm("Save these changes?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Concurrency-safe update: only succeeds if all loaded values still match in DB
        List<Statement> stillUnchanged = List.of(
                new Statement("incno", "=", List.of(current.incno)),
                new Statement("occurat", "=", List.of(Incident.formatDateTime(current.occurat))),
                new Statement("brgycode", "=", List.of(current.brgycode)),
                new Statement("location", "=", List.of(current.location)),
                new Statement("inctype", "=", List.of(current.inctype)),
                new Statement("summary", "=", List.of(current.summary)),
                new Statement("incstat", "=", List.of(current.incstat.name())));

        boolean executed = db.updateRecord("incidents", dbChanges, stillUnchanged);
        Incident after = loadIncidentById(current.incno);

        if (after == null)
        {
            System.out.println("The result could not be confirmed (the incident may have been deleted).");
        } else if (after.sameValues(updated))
        {
            System.out.println("Saved. Incident " + current.incno + " has been updated.");
        } else if (executed)
        {
            System.out.println("NOT saved: another user modified this incident after you loaded it.");
            System.out.println("Current saved values (nothing was overwritten):");
            showIncident(after);
        } else
        {
            System.out.println("The correction was NOT saved (see database message above).");
        }
    }

    private void changeIncidentStatus(Incident current, IncStat targetStatus)
    {
        if (targetStatus == IncStat.Open)
        {
            System.out.println();
            System.out.println("WARNING: Incident " + current.incno + " is Closed.");
            System.out.println("Reopening a closed incident requires authorized review.");
            if (!Input.confirm("Confirm authorized review and reopen Incident " + current.incno + "?"))
            {
                System.out.println("Nothing was changed.");
                return;
            }
        } else
        {
            if (!Input.confirm("Close Incident " + current.incno + "? (Closed incidents are locked from ordinary edits)"))
            {
                System.out.println("Nothing was changed.");
                return;
            }
        }

        List<Statement> stillUnchanged = List.of(
                new Statement("incno", "=", List.of(current.incno)),
                new Statement("occurat", "=", List.of(Incident.formatDateTime(current.occurat))),
                new Statement("brgycode", "=", List.of(current.brgycode)),
                new Statement("location", "=", List.of(current.location)),
                new Statement("inctype", "=", List.of(current.inctype)),
                new Statement("summary", "=", List.of(current.summary)),
                new Statement("incstat", "=", List.of(current.incstat.name())));

        boolean executed = db.updateRecord("incidents", Map.of("incstat", targetStatus.name()), stillUnchanged);
        Incident after = loadIncidentById(current.incno);

        if (after != null && after.incstat == targetStatus)
        {
            System.out.println("Incident " + current.incno + " status updated to " + targetStatus.name() + ".");
        } else if (executed)
        {
            System.out.println("NOT saved: another user modified this incident after you loaded it.");
        } else
        {
            System.out.println("Status change failed (see database message above).");
        }
    }

    /* ------------------------------------------------------------------ */
    /* MANAGE INVOLVEMENTS (WITHIN AN OPEN INCIDENT)                      */
    /* ------------------------------------------------------------------ */

    private void manageInvolvements(String incno)
    {
        boolean back = false;

        while (!back)
        {
            Incident incident = loadIncidentById(incno);
            if (incident == null || incident.isClosed())
            {
                System.out.println("Incident " + incno + " is no longer Open. Returning.");
                return;
            }

            List<Involvement> list = loadInvolvements(incno);

            System.out.println();
            System.out.println("=== Manage Involved Vehicles for Incident " + incno + " ===");
            printInvolvementTable(list);
            System.out.println();
            System.out.println("  [1] - Add an involved vehicle");
            System.out.println("  [2] - Correct an existing involvement");
            System.out.println("  [3] - Remove an involvement");
            System.out.println("  [0] - Back to Incident Details");
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        addInvolvementToIncident(incident, list);
                        break;
                    case 2:
                        correctInvolvement(incident, list);
                        break;
                    case 3:
                        removeInvolvement(incident, list);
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

    private void addInvolvementToIncident(Incident incident, List<Involvement> existing)
    {
        Vehicle vehicle = vehiclePicker.find("Select a Vehicle to Add to Incident " + incident.incno);
        if (vehicle == null)
        {
            return;
        }

        for (Involvement inv : existing)
        {
            if (inv.plateno.equalsIgnoreCase(vehicle.plateno))
            {
                System.out.println("Invalid [Vehicle Plate Number]: Vehicle " + vehicle.plateno
                        + " is already recorded in Incident " + incident.incno + ".");
                return;
            }
        }

        Involvement draft = promptInvolvementDetails(incident.incno, incident.occurat, vehicle, null);
        if (draft == null)
        {
            return;
        }

        System.out.println();
        System.out.println("New Involvement for Incident " + incident.incno + ":");
        showInvolvement(draft, vehicle.isPrivate());

        if (!Input.confirm("Save this involved vehicle?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Save-time authoritative validation
        Incident liveInc = loadIncidentById(incident.incno);
        if (liveInc == null || liveInc.isClosed())
        {
            System.out.println("Not saved: Incident " + incident.incno + " is no longer Open.");
            return;
        }
        String err = draft.validate(vehicle.isPrivate());
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }
        if (draft.dispno != null)
        {
            String dispErr = validateDispatchLink(draft.dispno, draft.plateno, liveInc.occurat);
            if (dispErr != null)
            {
                System.out.println("Not saved. " + dispErr);
                return;
            }
        }

        if (db.addRecord("involvement", draft.toRecord()))
        {
            System.out.println("Vehicle " + draft.plateno + " added to Incident " + incident.incno + ".");
        } else
        {
            System.out.println("The involvement was NOT saved (see database message above).");
        }
    }

    private void correctInvolvement(Incident incident, List<Involvement> list)
    {
        if (list.isEmpty())
        {
            System.out.println("There are no involved vehicles to correct.");
            return;
        }

        int pick = Input.askMenu("Select involvement row to correct (1-" + list.size() + "): ", list.size());
        Involvement current = list.get(pick - 1);
        Vehicle vehicle = loadVehicleByPlate(current.plateno);
        if (vehicle == null)
        {
            System.out.println("Could not load vehicle details for " + current.plateno + ".");
            return;
        }

        int citedCount = countCitationsForInvolvement(incident.incno, current.plateno);
        if (citedCount < 0)
        {
            System.out.println("Could not verify citation references. Nothing was changed.");
            return;
        }

        System.out.println();
        System.out.println("Saved Involvement (Vehicle Plate Number is protected and cannot be changed):");
        showInvolvement(current, vehicle.isPrivate());
        if (citedCount > 0)
        {
            System.out.println("Note: " + citedCount + " citation(s) reference this involvement. Driver identity is locked.");
        }

        // Driver correction
        String newLicno = current.licno;
        if (citedCount == 0 && Input.confirm("Change Driver License Number (currently "
                + (current.licno != null ? current.licno : "Unidentified") + ")?"))
        {
            if (Input.confirm("Driver corrections require confirmed review while Open. Proceed?"))
            {
                newLicno = askOptionalDriver();
            }
        } else if (citedCount > 0 && Input.confirm("Attempt to change Driver License Number?"))
        {
            System.out.println("Invalid [Driver License Number]: Cannot change driver because "
                    + citedCount + " citation(s) reference this involvement.");
        }

        // Participation Role
        String newRole = current.role;
        if (Input.confirm("Change Participation Role (currently " + current.role + ")?"))
        {
            String pickedRole = askParticipationRole(current.role);
            if (pickedRole != null)
            {
                newRole = pickedRole;
            }
        }

        // Observations (optional, allow clearing with /clear)
        String newRemarks = askEditOptionalText("Observations (type /clear to leave blank)", current.remarks, Involvement.MAX_REMARKS);

        // Dispatch Reference (ForHire only)
        String newDispno = current.dispno;
        if (vehicle.isPrivate())
        {
            newDispno = null;
            System.out.println("Verified Dispatch Reference: N/A (Private vehicle).");
        } else if (Input.confirm("Change Verified Dispatch Reference (currently "
                + (current.dispno != null ? current.dispno : "None") + ")?"))
        {
            newDispno = askOptionalDispatch(vehicle.plateno, incident.occurat);
        }

        Involvement updated = new Involvement(
                current.incno, current.plateno, newLicno, newRole, newRemarks, newDispno);

        if (updated.sameValues(current))
        {
            System.out.println("No changes were entered. Nothing was saved.");
            return;
        }

        String err = updated.validate(vehicle.isPrivate());
        if (err != null)
        {
            System.out.println("Not saved. " + err);
            return;
        }
        if (updated.dispno != null)
        {
            String dispErr = validateDispatchLink(updated.dispno, updated.plateno, incident.occurat);
            if (dispErr != null)
            {
                System.out.println("Not saved. " + dispErr);
                return;
            }
        }

        System.out.println();
        System.out.println("Updated Involvement:");
        showInvolvement(updated, vehicle.isPrivate());

        if (!Input.confirm("Save these changes?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Concurrency & status check inside transaction
        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was saved.");
            return;
        }

        try {
            Incident liveInc = loadIncidentById(incident.incno);
            Involvement liveInv = loadSingleInvolvement(current.incno, current.plateno);

            if (liveInc == null || liveInc.isClosed())
            {
                db.rollback();
                System.out.println("NOT saved: Incident " + incident.incno + " is no longer Open.");
                return;
            }
            if (liveInv == null || !liveInv.sameValues(current))
            {
                db.rollback();
                System.out.println("NOT saved: another user modified or removed this involvement after you loaded it.");
                return;
            }

            Map<String, String> changes = new LinkedHashMap<>();
            changes.put("licno", updated.licno);
            changes.put("role", updated.role);
            changes.put("remarks", updated.remarks);
            changes.put("dispno", updated.dispno);

            List<Statement> byKey = List.of(
                    new Statement("incno", "=", List.of(current.incno)),
                    new Statement("plateno", "=", List.of(current.plateno)));

            if (!db.updateRecord("involvement", changes, byKey))
            {
                db.rollback();
                System.out.println("The involvement was NOT updated (see database message above).");
                return;
            }

            if (db.commit())
            {
                System.out.println("Saved. Involvement for " + current.plateno + " has been updated.");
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

    private void removeInvolvement(Incident incident, List<Involvement> list)
    {
        if (list.isEmpty())
        {
            System.out.println("There are no involved vehicles to remove.");
            return;
        }
        if (list.size() <= 1)
        {
            System.out.println("Cannot remove the only involved vehicle. A retained incident must have at least one involvement.");
            System.out.println("If the entire incident was entered in error, delete the incident instead.");
            return;
        }

        int pick = Input.askMenu("Select involvement row to remove (1-" + list.size() + "): ", list.size());
        Involvement target = list.get(pick - 1);

        int citedCount = countCitationsForInvolvement(incident.incno, target.plateno);
        if (citedCount < 0)
        {
            System.out.println("Could not check linked citations. Nothing was removed.");
            return;
        }
        if (citedCount > 0)
        {
            System.out.println("Cannot remove vehicle " + target.plateno + ": " + citedCount
                    + " citation(s) still reference this involvement.");
            return;
        }

        System.out.println();
        System.out.println("About to remove vehicle " + target.plateno + " from Incident " + incident.incno + ".");
        if (target.dispno != null)
        {
            System.out.println("Note: Linked dispatch verification " + target.dispno + " will remain intact.");
        }

        if (!Input.confirm("Confirm removal of " + target.plateno + " from Incident " + incident.incno + "?"))
        {
            System.out.println("Nothing was removed.");
            return;
        }

        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was removed.");
            return;
        }

        try {
            Incident liveInc = loadIncidentById(incident.incno);
            List<Involvement> liveList = loadInvolvements(incident.incno);
            if (liveInc == null || liveInc.isClosed() || liveList.size() <= 1)
            {
                db.rollback();
                System.out.println("NOT removed: incident status or involvement count changed.");
                return;
            }

            List<Statement> byKey = List.of(
                    new Statement("incno", "=", List.of(target.incno)),
                    new Statement("plateno", "=", List.of(target.plateno)));

            if (!db.deleteRecord("involvement", byKey))
            {
                db.rollback();
                System.out.println("Removal failed (see database message above).");
                return;
            }

            if (db.commit())
            {
                System.out.println("Vehicle " + target.plateno + " was removed from Incident " + incident.incno + ".");
            } else
            {
                System.out.println("Commit failed. Nothing was removed.");
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error: " + e.getMessage());
        }
    }

    private void showInvolvement(Involvement inv, boolean isPrivate)
    {
        System.out.println("  Vehicle Plate Number        : " + inv.plateno);
        System.out.println("  Driver License Number       : " + (inv.licno != null ? inv.licno : "Unidentified / Unattended"));
        System.out.println("  Participation Role          : " + inv.role);
        System.out.println("  Observations                : " + (inv.remarks != null ? inv.remarks : "-"));
        String dispDisplay = isPrivate
                ? "N/A (Private vehicle)"
                : (inv.dispno != null ? inv.dispno : "None (unverified)");
        System.out.println("  Verified Dispatch Reference : " + dispDisplay);
    }

    /* ------------------------------------------------------------------ */
    /* CONTROLLED DELETION OF AN INCIDENT                                 */
    /* ------------------------------------------------------------------ */

    private boolean deleteIncident(Incident incident)
    {
        Incident live = loadIncidentById(incident.incno);
        if (live == null)
        {
            System.out.println("Incident " + incident.incno + " no longer exists.");
            return false;
        }

        System.out.println();
        showIncident(live);

        if (live.isClosed())
        {
            System.out.println();
            System.out.println("This incident CANNOT be deleted because its Review Status is Closed.");
            System.out.println("Only Open incidents with no linked citations may be deleted.");
            return false;
        }

        int linkedCitations = countCitationsForIncident(live.incno);
        if (linkedCitations < 0)
        {
            System.out.println("Could not check linked citations. Nothing was deleted.");
            return false;
        }
        if (linkedCitations > 0)
        {
            System.out.println();
            System.out.println("This incident CANNOT be deleted because " + linkedCitations
                    + " citation(s) still reference Incident " + live.incno + ".");
            return false;
        }

        List<Involvement> involvements = loadInvolvements(live.incno);
        System.out.println("Supporting involved vehicle records to be explicitly removed: " + involvements.size());
        System.out.println("Note: Any linked dispatch verifications are maintained independently and will NOT be deleted.");

        if (!Input.confirmByTyping("Incident Reference", live.incno))
        {
            System.out.println("Deletion cancelled. Nothing was deleted.");
            return false;
        }

        // Explicit transactional deletion: remove involvement rows first, then the incident row
        if (!db.beginTransaction())
        {
            System.out.println("Could not start transaction. Nothing was deleted.");
            return false;
        }

        try {
            Incident recheck = loadIncidentById(live.incno);
            if (recheck == null || recheck.isClosed() || countCitationsForIncident(live.incno) != 0)
            {
                db.rollback();
                System.out.println("NOT deleted: incident status or citation references changed.");
                return false;
            }

            List<Statement> byIncno = List.of(new Statement("incno", "=", List.of(live.incno)));

            if (!db.deleteRecord("involvement", byIncno) || !db.deleteRecord("incidents", byIncno))
            {
                db.rollback();
                System.out.println("Incident was NOT deleted (see database message above).");
                return false;
            }

            if (db.commit())
            {
                System.out.println("Incident " + live.incno + " and its " + involvements.size()
                        + " supporting involvement(s) were deleted.");
                return true;
            } else
            {
                System.out.println("Commit failed. Nothing was deleted.");
                return false;
            }
        } catch (Exception e)
        {
            db.rollback();
            System.out.println("Unexpected error: " + e.getMessage());
            return false;
        }
    }

    /* ------------------------------------------------------------------ */
    /* REPORT 3: BARANGAY INCIDENT SUMMARY                                */
    /* ------------------------------------------------------------------ */

    // Public so the Reports menu in Main can call it too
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
        System.out.println("=== Report 3: Barangay Incident Summary ===");
        System.out.println("Type /cancel at any prompt to stop.");

        // Inclusive occurrence period
        Input.Period period = Input.askPeriod("Occurred From", "Occurred Until (whole day included)");
        LocalDate start = period.start();
        LocalDate end = period.end();

        // Barangay filter (specific barangay or All)
        List<Map<String, String>> barangays = loadLookupRows("barangay", "brgycode", "brgyname", null, false);
        String brgyCode = null;
        String brgyLabel = "All barangays";
        if (!barangays.isEmpty())
        {
            System.out.println("Barangay (enter a number):");
            for (int i = 0; i < barangays.size(); i++)
            {
                Map<String, String> b = barangays.get(i);
                System.out.println("  [" + (i + 1) + "] " + b.get("brgyname") + " (" + b.get("brgycode") + ")");
            }
            System.out.println("  [" + (barangays.size() + 1) + "] All barangays");
            int bChoice = Input.askMenu("Enter a number: ", barangays.size() + 1);
            if (bChoice <= barangays.size())
            {
                Map<String, String> picked = barangays.get(bChoice - 1);
                brgyCode = picked.get("brgycode");
                brgyLabel = picked.get("brgyname") + " (" + brgyCode + ")";
            }
        }

        // Incident Category filter
        List<Map<String, String>> categories = loadLookupRows("inctype", "name", "descr", null, false);
        String incType = null;
        System.out.println("Incident Category (enter a number):");
        for (int i = 0; i < categories.size(); i++)
        {
            System.out.println("  [" + (i + 1) + "] " + categories.get(i).get("name"));
        }
        System.out.println("  [" + (categories.size() + 1) + "] All categories");
        int catChoice = Input.askMenu("Enter a number: ", categories.size() + 1);
        if (catChoice <= categories.size())
        {
            incType = categories.get(catChoice - 1).get("name");
        }

        // Review Status filter
        System.out.println("Review Status (enter a number):");
        System.out.println("  [1] Open");
        System.out.println("  [2] Closed");
        System.out.println("  [3] All statuses");
        int statChoice = Input.askMenu("Enter a number: ", 3);
        String incStat = (statChoice == 1) ? "Open" : (statChoice == 2 ? "Closed" : null);

        // Optional minimum incident count
        int minimum = Input.askMinimum("Minimum Incident Count per barangay (press Enter for no minimum): ");

        // COUNT(DISTINCT inc.incno) avoids join inflation, LEFT JOIN keeps 0-involvement incidents
        QueryStructure q = new QueryStructure();
        q.addTable("incidents", "inc", JoinType.JOIN);
        q.addTable("barangay", "b", JoinType.JOIN);
        q.addCondition("barangay", ClauseType.ON, "AND",
                new Statement("b.brgycode", "=", List.of("inc.brgycode")));

        q.addTable("involvement", "inv", JoinType.LEFTJOIN);
        q.addCondition("involvement", ClauseType.ON, "AND",
                new Statement("inv.incno", "=", List.of("inc.incno")));

        q.addSelect("b.brgycode");
        q.addSelect("b.brgyname");
        q.addSelect("COUNT(DISTINCT inc.incno) AS incident_count");
        q.addSelect("COUNT(inv.plateno) AS involvement_count");

        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.occurat", ">=", List.of(start.toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.occurat", "<", List.of(end.plusDays(1).toString())));

        if (brgyCode != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.brgycode", "=", List.of(brgyCode)));
        }
        if (incType != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.inctype", "=", List.of(incType)));
        }
        if (incStat != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.incstat", "=", List.of(incStat)));
        }

        q.addGroup("b.brgycode");
        q.addGroup("b.brgyname");

        if (minimum > 0)
        {
            q.addCondition(null, ClauseType.HAVING, "AND",
                    new Statement("COUNT(DISTINCT inc.incno)", ">=", List.of(String.valueOf(minimum))));
        }

        q.addOrder("COUNT(DISTINCT inc.incno)", "DESC");
        q.addOrder("b.brgycode", "ASC");

        boolean ok = db.getQuery(q);

        // Header showing all selected filters
        System.out.println();
        System.out.println("=== Report 3: Barangay Incident Summary ===");
        System.out.println("Occurrence Period : " + start + " to " + end + " (both days included)");
        System.out.println("Barangay          : " + brgyLabel);
        System.out.println("Incident Category : " + (incType != null ? incType : "All categories"));
        System.out.println("Review Status     : " + (incStat != null ? incStat : "All statuses"));
        System.out.println("Minimum Incidents : " + (minimum > 0 ? minimum : "None"));
        System.out.println("Note              : Uses CURRENT stored review statuses. Barangays without qualifying incidents are not displayed.");
        System.out.println();

        if (!ok)
        {
            System.out.println("The report could not be generated. See database message above.");
            return;
        }

        if (q.resultTable.isEmpty())
        {
            System.out.println("No barangays have qualifying incidents for these filters.");
            System.out.println("This only reflects the selected period and filters; it does not prove no incidents occurred elsewhere.");
            return;
        }

        System.out.printf("%-14s %-28s %12s %20s%n",
                "Barangay Code", "Barangay Name", "Incidents", "Vehicle Involvements");
        System.out.println("-".repeat(78));

        int totalIncidents = 0;
        int totalInvolvements = 0;

        for (Map<String, String> row : q.resultTable)
        {
            int incCount = Integer.parseInt(row.get("incident_count"));
            int invCount = Integer.parseInt(row.get("involvement_count"));
            totalIncidents += incCount;
            totalInvolvements += invCount;

            System.out.printf("%-14s %-28s %12d %20d%n",
                    cut(row.get("brgycode"), 14),
                    cut(row.get("brgyname"), 28),
                    incCount,
                    invCount);
        }

        System.out.println("-".repeat(78));
        System.out.println("Barangays listed: " + q.resultTable.size()
                + " | Total Incidents: " + totalIncidents
                + " | Total Vehicle Involvements: " + totalInvolvements);

        // Flag any qualifying incidents that are temporarily missing involvement records
        List<String> missingInvIncidents = findZeroInvolvementIncidents(start, end, brgyCode, incType, incStat);
        if (!missingInvIncidents.isEmpty())
        {
            System.out.println();
            System.out.println("RECORD CORRECTION NOTICE: The following qualifying incident(s) have 0 involvement records");
            System.out.println("and should be reviewed for record correction: " + String.join(", ", missingInvIncidents));
        }
    }

    /* ------------------------------------------------------------------ */
    /* INVOLVEMENT & LOOKUP PROMPTS                                       */
    /* ------------------------------------------------------------------ */

    private Involvement promptInvolvementDetails(
            String incno, LocalDateTime occurat, Vehicle vehicle, Involvement current)
    {
        System.out.println();
        System.out.println("Selected Vehicle: " + vehicle.plateno + " (" + vehicle.make + " " + vehicle.model
                + ", " + vehicle.vehclass.name() + ")");

        // Driver (optional)
        String licno = askOptionalDriver();

        // Participation Role (* required, with descriptions and use_case guidance)
        String role = askParticipationRole(current != null ? current.role : null);
        if (role == null)
        {
            System.out.println("No active participation roles are available.");
            return null;
        }

        // Observations (optional)
        String remarks = askOptionalText("Observations (optional — press Enter to leave blank)",
                "Observations", Involvement.MAX_REMARKS);

        // Verified Dispatch Reference (ForHire only; N/A for Private)
        String dispno = null;
        if (vehicle.isPrivate())
        {
            System.out.println("Verified Dispatch Reference: N/A (Private vehicles cannot be linked to dispatch verifications).");
        } else
        {
            dispno = askOptionalDispatch(vehicle.plateno, occurat);
        }

        Involvement inv = new Involvement(incno, vehicle.plateno, licno, role, remarks, dispno);
        String err = inv.validate(vehicle.isPrivate());
        if (err != null)
        {
            System.out.println(err);
            return null;
        }
        return inv;
    }

    private String askOptionalDriver()
    {
        if (!Input.confirm("Is the driver identified? (Driver License Number is optional)"))
        {
            return null;
        }
        Driver driver = driverPicker.find("Select an Identified Driver");
        if (driver == null)
        {
            System.out.println("No driver selected; leaving Driver License Number blank (unidentified).");
            return null;
        }
        return driver.licno;
    }

    private String askOptionalDispatch(String plateno, LocalDateTime occurat)
    {
        if (!Input.confirm("Link an existing Verified Dispatch Reference for ForHire vehicle " + plateno + "? (optional)"))
        {
            return null;
        }

        // Only existing dispatches for the SAME vehicle with departs <= occurat
        // (confat may be later than occurat)
        QueryStructure q = new QueryStructure();
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addSelect("dp.dispno");
        q.addSelect("dp.plateno");
        q.addSelect("dp.runref");
        q.addSelect("dp.departs");
        q.addSelect("dp.origin");
        q.addSelect("dp.dest");
        q.addSelect("dp.confat");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.plateno", "=", List.of(plateno)));
        q.addCondition(null, ClauseType.WHERE, "AND",
                new Statement("dp.departs", "<=", List.of(Incident.formatDateTime(occurat))));
        q.addOrder("dp.departs", "DESC");
        q.addOrder("dp.dispno", "ASC");

        if (!db.getQuery(q))
        {
            System.out.println("Could not search dispatch verifications. Leaving Verified Dispatch Reference blank.");
            return null;
        }

        if (q.resultTable.isEmpty())
        {
            System.out.println("No eligible dispatch verifications found for " + plateno
                    + " departing on or before " + Incident.formatDateTime(occurat) + ".");
            System.out.println("Leaving Verified Dispatch Reference blank (new verifications are recorded under Vehicle Management).");
            return null;
        }

        List<Dispatch> eligible = new ArrayList<>();
        for (Map<String, String> row : q.resultTable)
        {
            eligible.add(Dispatch.fromRow(row));
        }

        System.out.println();
        System.out.println("Eligible Verified Dispatches for " + plateno + " (departure <= occurrence):");
        int limit = Math.min(eligible.size(), 15);
        for (int i = 0; i < limit; i++)
        {
            Dispatch d = eligible.get(i);
            System.out.printf("  [%d] %s | Run: %s | Departs: %s | %s -> %s | Confirmed: %s%n",
                    i + 1, d.dispno, d.runref, Dispatch.formatDateTime(d.departs),
                    cut(d.origin, 18), cut(d.dest, 18), Dispatch.formatDateTime(d.confat));
        }
        System.out.println("  [" + (limit + 1) + "] None (leave Verified Dispatch Reference blank)");

        int pick = Input.askMenu("Enter a number: ", limit + 1);
        if (pick <= limit)
        {
            return eligible.get(pick - 1).dispno;
        }
        return null;
    }

    private Map<String, String> askBarangay(String currentCode)
    {
        List<Map<String, String>> rows = loadLookupRows("barangay", "brgycode", "brgyname", null, false);
        if (rows.isEmpty())
        {
            return null;
        }

        System.out.println("* Barangay" + (currentCode != null ? " (current: " + currentCode + ")" : "") + ":");
        for (int i = 0; i < rows.size(); i++)
        {
            Map<String, String> r = rows.get(i);
            System.out.println("  [" + (i + 1) + "] " + r.get("brgyname") + " (" + r.get("brgycode") + ")");
        }
        int pick = Input.askMenu("Enter a number: ", rows.size());
        return rows.get(pick - 1);
    }

    private String askIncidentCategory(String currentType)
    {
        List<Map<String, String>> rows = loadLookupRows("inctype", "name", "descr", null, true);
        if (rows.isEmpty())
        {
            return null;
        }

        System.out.println("* Incident Category" + (currentType != null ? " (current: " + currentType + ")" : "") + ":");
        for (int i = 0; i < rows.size(); i++)
        {
            Map<String, String> r = rows.get(i);
            System.out.println("  [" + (i + 1) + "] " + r.get("name") + " - " + r.get("descr"));
        }
        int pick = Input.askMenu("Enter a number: ", rows.size());
        return rows.get(pick - 1).get("name");
    }

    private String askParticipationRole(String currentRole)
    {
        List<Map<String, String>> rows = loadLookupRows("invrole", "name", "descr", "use_case", true);
        if (rows.isEmpty())
        {
            return null;
        }

        System.out.println("* Participation Role" + (currentRole != null ? " (current: " + currentRole + ")" : "") + ":");
        for (int i = 0; i < rows.size(); i++)
        {
            Map<String, String> r = rows.get(i);
            System.out.println("  [" + (i + 1) + "] " + r.get("name") + " - " + r.get("descr"));
            System.out.println("      Guidance: " + r.get("use_case"));
        }
        int pick = Input.askMenu("Enter a number: ", rows.size());
        return rows.get(pick - 1).get("name");
    }

    private String askIncidentReference(String suggestedId)
    {
        while (true)
        {
            String prompt = suggestedId != null
                    ? "* Incident Reference [Enter for " + suggestedId + "]: "
                    : "* Incident Reference (e.g., I2500731): ";
            String raw = ask(prompt);
            String value = (raw.isEmpty() && suggestedId != null) ? suggestedId : raw;

            String err = Incident.checkText("Incident Reference", value, Incident.MAX_INCNO);
            if (err != null)
            {
                System.out.println(err + " Please try again.");
                continue;
            }
            if (loadIncidentById(value) != null)
            {
                System.out.println("Invalid [Incident Reference]: Incident " + value
                        + " already exists. Enter a different reference.");
                continue;
            }
            return value;
        }
    }

    private LocalDateTime askOccurrenceDateTime(LocalDateTime current)
    {
        while (true)
        {
            String prompt = current == null
                    ? "* Occurrence Date & Time (YYYY-MM-DD HH:MM): "
                    : "Occurrence Date & Time (YYYY-MM-DD HH:MM) [" + Incident.formatDateTime(current) + "]: ";
            String raw = ask(prompt);
            if (raw.isEmpty() && current != null)
            {
                return current;
            }
            try {
                return Incident.parseDateTime(raw);
            } catch (IllegalArgumentException e)
            {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    private String askRequiredText(String promptLabel, String fieldLabel, int max)
    {
        while (true)
        {
            String value = ask(promptLabel + ": ");
            String err = Incident.checkText(fieldLabel, value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    private String askEditText(String fieldLabel, String current, int max)
    {
        while (true)
        {
            String value = ask(fieldLabel + " [" + current + "]: ");
            if (value.isEmpty())
            {
                return current;
            }
            String err = Incident.checkText(fieldLabel, value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    private String askOptionalText(String promptLabel, String fieldLabel, int max)
    {
        while (true)
        {
            String value = ask(promptLabel + ": ");
            if (value.isEmpty())
            {
                return null;
            }
            String err = Involvement.checkOptional(fieldLabel, value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    private String askEditOptionalText(String promptLabel, String current, int max)
    {
        while (true)
        {
            String shown = current != null ? current : "-";
            String value = ask(promptLabel + " [" + shown + "]: ");
            if (value.isEmpty())
            {
                return current;
            }
            if (value.equalsIgnoreCase("/clear"))
            {
                return null;
            }
            String err = Involvement.checkOptional("Observations", value, max);
            if (err == null)
            {
                return value.trim();
            }
            System.out.println(err + " Please try again.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* DATABASE QUERY HELPERS                                             */
    /* ------------------------------------------------------------------ */

    /**
     * Suggests the next numeric Incident Reference (e.g., I2500731) by scanning
     * existing I####### IDs and ignoring non-numeric test IDs such as I25X0001.
     */
    private String suggestNextIncidentId()
    {
        QueryStructure q = new QueryStructure();
        q.addTable("incidents", "i", JoinType.JOIN);
        q.addSelect("i.incno");

        if (!db.getQuery(q))
        {
            return null;
        }

        int maxNum = 2500000;
        for (Map<String, String> row : q.resultTable)
        {
            String id = row.get("incno");
            if (id != null && id.matches("I\\d{7}"))
            {
                int num = Integer.parseInt(id.substring(1));
                if (num > maxNum)
                {
                    maxNum = num;
                }
            }
        }
        return String.format("I%07d", maxNum + 1);
    }

    private Incident loadIncidentById(String incno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("incidents", "i", JoinType.JOIN);
        q.addTable("barangay", "b", JoinType.JOIN);
        q.addCondition("barangay", ClauseType.ON, "AND",
                new Statement("b.brgycode", "=", List.of("i.brgycode")));
        q.addSelect("i.incno");
        q.addSelect("i.occurat");
        q.addSelect("i.brgycode");
        q.addSelect("b.brgyname");
        q.addSelect("i.location");
        q.addSelect("i.inctype");
        q.addSelect("i.summary");
        q.addSelect("i.incstat");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("i.incno", "=", List.of(incno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }
        return Incident.fromRow(q.resultTable.get(0));
    }

    private List<Involvement> loadInvolvements(String incno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("involvement", "inv", JoinType.JOIN);
        q.addSelect("inv.incno");
        q.addSelect("inv.plateno");
        q.addSelect("inv.licno");
        q.addSelect("inv.role");
        q.addSelect("inv.remarks");
        q.addSelect("inv.dispno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inv.incno", "=", List.of(incno)));
        q.addOrder("inv.plateno", "ASC");

        List<Involvement> list = new ArrayList<>();
        if (db.getQuery(q))
        {
            for (Map<String, String> row : q.resultTable)
            {
                list.add(Involvement.fromRow(row));
            }
        }
        return list;
    }

    private Involvement loadSingleInvolvement(String incno, String plateno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("involvement", "inv", JoinType.JOIN);
        q.addSelect("inv.incno");
        q.addSelect("inv.plateno");
        q.addSelect("inv.licno");
        q.addSelect("inv.role");
        q.addSelect("inv.remarks");
        q.addSelect("inv.dispno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inv.incno", "=", List.of(incno)));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inv.plateno", "=", List.of(plateno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }
        return Involvement.fromRow(q.resultTable.get(0));
    }

    private Vehicle loadVehicleByPlate(String plateno)
    {
        List<Vehicle> found = vehiclePicker.query(List.of(plateno, "", ""));
        if (found == null || found.isEmpty())
        {
            return null;
        }
        return found.get(0);
    }

    private String validateDispatchLink(String dispno, String expectedPlate, LocalDateTime occurat)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addSelect("dp.dispno");
        q.addSelect("dp.plateno");
        q.addSelect("dp.runref");
        q.addSelect("dp.departs");
        q.addSelect("dp.origin");
        q.addSelect("dp.dest");
        q.addSelect("dp.confat");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("dp.dispno", "=", List.of(dispno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return "Invalid [Verified Dispatch Reference]: Dispatch " + dispno + " does not exist.";
        }

        Dispatch d = Dispatch.fromRow(q.resultTable.get(0));
        if (!d.plateno.equalsIgnoreCase(expectedPlate))
        {
            return "Invalid [Verified Dispatch Reference]: Dispatch " + dispno
                    + " belongs to vehicle " + d.plateno + ", not " + expectedPlate + ".";
        }
        if (d.departs.isAfter(occurat))
        {
            return "Invalid [Verified Dispatch Reference]: Dispatch departure ("
                    + Dispatch.formatDateTime(d.departs)
                    + ") cannot be later than incident occurrence ("
                    + Incident.formatDateTime(occurat) + ").";
        }
        return null;
    }

    private LocalDateTime latestLinkedDispatchDeparture(String incno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("involvement", "inv", JoinType.JOIN);
        q.addTable("dispatches", "dp", JoinType.JOIN);
        q.addCondition("dispatches", ClauseType.ON, "AND",
                new Statement("dp.dispno", "=", List.of("inv.dispno")));
        q.addSelect("MAX(dp.departs) AS latest");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inv.incno", "=", List.of(incno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }
        String raw = q.resultTable.get(0).get("latest");
        return raw != null ? Dispatch.parseDateTime(raw) : null;
    }

    private LocalDateTime earliestLinkedCitationTime(String incno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("citations", "c", JoinType.JOIN);
        q.addSelect("MIN(c.issuedat) AS earliest");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.incno", "=", List.of(incno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return null;
        }
        String raw = q.resultTable.get(0).get("earliest");
        return raw != null ? Incident.parseDateTime(raw) : null;
    }

    private int countCitationsForIncident(String incno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("citations", "c", JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.incno", "=", List.of(incno)));
        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }
        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    private int countCitationsForInvolvement(String incno, String plateno)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("citations", "c", JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.incno", "=", List.of(incno)));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.plateno", "=", List.of(plateno)));
        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }
        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    private List<Map<String, String>> loadLookupRows(
            String table, String col1, String col2, String col3, boolean activeOnly)
    {
        QueryStructure q = new QueryStructure();
        q.addTable(table, "t", JoinType.JOIN);
        q.addSelect("t." + col1);
        q.addSelect("t." + col2);
        if (col3 != null)
        {
            q.addSelect("t." + col3);
        }
        if (activeOnly)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("t.active", "=", List.of("1")));
        }
        q.addOrder("t." + col1, "ASC");

        if (!db.getQuery(q))
        {
            return List.of();
        }
        return q.resultTable;
    }

    private List<String> findZeroInvolvementIncidents(
            LocalDate start, LocalDate end, String brgyCode, String incType, String incStat)
    {
        QueryStructure q = new QueryStructure();
        q.addTable("incidents", "inc", JoinType.JOIN);
        q.addTable("involvement", "inv", JoinType.LEFTJOIN);
        q.addCondition("involvement", ClauseType.ON, "AND",
                new Statement("inv.incno", "=", List.of("inc.incno")));

        q.addSelect("inc.incno");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.occurat", ">=", List.of(start.toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.occurat", "<", List.of(end.plusDays(1).toString())));
        if (brgyCode != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.brgycode", "=", List.of(brgyCode)));
        }
        if (incType != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.inctype", "=", List.of(incType)));
        }
        if (incStat != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("inc.incstat", "=", List.of(incStat)));
        }
        q.addGroup("inc.incno");
        q.addCondition(null, ClauseType.HAVING, "AND", new Statement("COUNT(inv.plateno)", "=", List.of("0")));
        q.addOrder("inc.incno", "ASC");

        List<String> ids = new ArrayList<>();
        if (db.getQuery(q))
        {
            for (Map<String, String> row : q.resultTable)
            {
                ids.add(row.get("incno"));
            }
        }
        return ids;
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