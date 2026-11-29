package main;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import model.Citation;
import model.DatabaseService;
import model.Driver;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.JoinType;
import model.QueryStructure.Statement;
import static main.Input.ask;
import static main.Input.cut;

/**
 * MEMBER 2: Driver management (search, register, correct, delete) and Report 2.
 *
 * Only the public DatabaseService methods are used (getQuery, addRecord, updateRecord, deleteRecord).
 *
 * Search, paging and the result table are now handled by RecordSearch (see driverSearch below).
 *
 * SHARED HELPERS USED IN THIS FILE (other members can copy the same calls):
 *   RecordSearch                    search, list and pick a record          (driverSearch)
 *   Input.ask / Input.cut           read a line with /cancel, shorten text  (static imports)
 *   Input.confirm                   yes/no before saving                    (register, correct)
 *   Input.confirmByTyping           type the key before a delete            (deleteDriver)
 *   Input.askPeriod                 start and end date, checked together    (runReport)
 *   Input.askMenu                   numbered menu choice                    (runReport)
 *   Input.askMinimum                optional whole number                   (runReport)
 *   Input.Cancelled                 caught by the menu so /cancel goes back (menu, report)
 */
public class DriverView {


    private final Scanner sc = Main.sc;
    private final DatabaseService db = Main.DB;

    /*
     * HOW RecordSearch IS USED HERE
     *
     * RecordSearch<T> is a generic "filter, list, pick one" search (see RecordSearch.java).
     * It already knows how to ask for the filters, run the query, page the results and let the user pick a row.
     * It knows nothing about drivers, so this anonymous subclass fills in the driver-specific parts:
     *
     *   title()            plural name used in messages ("3 drivers found")
     *   filters()          the prompts the user sees and the column each one filters on
     *   configure()        table, selected columns and ordering of the base query
     *   fromRow()          turns one result row into a Driver
     *   headers(), cells() column titles and values of the printed table
     *
     * This view then uses it in two ways:
     *   driverSearch.find(heading)  interactive: asks the filters, shows the list, returns the chosen Driver (or null)
     *   driverSearch.query(values)  silent: no prompts, returns every matching Driver (or null if the query failed)
     */
    private final RecordSearch<Driver> driverSearch = new RecordSearch<>() {

        // Used in messages such as "3 drivers found" and "No drivers found for: ..."
        protected String title()
        {
            return "drivers";
        }

        // Filter(prompt shown to the user, column in the query, exact match?)
        // true  = column = value (the complete value)
        // false = column LIKE '%value%' (any part of the value)
        // The ORDER of this list is the order of the values passed to driverSearch.query(...)
        protected List<Filter> filters()
        {
            return List.of(
                    new Filter("License number (the complete number)", "d.licno", true),
                    new Filter("Name (any part of the full name)", "d.fullname", false),
                    new Filter("Phone (any part of the number)", "d.phone", false));
        }

        // The fixed part of the query: table, columns and ordering.
        // RecordSearch adds the WHERE conditions itself, only for the filters the user filled in.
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

        // Converts one result row (column label -> value) into the object the search returns
        protected Driver fromRow(Map<String, String> row)
        {
            return Driver.fromRow(row);
        }

        // Column titles of the result table. cells() below must have the same number of entries, in the same order.
        protected String[] headers()
        {
            return new String[] { "License", "Full name", "Birth date", "Phone", "Address" };
        }

        // The values of one table row for this driver
        protected String[] cells(Driver d)
        {
            return new String[] { d.licno, d.fullname, d.birthdt.toString(), d.phone, d.address };
        }
        // Spec says license number OR name OR phone: one filter is enough
        protected boolean oneFilterOnly()
        {
            return true;
        }
    };

    /* ------------------------------------------------------------------ */
    /* MENU                                                               */
    /* ------------------------------------------------------------------ */

    public void menu()
    {
        boolean back = false;

        while (!back)
        {
            System.out.println();
            System.out.println("=== Driver Management ===");
            System.out.println("[1] - Search / list drivers");
            System.out.println("[2] - Register a new driver");
            System.out.println("[3] - Correct a driver's details");
            System.out.println("[4] - Delete a driver");
            System.out.println("[5] - Report 2: Driver Citation Summary");
            System.out.println("[0] - Back to main menu");
            System.out.print("Enter a number: ");

            try {
                switch (readChoice())
                {
                    case 1:
                        searchDrivers();
                        break;
                    case 2:
                        registerDriver();
                        break;
                    case 3:
                        correctDriver();
                        break;
                    case 4:
                        deleteDriver();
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

    /* ------------------------------------------------------------------ */
    /* SEARCH                                                             */
    /* ------------------------------------------------------------------ */

    private void searchDrivers()
    {
        // find() asks for the filters, lists the matches (15 per page) and returns the driver the user picks.
        // It returns null when nothing matched or the user cancelled. /cancel is handled by Input.Cancelled.
        Driver chosen = driverSearch.find("Search / list drivers");

        if (chosen != null)
        {
            System.out.println();
            System.out.println("Saved values:");
            showDriver(chosen);
        }
    }

    private void showDriver(Driver d)
    {
        System.out.println("  License number : " + d.licno);
        System.out.println("  Full name      : " + d.fullname);
        System.out.println("  Birth date     : " + d.birthdt);
        System.out.println("  Phone          : " + d.phone);
        System.out.println("  Address        : " + d.address);
    }

    /* ------------------------------------------------------------------ */
    /* REGISTER                                                           */
    /* ------------------------------------------------------------------ */

    private void registerDriver()
    {
        System.out.println();
        System.out.println("=== Register a new driver ===");
        System.out.println("Every field is required. Type /cancel at any prompt to stop.");
        System.out.println("Step 1 of 2: existing records are checked first.");

        String licno = askRequired("License number (the complete number)", Driver.MAX_LICNO);
        String fullname = askRequired("Full name", Driver.MAX_FULLNAME);
        String phone = askRequired("Phone", Driver.MAX_PHONE);

        // 1. The license number identifies a person: an existing one stops the registration
        // query() has no prompts. It takes one value per filter, in the order of filters(): license, name, phone.
        // A blank "" means that filter is skipped, so this searches by license number only.
        List<Driver> sameLicense = driverSearch.query(List.of(licno, "", ""));

        if (sameLicense == null)
        {
            System.out.println("Existing records could not be checked. Nothing was saved.");
            return;
        }

        if (!sameLicense.isEmpty())
        {
            System.out.println("A driver with this license number is already registered:");
            showDriver(sameLicense.get(0));
            System.out.println("Nothing was saved. Use \"Correct a driver's details\" to change it.");
            return;
        }

        // 2. Names are not unique, so a similar name or same phone is only a warning
        // Name only (LIKE, so a similar name matches) and phone only (LIKE)
        List<Driver> byName = driverSearch.query(List.of("", fullname, ""));
        List<Driver> byPhone = driverSearch.query(List.of("", "", phone));

        if (byName == null || byPhone == null)
        {
            System.out.println("Existing records could not be checked. Nothing was saved.");
            return;
        }

        Map<String, Driver> possible = new LinkedHashMap<>();

        for (Driver d : byName) possible.putIfAbsent(d.licno, d);
        for (Driver d : byPhone) possible.putIfAbsent(d.licno, d);

        if (possible.isEmpty())
        {
            System.out.println("No existing driver has this license number, a similar name or this phone.");
        } else
        {
            List<Driver> list = new ArrayList<>(possible.values());

            System.out.println("Existing drivers with a similar name or the same phone:");
            // Reuses the same table layout as the search results (rows 0 up to list.size())
            driverSearch.printTable(list, 0, list.size());

            // SHARED: Input.confirm(question) asks yes/no and returns true for yes.
            // Here it asks the user to confirm after a similar driver was found.
            if (!Input.confirm("Is this a different person? Register a new driver anyway?"))
            {
                System.out.println("Nothing was saved.");
                return;
            }
        }

        System.out.println();
        System.out.println("Step 2 of 2: the remaining details.");

        LocalDate birthdt = askBirthdate(null);
        String address = askRequired("Address", Driver.MAX_ADDRESS);

        Driver driver = new Driver(licno, fullname, birthdt, phone, address);

        System.out.println();
        System.out.println("New driver:");
        showDriver(driver);

        // SHARED: Input.confirm again. Ask it right before every save, so nothing is written by accident.
        if (!Input.confirm("Save this driver?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        // Re-validate the whole driver right before saving. This check is final.
        String error = driver.validate();

        if (error != null)
        {
            System.out.println("Not saved. " + error);
            return;
        }

        if (db.addRecord("drivers", driver.toRecord()))
        {
            System.out.println("Driver " + driver.licno + " was registered.");
        } else
        {
            System.out.println("The driver was NOT saved (see the database message above). "
                    + "The license number may have just been registered by someone else, or you may not have permission to add records.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* CORRECT                                                            */
    /* ------------------------------------------------------------------ */

    private void correctDriver()
    {
        // Same interactive search as the menu option, but the chosen driver is the one to correct
        Driver current = driverSearch.find("Correct a driver's details");

        if (current == null)
        {
            return;
        }

        System.out.println();
        System.out.println("Saved values (the license number is protected and cannot be changed):");
        showDriver(current);
        System.out.println();
        System.out.println("Press Enter to keep a value. Type /cancel to stop.");

        Driver updated = new Driver(
                current.licno,
                askEdit("Full name", current.fullname, Driver.MAX_FULLNAME),
                askBirthdate(current.birthdt),
                askEdit("Phone", current.phone, Driver.MAX_PHONE),
                askEdit("Address", current.address, Driver.MAX_ADDRESS));

        // Only the columns that really changed
        Map<String, String> changes = new LinkedHashMap<>();

        if (!updated.fullname.equals(current.fullname))
        {
            changes.put("fullname", updated.fullname);
        }
        if (!updated.birthdt.equals(current.birthdt))
        {
            changes.put("birthdt", updated.birthdt.toString());
        }
        if (!updated.phone.equals(current.phone))
        {
            changes.put("phone", updated.phone);
        }
        if (!updated.address.equals(current.address))
        {
            changes.put("address", updated.address);
        }

        if (changes.isEmpty())
        {
            System.out.println("No changes were entered. Nothing was saved.");
            return;
        }

        System.out.println();
        System.out.println("Changes to save for " + current.licno + ":");
        for (Map.Entry<String, String> change : changes.entrySet())
        {
            System.out.println("  " + change.getKey() + " -> " + change.getValue());
        }

        // SHARED: Input.confirm, shown after the list of changes so the user sees what will be saved
        if (!Input.confirm("Save these changes?"))
        {
            System.out.println("Nothing was saved.");
            return;
        }

        String error = updated.validate();

        if (error != null)
        {
            System.out.println("Not saved. " + error);
            return;
        }

        // The row is only updated if it still holds the values that were loaded.
        // (updateRecord does not report how many rows changed, so the result is checked by re-reading)
        List<Statement> stillUnchanged = List.of(
                new Statement("licno", "=", List.of(current.licno)),
                new Statement("fullname", "=", List.of(current.fullname)),
                new Statement("birthdt", "=", List.of(current.birthdt.toString())),
                new Statement("phone", "=", List.of(current.phone)),
                new Statement("address", "=", List.of(current.address)));

        boolean executed = db.updateRecord("drivers", changes, stillUnchanged);

        // Read the row again (license number only) to see what is really stored now
        List<Driver> after = driverSearch.query(List.of(current.licno, "", ""));

        if (after == null || after.isEmpty())
        {
            System.out.println("The result could not be confirmed (the driver may have been removed). Please search again.");
            return;
        }

        Driver saved = after.get(0);

        if (saved.sameValues(updated))
        {
            System.out.println("Saved. The driver now has these values:");
            showDriver(saved);
        } else if (executed)
        {
            System.out.println("NOT saved: someone else changed this driver after you loaded it.");
            System.out.println("Their current values (nothing was overwritten):");
            showDriver(saved);
            System.out.println("Search for the driver again and redo your correction if it is still needed.");
        } else
        {
            System.out.println("The correction was NOT saved (see the database message above). "
                    + "You may not have permission to change records.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* DELETE                                                             */
    /* ------------------------------------------------------------------ */

    private void deleteDriver()
    {
        // Same interactive search, but the chosen driver is the one to delete
        Driver driver = driverSearch.find("Delete a driver");

        if (driver == null)
        {
            return;
        }

        System.out.println();
        showDriver(driver);

        int involvements = countReferences("involvement", "i", driver.licno);
        int citations = countReferences("citations", "c", driver.licno);

        if (involvements < 0 || citations < 0)
        {
            System.out.println("The related records could not be checked. Nothing was deleted.");
            return;
        }

        // A driver that incidents or citations refer to is never deleted
        if (involvements > 0 || citations > 0)
        {
            System.out.println();
            System.out.println("This driver CANNOT be deleted. Records still refer to this license number:");
            System.out.println("  Incident involvements : " + involvements);
            System.out.println("  Citations             : " + citations);
            System.out.println("Nothing was deleted.");
            return;
        }

        // SHARED: Input.confirmByTyping(keyName, key) makes the user type the record's key to confirm a delete.
        // It returns false for anything else (even just Enter), so a stray key press never deletes.
        if (!Input.confirmByTyping("license number", driver.licno))
        {
            System.out.println("Deletion cancelled. Nothing was deleted.");
            return;
        }

        db.deleteRecord("drivers", List.of(new Statement("licno", "=", List.of(driver.licno))));

        // Confirm by looking the driver up again
        // An empty list means the row is gone (license number only filter)
        List<Driver> check = driverSearch.query(List.of(driver.licno, "", ""));

        if (check != null && check.isEmpty())
        {
            System.out.println("Driver " + driver.licno + " was deleted.");
        } else
        {
            System.out.println("The driver was NOT deleted (see the database message above). "
                    + "A record may have just started referring to this driver, or you may not have permission to delete records.");
        }
    }

    /** @return how many rows of the table carry this license number, or -1 when the check failed */
    private int countReferences(String table, String abbr, String licno)
    {
        QueryStructure q = new QueryStructure();

        q.addTable(table, abbr, JoinType.JOIN);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement(abbr + ".licno", "=", List.of(licno)));

        if (!db.getQuery(q) || q.resultTable.isEmpty())
        {
            return -1;
        }

        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    /* ------------------------------------------------------------------ */
    /* REPORT 2: DRIVER CITATION SUMMARY                                  */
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
        System.out.println("=== Report 2: Driver Citation Summary ===");
        System.out.println("Type /cancel at any prompt to stop.");

        // SHARED: Input.askPeriod(startLabel, endLabel) asks for both dates, checks the YYYY-MM-DD format
        // and that the start is not after the end, and asks again until the period is valid.
        // Both days are included. The query below handles the end day with  issuedat < end + 1 day.
        Input.Period period = Input.askPeriod("Issued from", "Issued until, whole day included");
        LocalDate start = period.start();
        LocalDate end = period.end();

        // Violation: the labels come from the Citation enum, so they match the stored values
        Citation.violation[] violations = Citation.violation.values();

        System.out.println("Violation (enter a number):");
        for (int i = 0; i < violations.length; i++)
        {
            System.out.println("  [" + (i + 1) + "] " + violations[i]);
        }
        System.out.println("  [" + (violations.length + 1) + "] All violations");

        // SHARED: Input.askMenu(prompt, max) reads a number from 1 to max. The caller prints the options.
        // The number is mapped back to the real stored value (violations[v - 1]), never saved as the number.
        int v = Input.askMenu("Enter a number: ", violations.length + 1);
        Citation.violation violation = null;

        if (v <= violations.length)
        {
            violation = violations[v - 1];
        }

        // Status: exactly one
        Citation.citation[] statuses = Citation.citation.values();

        System.out.println("Citation status (enter a number, one status only):");
        for (int i = 0; i < statuses.length; i++)
        {
            System.out.println("  [" + (i + 1) + "] " + statuses[i]);
        }

        Citation.citation status = statuses[Input.askMenu("Enter a number: ", statuses.length) - 1];

        // SHARED: Input.askMinimum(prompt) reads an optional whole number. Blank returns 0 (= no minimum).
        int minimum = Input.askMinimum("Minimum citations per driver (press Enter for no minimum): ");

        // SELECT d.licno, d.fullname, COUNT(c.citno), SUM(c.fineamt) ... GROUP BY d.licno ... ORDER BY count DESC, licno
        QueryStructure q = new QueryStructure();

        q.addTable("drivers", "d", JoinType.JOIN);
        q.addTable("citations", "c", JoinType.JOIN);
        q.addCondition("citations", ClauseType.ON, "AND", new Statement("c.licno", "=", List.of("d.licno")));

        q.addSelect("d.licno");
        q.addSelect("d.fullname");
        q.addSelect("COUNT(c.citno) AS citation_count");
        q.addSelect("SUM(c.fineamt) AS total_assessed");

        // The end date is included completely: issuedat < the day after
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.issuedat", ">=", List.of(start.toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.issuedat", "<", List.of(end.plusDays(1).toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.citstat", "=", List.of(status.name())));

        if (violation != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.violtype", "=", List.of(violation.name())));
        }

        q.addGroup("d.licno");
        q.addGroup("d.fullname");

        if (minimum > 0)
        {
            q.addCondition(null, ClauseType.HAVING, "AND", new Statement("COUNT(c.citno)", ">=", List.of(String.valueOf(minimum))));
        }

        q.addOrder("COUNT(c.citno)", "DESC");
        q.addOrder("d.licno", "ASC");

        boolean ok = db.getQuery(q);

        String violationText = "All violations";
        if (violation != null)
        {
            violationText = violation.name();
        }

        String minimumText = "none";
        String minimumNote = "";
        if (minimum > 0)
        {
            minimumText = String.valueOf(minimum);
            minimumNote = " and minimum";
        }

        // Header: the selected filters and what the amount means
        System.out.println();
        System.out.println("=== Report 2: Driver Citation Summary ===");
        System.out.println("Issued              : " + start + " to " + end + " (both days included)");
        System.out.println("Violation           : " + violationText);
        System.out.println("Status              : " + status.name());
        System.out.println("Minimum citations   : " + minimumText);
        System.out.println("Amount means        : " + amountMeaning(status));
        System.out.println("Note                : statuses are the CURRENT stored statuses, not the statuses at the end of the period.");
        System.out.println();

        if (!ok)
        {
            System.out.println("The report could not be generated. See the database message above.");
            return;
        }

        if (q.resultTable.isEmpty())
        {
            System.out.println("No drivers match these filters.");
            System.out.println("This only means no citations were found for exactly this period, violation and status"
                    + minimumNote + ". It says nothing about other filters.");
            return;
        }

        System.out.printf("%-15s %-26s %9s %18s%n", "License", "Full name", "Citations", "Total assessed");
        System.out.println("-".repeat(71));

        int totalCitations = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map<String, String> row : q.resultTable)
        {
            int count = Integer.parseInt(row.get("citation_count"));
            BigDecimal amount = new BigDecimal(row.get("total_assessed"));

            totalCitations += count;
            totalAmount = totalAmount.add(amount);

            System.out.printf("%-15s %-26s %9d %18s%n",
                    cut(row.get("licno"), 15), cut(row.get("fullname"), 26), count, pesos(amount));
        }

        System.out.println("-".repeat(71));
        System.out.println("Drivers listed: " + q.resultTable.size()
                + " | Citations counted: " + totalCitations
                + " | Total assessed: " + pesos(totalAmount));
    }

    private String amountMeaning(Citation.citation status)
    {
        switch (status)
        {
            case Pending:
                return "outstanding assessments (unpaid citations).";
            case Paid:
                return "current settlement of citations ISSUED in this period (not collections received in this period).";
            default:
                return "face value of voided assessments (not outstanding obligations and not collections).";
        }
    }

    private String pesos(BigDecimal amount)
    {
        return String.format(Locale.US, "PHP %,.2f", amount);
    }

    /* ------------------------------------------------------------------ */
    /* INPUT HELPERS                                                      */
    /* ------------------------------------------------------------------ */

    // Phone has its own format check; every other field only needs the required/length check
    private String fieldError(String label, String value, int max)
    {
        if (label.equals("Phone"))
        {
            return Driver.checkPhone(value);
        }

        return Driver.checkText(label, value, max);
    }

    // [REMOVED] ask(String): now Input.ask, used through the static import at the top

    // Returns -1 when the input is not a number (same behaviour as Main.readChoice)
    private int readChoice()
    {
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e)
        {
            return -1;
        }
    }

    private String askRequired(String label, int max)
    {
        while (true)
        {
            String value = ask(label + ": ");
            String error = fieldError(label, value, max);

            if (error == null)
            {
                return value;
            }

            System.out.println(error + " Please try again.");
        }
    }

    // Enter keeps the saved value
    private String askEdit(String label, String current, int max)
    {
        while (true)
        {
            String value = ask(label + " [" + current + "]: ");

            if (value.isEmpty())
            {
                return current;
            }

            String error = fieldError(label, value, max);

            if (error == null)
            {
                return value;
            }

            System.out.println(error + " Please try again.");
        }
    }

    // current == null: required (registration). Otherwise Enter keeps the saved date (correction).
    private LocalDate askBirthdate(LocalDate current)
    {
        while (true)
        {
            String prompt = "Birth date (YYYY-MM-DD) [" + current + "]: ";

            if (current == null)
            {
                prompt = "Birth date (YYYY-MM-DD): ";
            }

            String value = ask(prompt);

            if (value.isEmpty() && current != null)
            {
                return current;
            }

            try {
                return Driver.parseBirthdate(value);
            } catch (IllegalArgumentException e)
            {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    // [MOVED to Input] askDate, askMenu, askMinimum and confirm are shared now.
    // See the Input.xxx calls above for how they are used.

}