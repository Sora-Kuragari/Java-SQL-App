package main;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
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


public class DriverView {


    public Scanner sc = new Scanner(System.in);

    public RecordSearch<Driver> driverSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "drivers";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    new Filter("License number (the complete number)", "d.licno", true),
                    new Filter("Name (any part of the full name)", "d.fullname", false),
                    new Filter("Phone (any part of the number)", "d.phone", false));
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
            return new String[] { "License", "Full name", "Birth date", "Phone", "Address" };
        }

        protected String[] cells(Driver d)
        {
            return new String[] { d.licno, d.fullname, d.birthdt.toString(), d.phone, d.address };
        }
        protected boolean oneFilterOnly()
        {
            return true;
        }
    };

    /* ------------------------------------------------------------------ */
    /* MENU                                                               */
    /* ------------------------------------------------------------------ */

    public void DriverMenu()
    {
        int choice;
        Boolean out = false;

        while (!out)
        {

            System.out.println("=========================================");
            System.out.println("=          Citation Management          =");
            System.out.println("=========================================");
            System.out.println("[1] - Register a new driver");
            System.out.println("[2] - Search / list drivers");
            System.out.println("[3] - Generate Driver Citation Summary");
            System.out.println("[0] - Back to main menu");
            System.out.println("=========================================");
            System.out.print("Enter your choice: ");
    
            if (sc.hasNextInt())
            {
                choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1:
                        Driver drive = registerDriver();
                        if (drive != null)
                        {
                            displayCitation(drive);
                        }
                        break;
                    case 2:
                        Driver data = driverSearch.find("Search / list drivers");
                        if (data != null)
                        {
                            displayCitation(data);
                        }

                        break;
                    case 3:
                        generateReport();
                        break;
                    case 0:
                        out = true;
                        break;
                
                    default:
                        System.out.println("Invalid Input.");
                        break;
                }

            } else
            {
                System.out.println("Invalid Input.");
            }

        }
    }

    /* ------------------------------------------------------------------ */
    /* REGISTER                                                           */
    /* ------------------------------------------------------------------ */

    public Driver registerDriver()
    {
        Map<String, String> driverData = new HashMap<>();

        Driver data = driverSearch.find("Search similar drivers");
        if (data != null)
        {
            displayCitation(data);
        } else
        {
            System.out.println("=[ Registering new Driver ]=");
    
            System.out.print("Enter a name: ");
            String name = sc.nextLine();
    
            if (name.isBlank() || name.isEmpty())
            {
                System.out.println("Name cannot be empty.");
                return null;
            }
    
            System.out.print("Enter a birthdate (yyyy-MM-dd): ");
            String date = sc.nextLine();
    
            if (date.matches("\\d{4}-\\d{2}-\\d{2}")) {
    
                String[] dateSlice1 = date.split("-");
    
                LocalDate date1 = LocalDate.of(
                    Integer.parseInt(dateSlice1[0]), Integer.parseInt(dateSlice1[1]), Integer.parseInt(dateSlice1[2])
                );
    
                if (date1.isBefore(LocalDate.now()))
                {
    
                    System.out.print("Enter a phone number (ex. 09123456789): ");
                    String phone = sc.nextLine();
    
                    if (phone.length() == 11 && !(phone.matches(".*[a-zA-Z].*")))
                    {
                        
                        System.out.print("Enter an address: ");
                        String add = sc.nextLine();
    
                        String no = Driver.generateID("licno", "drivers");
    
                        driverData.put("licno", no);
                        driverData.put("fullname", name);
                        driverData.put("birthdt", date);
                        driverData.put("phone", phone);
                        driverData.put("address", add);
    
                        /* SHOW */
                        System.out.println();
                        System.out.println("=========================================");
                        System.out.println("=[         Registering Driver          ]=");
                        System.out.println("=========================================");
                        System.out.printf("%-20s %-30s\n", "License Number:", driverData.get("licno"));
                        System.out.printf("%-20s %-30s\n", "Full Name:", driverData.get("fullname"));
                        System.out.printf("%-20s %-30s\n", "Birth Date:", driverData.get("birthdt"));
                        System.out.printf("%-20s %-30s\n", "Phone Number:", driverData.get("phone"));
                        System.out.printf("%-20s %-30s\n", "Address:", driverData.get("address"));
                        System.out.println("=========================================");
                        System.out.println("Are you sure?");
                        System.out.println("[1] - Yes");
                        System.out.println("[2] - No");
                        System.out.println("=========================================");
                        System.out.print("Enter your choice: ");
    
                        int choice = getChoice();
    
                        if (choice == 1)
                        {
                            Main.DB.addRecord("drivers", driverData);
    
                            System.out.println("\n\nSuccessfully created a new Citation\n");
    
                            return new Driver(driverData);
                        }
    
    
                    } else
                    {
                        System.out.println("Invalid Format!");
                    }
    
                } else
                {
                    System.out.println("Date cannot be in the future");
                }
            } else
            {
                System.out.println("Invalid Format.");
                return null;
            }
        }

        return null;

    }

    /* ------------------------------------------------------------------ */
    /* DISPLAY                                                            */
    /* ------------------------------------------------------------------ */

    public void displayCitation(Driver driver)
    {
        int choice;

        Boolean out = false;

        while (!out)
        {

            System.out.println("=========================================");
            System.out.println("=[             View Driver             ]=");
            System.out.println("=========================================");
            System.out.printf("%-20s%s\n", "License Number:", driver.licno);
            System.out.printf("%-20s%s\n", "Full Name:", driver.fullname);
            System.out.printf("%-20s%s\n", "Birth Date:", driver.birthdt);
            System.out.printf("%-20s%s\n", "Phone Number:", driver.phone);
            System.out.printf("%-20s%s\n", "Address:", driver.address);
            System.out.println("=========================================");
            System.out.println("[1] - Edit Driver");
            System.out.println("[2] - Delete Driver");
            System.out.println("[0] - Return");
            System.out.print("Enter your choice: ");
    
            if (sc.hasNextInt())
            {
                choice = sc.nextInt();

                switch (choice) {
                    case 1:
                        editDriver(driver);
                        break;
                    case 2:
                        if (deleteDriver(driver))
                        {
                            out = true;
                        }
                        break;
                    case 0:
                        out = true;
                        break;
                
                    default:
                        System.out.println("Invalid Input.");
                        break;
                }

            } else
            {
                System.out.println("Invalid Input.");
            }

        }



    }

    /* ------------------------------------------------------------------ */
    /* EDIT                                                               */
    /* ------------------------------------------------------------------ */

    public void editDriver(Driver driver)
    {
        Boolean out = false;

        while (!out)
        {
            int choice;

            System.out.println("=========================================");
            System.out.println("=[         Select What To Edit         ]=");
            System.out.println("=========================================");
            System.out.println("[1] - Full Name");
            System.out.println("[2] - Birth Date");
            System.out.println("[3] - Phone Number");
            System.out.println("[4] - Address");
            System.out.println("[0] - Return");
            System.out.println("=========================================");
            System.out.print("Enter your choice: ");

            choice = getChoice();

            System.out.print("\n=========================================\n");

            switch (choice) {
                case 1:
                    System.out.print("Enter new name: ");
                    String name = sc.nextLine();

                    if (name.isEmpty() || name.isBlank())
                    {
                        System.out.println("Cancelling...");
                    } else
                    {
                        System.out.println("=========================================");
                        System.out.printf("Full Name will be \"%s\"\n", name);
                        System.out.println("=========================================");
                        System.out.println("Are you sure?");
                        System.out.println("[1] - Yes");
                        System.out.println("[2] - No");
                        System.out.print("Enter your choice: ");

                        choice = getChoice();

                        if (choice == 1)
                        {

                            driver.fullname = name;

                            Main.DB.updateRecord("drivers", Map.of("fullname", name), List.of(new QueryStructure.Statement("licno", "=", List.of(driver.licno))));

                            System.out.println("=========================================");
                            System.out.println("Full Name successfully changed\n\n");

                        } else
                        {
                            System.out.println("Cancelling...");
                        }
                    }
                    break;
                case 2:
                    System.out.print("Enter new birthdate (yyyy-MM-dd): ");
                    String date = sc.nextLine();
                    
                    if (date.matches("\\d{4}-\\d{2}-\\d{2}") ) {

                        String[] dateSlice1 = date.split("-");

                        LocalDate date1 = LocalDate.of(
                            Integer.parseInt(dateSlice1[0]), Integer.parseInt(dateSlice1[1]), Integer.parseInt(dateSlice1[2])
                        );

                        if (date1.isBefore(LocalDate.now()))
                        {

                            System.out.println("=========================================");
                            System.out.printf("Birth Date will be %s\n", date);
                            System.out.println("=========================================");
                            System.out.println("Are you sure?");
                            System.out.println("[1] - Yes");
                            System.out.println("[2] - No");
                            System.out.print("Enter your choice: ");

                            choice = getChoice();

                            if (choice == 1)
                            {

                                driver.birthdt = date;

                                Main.DB.updateRecord("drivers", Map.of("birthdt", date), List.of(new QueryStructure.Statement("licno", "=", List.of(driver.licno))));

                                System.out.println("=========================================");
                                System.out.println("Birth Date successfully changed\n\n");

                            } else
                            {
                                System.out.println("Cancelling...");
                            }

                        } else
                        {
                            System.out.println("Date cannot be in the future");
                        }
                    } else {
                        System.out.println("Invalid format!");
                    }
                    break;
                case 3:
                    System.out.print("Enter new phone number (ex. 09123456789): ");
                    String phone = sc.nextLine();

                    if (phone.length() == 11 && !(phone.matches(".*[a-zA-Z].*")))
                    {
                        System.out.println("=========================================");
                        System.out.printf("Phone Number will be %s\n", phone);
                        System.out.println("=========================================");
                        System.out.println("Are you sure?");
                        System.out.println("[1] - Yes");
                        System.out.println("[2] - No");
                        System.out.print("Enter your choice: ");

                        choice = getChoice();

                        if (choice == 1)
                        {

                            driver.phone = phone;

                            Main.DB.updateRecord("drivers", Map.of("phone", phone), List.of(new QueryStructure.Statement("licno", "=", List.of(driver.licno))));

                            System.out.println("=========================================");
                            System.out.println("Phone Number successfully changed\n\n");

                        } else
                        {
                            System.out.println("Cancelling...");
                        }
                    } else
                    {
                        System.out.println("Invalid Format!");
                    }

                    break;
                case 4:
                    System.out.print("Enter new address: ");
                    String add = sc.nextLine();

                    if (add.isEmpty() || add.isBlank())
                    {
                        System.out.println("Cancelling...");
                    } else
                    {
                        System.out.println("=========================================");
                        System.out.printf("Address will be \"%s\"\n", add);
                        System.out.println("=========================================");
                        System.out.println("Are you sure?");
                        System.out.println("[1] - Yes");
                        System.out.println("[2] - No");
                        System.out.print("Enter your choice: ");

                        choice = getChoice();

                        if (choice == 1)
                        {

                            driver.address = add;

                            Main.DB.updateRecord("drivers", Map.of("address", add), List.of(new QueryStructure.Statement("licno", "=", List.of(driver.licno))));

                            System.out.println("=========================================");
                            System.out.println("Address successfully changed\n\n");

                        } else
                        {
                            System.out.println("Cancelling...");
                        }
                    }

                    break;
                case 0:
                    out = true;
                    break;
            
                default:
                    break;
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* DELETE                                                             */
    /* ------------------------------------------------------------------ */

    private Boolean deleteDriver(Driver driver)
    {
        int choice;
        String confirmation;

        int involvements = countReferences("involvement", driver.licno);
        int citations = countReferences("citations", driver.licno);

        if (involvements > 0 || citations > 0)
        {
            System.out.println();
            System.out.println("This driver CANNOT be deleted. Records still refer to this license number:");
            System.out.println("  Incident involvements : " + involvements);
            System.out.println("  Citations             : " + citations);
            System.out.println("Nothing was deleted.");
        } else
        {
            System.out.println("=========================================");
            System.out.println("=[           Deleting Driver           ]=");
            System.out.println("=========================================");
            System.out.printf("%-20s%s\n", "License Number:", driver.licno);
            System.out.printf("%-20s%s\n", "Full Name:", driver.fullname);
            System.out.printf("%-20s%s\n", "Birth Date:", driver.birthdt);
            System.out.printf("%-20s%s\n", "Phone Number:", driver.phone);
            System.out.printf("%-20s%s\n", "Address:", driver.address);
            System.out.println("=========================================");
            System.out.println("Are you sure?");
            System.out.println("[1] - Yes");
            System.out.println("[2] - No");
            System.out.print("Enter your choice: ");

            choice = getChoice();

            if (choice == 1)
            {
                    
                System.out.println("=========================================");
                System.out.println("You are about to permanently delete this citation");
                System.out.print("Enter the License Number to Confirm: ");

                confirmation = sc.nextLine();

                if (confirmation.equals(driver.licno))
                {
                    Main.DB.deleteRecord("drivers", List.of(new QueryStructure.Statement("licno", "=", List.of(driver.licno))));
                    System.out.println("Citation has been deleted permanently");
                    return true;

                } else
                {
                    System.out.println("Cancelling...");
                }

            } else
            {
                System.out.println("Cancelling...");
            }
        }

        return false;

    }

    private int countReferences(String table, String licno)
    {
        QueryStructure q = new QueryStructure();

        q.addTable(table, "", null);
        q.addSelect("COUNT(*) AS n");
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("licno", "=", List.of(licno)));

        Main.DB.getQuery(q);

        return Integer.parseInt(q.resultTable.get(0).get("n"));
    }

    /* ------------------------------------------------------------------ */
    /* REPORT 2: DRIVER CITATION SUMMARY                                  */
    /* ------------------------------------------------------------------ */


    private void generateReport()
    {
        System.out.println();
        System.out.println("=== Report 2: Driver Citation Summary ===");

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

        boolean ok = Main.DB.getQuery(q);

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
    /* HELPERS                                                            */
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

    public int getChoice()
    {
        if (sc.hasNextInt())
        {
            int choice = sc.nextInt();
            sc.nextLine();

            return choice;
        } else
        {
            return 0;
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