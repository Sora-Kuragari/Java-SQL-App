package main;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import static main.Input.ask;
import static main.Input.cut;
import model.Citation;
import model.Driver;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.JoinType;
import model.QueryStructure.Statement;

public class CitationView{

    static Scanner sc = new Scanner(System.in);

    List<Citation> citationList = new ArrayList<>();

    public void CitationMenu()
    {
        int choice;
        Boolean out = false;

        while (!out)
        {

            System.out.println("\n=========================================");
            System.out.println("=          Citation Management          =");
            System.out.println("=========================================");
            System.out.println("[1] - Create New Citation");
            System.out.println("[2] - Search Citation");
            System.out.println("[3] - Generate Report");
            System.out.println("[4] - Return");
            System.out.print("Enter your choice: ");
    
            if (sc.hasNextInt())
            {
                choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1:
                        Citation cita = createCitation();
                        if (cita != null)
                        {
                            displayCitation(cita);
                        }
                        break;
                    case 2:
                        Map<String, String> data = Citation.searchList.find("Search / list citations");
                        if (data != null)
                        {
                            Citation cit = new Citation(data);
                            displayCitation(cit);
                        }

                        break;
                    case 3:
                        report();
                        break;
                    case 4:
                        out = true;
                        break;
                
                    default:
                        System.out.println("Invalid Input.");
                        break;
                }

            } else
            {
                System.out.println("Invalid Input.");
                sc.nextLine();
            }

        }
    }

    public Citation createCitation()
    {
        Map<String, String> citation = new HashMap<>();
        System.out.println("=[ Creating new Citation ]=");

        Driver driver = Citation.driverSearch.find("Search / list drivers");

        if (driver != null)
        {
            citation.put("licno", driver.licno);

            Map<String, String> plate = Citation.vehicleSearch.find("Search / list vehicle");

            if (plate != null)
            {
                citation.put("plateno", plate.get("plateno"));

                List<Map<String, String>> list = Citation.involvementSearch.query(
                    List.of(citation.get("plateno"), citation.get("licno"))
                );

                if (list.isEmpty())
                {
                    System.out.println("Skipping incident selection (License and Plate does not match to any incident)");
                } else
                {
                    System.out.println("=[ Incident Number ]=");
                    Map<String, String> incident = Citation.involvementSearch.select(list);
    
                    citation.put("incno", incident.get("incno"));
                }

                System.out.println("=[ Choose Violation Type ]=");
                System.out.println("[1] - Obstruction");
                System.out.println("[2] - IllegalParking");
                System.out.println("[3] - SignDisregard");
                System.out.println("=========================================");
                System.out.print("Enter your choice: ");

                int viol = getChoice();
                Citation.violation violation = null;

                switch (viol) {
                    case 1:
                        violation = Citation.violation.Obstruction;
                        break;
                    case 2: 
                        violation = Citation.violation.IllegalParking;
                        break;
                    case 3:
                        violation = Citation.violation.SignDisregard;
                        break;
                
                    default:
                        System.out.println("Invalid Input.");
                        break;
                }

                if (violation != null)
                {

                    citation.put("violtype", violation.toString());

                    QueryStructure query = new QueryStructure();
                    query.addSelect("name");
                    query.addSelect("amnt");
                    query.addTable("violtype", "", null);

                    Main.DB.getQuery(query);

                    float fine = 0;

                    for (Map<String, String> data : query.resultTable)
                    {
                        if (data.containsValue(violation.toString()))
                        {
                            fine = Float.parseFloat(data.get("amnt"));
                            break;
                        }
                    }

                    citation.put("fineamt", Float.toString(fine));

                    String issue = timeNow();
                    citation.put("issuedat", issue);

                    String citat = "Pending";
                    citation.put("citstat", citat);

                    String citn = Citation.generateID("citno", "citations");
                    citation.put("citno", citn);

                    /* SHOW */
                    System.out.println();
                    System.out.println("\n=========================================");
                    System.out.println("=[          Creating Citation          ]=");
                    System.out.println("=========================================");
                    System.out.printf("%10s %-30s\n", "citno:", citation.get("citno"));
                    System.out.printf("%10s %-30s\n", "licno:", citation.get("licno"));
                    System.out.printf("%10s %-30s\n", "plateno:", citation.get("plateno"));
                    System.out.printf("%10s %-30s\n", "incno:", citation.get("incno"));
                    System.out.printf("%10s %-30s\n", "issuedat:", citation.get("issuedat"));
                    System.out.printf("%10s %-30s\n", "violtype:", citation.get("violtype"));
                    System.out.printf("%10s %-30s\n", "citstat:", citation.get("citstat"));
                    System.out.printf("%10s %-30s\n", "fineamt:", citation.get("fineamt"));
                    System.out.printf("%10s %-30s\n", "paidat:", citation.get("paidat"));
                    System.out.printf("%10s %-30s\n", "paymeth:", citation.get("paymeth"));
                    System.out.printf("%10s %-30s\n", "receipt:", citation.get("receipt"));
                    System.out.println("=========================================");
                    System.out.println("Are you sure?");
                    System.out.println("[1] - Yes");
                    System.out.println("[2] - No");
                    System.out.println("=========================================");
                    System.out.print("Enter your choice: ");
                    
                    int choice = getChoice();
                    
                    if (choice == 1)
                    {
                        Main.DB.addRecord("citations", citation);

                        System.out.println("\n\nSuccessfully created a new Citation\n");

                        return new Citation(citation);
                    } else
                    {
                        System.out.println("Cancelling...");
                    }

                } else
                {
                    System.out.println("Violation Type cannot be empty.");
                }


            } else
            {
                System.out.println("Plate Number cannot be empty.");
            }

        } else
        {
            System.out.println("License Number cannot be empty.");
        }

        return null;

    }

    
    public void displayCitation(Citation citation)
    {
        int choice;

        Boolean out = false;

        while (!out)
        {

            System.out.println("\n=========================================");
            System.out.println("=[            View Citation            ]=");
            System.out.println("=========================================");
            System.out.printf("%10s %-30s\n", "citno:", citation.citno);
            System.out.printf("%10s %-30s\n", "licno:", citation.licno);
            System.out.printf("%10s %-30s\n", "plateno:", citation.plateno);
            System.out.printf("%10s %-30s\n", "incno:", citation.incno);
            System.out.printf("%10s %-30s\n", "issuedat:", citation.issuedat);
            System.out.printf("%10s %-30s\n", "violtype:", citation.violtype);
            System.out.printf("%10s %-30s\n", "citstat:", citation.citstat);
            System.out.printf("%10s %-30s\n", "fineamt:", citation.fineamt);
            System.out.printf("%10s %-30s\n", "paidat:", citation.paidat);
            System.out.printf("%10s %-30s\n", "paymeth:", citation.paymeth);
            System.out.printf("%10s %-30s\n", "receipt:", citation.receipt);
            System.out.println("=========================================");
            System.out.println("[1] - Edit Citation");
            System.out.println("[2] - Delete Citation");
            System.out.println("[3] - Void Citation");
            System.out.println("[4] - Record Payment");
            System.out.println("[5] - Return");
            System.out.print("Enter your choice: ");
    
            if (sc.hasNextInt())
            {
                choice = sc.nextInt();

                switch (choice) {
                    case 1:
                        editCitation(citation);
                        break;
                    case 2:
                        if (deleteCitation(citation))
                        {
                            out = true;
                        }
                        break;
                    case 3:
                        voidCitation(citation);
                        break;
                    case 4:
                        recordPayment(citation);
                        break;
                    case 5:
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

    public void editCitation(Citation citation)
    {
        Boolean out = false;

        if (citation.citstat == Citation.status.Pending)
        {
            while (!out)
            {
                int choice;
    
                System.out.println("\n=========================================");
                System.out.println("=[         Select What To Edit         ]=");
                System.out.println("=========================================");
                System.out.println("[1] - License Number");
                System.out.println("[2] - Plate Number");
                System.out.println("[3] - Issuance Date");
                System.out.println("[4] - Incident Number");
                System.out.println("[5] - Violation Type");
                System.out.println("[6] - Fine Amount");
                System.out.println("[7] - Return");
                System.out.println("=========================================");
                System.out.print("Enter your choice: ");
    
                choice = getChoice();

                System.out.print("\n=========================================\n");
    
                switch (choice) {
                    case 1:
                        Driver driver = Citation.driverSearch.find("Search / list drivers");
                        if (driver != null)
                        {
                            if (citation.incno == null)
                            {
                                citation.licno = driver.licno;
                                Main.DB.updateRecord("citations", Map.of("licno", citation.licno), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                            } else
                            {
                                if (checkIncident(citation.incno, citation.plateno, driver.licno))
                                {
                                    citation.licno = driver.licno;
                                    Main.DB.updateRecord("citations", Map.of("licno", citation.licno), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));

                                    System.out.println("=[ Successfully Changes ]=");

                                } else
                                {
                                    System.out.println("License number did not matched the incident.");
                                }
                            }
                        }
                        break;
                    case 2:
                        Map<String, String> vehicle = Citation.vehicleSearch.find("Search / list vehicles");
                        if (vehicle != null)
                        {
                            if (citation.incno == null)
                            {
                                citation.plateno = vehicle.get("plateno");
                                Main.DB.updateRecord("citations", Map.of("plateno", citation.plateno), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                            } else
                            {
                                if (checkIncident(citation.incno, vehicle.get("plateno"), citation.licno))
                                {
                                    citation.plateno = vehicle.get("plateno");
                                    Main.DB.updateRecord("citations", Map.of("plateno", citation.plateno), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                    System.out.println("=[ Successfully Changes ]=");
                                } else
                                {
                                    System.out.println("Plate number did not matched the incident.");
                                }
                            }
                        }
                        break;
                    case 3:
                        System.out.print("Enter date (yyyy-MM-dd): ");
                        String date = sc.nextLine();
                        
                        if (date.matches("\\d{4}-\\d{2}-\\d{2}") ) {
                            System.out.print("Enter time (HH:mm:ss) (24-hour format): ");
                            String time = sc.nextLine();
                            if (time.matches("\\d{2}:\\d{2}:\\d{2}"))
                            {
                                String dateTime1 = date + " " + time;

                                String[] dateSlice1 = date.split("-");
                                String[] timeSlice1 = time.split(":");

                                if (Integer.parseInt(timeSlice1[0]) <= 23 && Integer.parseInt(timeSlice1[1]) <= 59 && Integer.parseInt(timeSlice1[2]) <= 59)
                                {
                                    LocalDateTime dateTime11 = LocalDateTime.of(
                                        Integer.parseInt(dateSlice1[0]), Integer.parseInt(dateSlice1[1]), Integer.parseInt(dateSlice1[2]), Integer.parseInt(timeSlice1[0]), Integer.parseInt(timeSlice1[1]), Integer.parseInt(timeSlice1[2])
                                    );

                                    if (dateTime11.isBefore(LocalDateTime.now()))
                                    {

                                        if (citation.incno != null)
                                        {
                                            String dateTime2 = getIncTime(citation.incno);
                                            String[] dateTimeSlice2 = dateTime2.split(" ");

                                            String[] dateSlice2 = dateTimeSlice2[0].split("-");
                                            String[] timeSlice2 = dateTimeSlice2[1].split(":");

                                            if (Integer.parseInt(timeSlice2[0]) <= 23 && Integer.parseInt(timeSlice2[2]) <= 59 && Integer.parseInt(timeSlice2[2]) <= 59)
                                            {

                                                LocalDateTime dateTime22 = LocalDateTime.of(
                                                    Integer.parseInt(dateSlice2[0]), Integer.parseInt(dateSlice2[1]), Integer.parseInt(dateSlice2[2]), Integer.parseInt(timeSlice2[0]), Integer.parseInt(timeSlice2[1]), Integer.parseInt(timeSlice2[2])
                                                );

                                                if (dateTime11.isAfter(dateTime22))
                                                {

                                                    citation.issuedat = dateTime1;

                                                    Main.DB.updateRecord("citations", Map.of("issuedat", citation.issuedat), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                                    System.out.println("=[ Successfully Changes ]=");
                                                } else
                                                {
                                                    System.out.println("Date cannot be earlier than the incident.");

                                                }
                                            } else
                                            {
                                                System.out.println("Invalid format!");
                                            }

                                        } else
                                        {
                                            citation.issuedat = dateTime1;

                                            Main.DB.updateRecord("citations", Map.of("issuedat", citation.issuedat), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                            System.out.println("=[ Successfully Changes ]=");
                                        }

                                    } else
                                    {
                                        System.out.println("Date cannot be in the future");
                                    }
                                } else
                                {
                                    System.out.println("Invalid format!");
                                }
                            } else {
                                System.out.println("Invalid format!");
                            }
                        } else {
                            System.out.println("Invalid format!");
                        }
                        break;
                    case 4:
                        Map<String, String> incident = Citation.incidentSearch.find("Search / list incidents");
                        if (incident != null)
                        {
                            if (checkIncident(incident.get("incno"), citation.plateno, citation.licno))
                            {
                                citation.incno = incident.get("incno");
                                Main.DB.updateRecord("citations", Map.of("incno", citation.incno), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                            } else
                            {
                                System.out.println("Incident number did not matched the incident.");
                            }
                        }
                        break;
                    case 5:
                        System.out.println("=[ Choose Violation Type ]=");
                        System.out.println("[1] - Obstruction");
                        System.out.println("[2] - IllegalParking");
                        System.out.println("[3] - SignDisregard");
                        System.out.println("[4] - Cancel");
                        System.out.println("=========================================");
                        System.out.print("Enter your choice: ");

                        int viol = getChoice();
                        
                        switch (viol) {
                            case 1:
                                citation.violtype = Citation.violation.Obstruction;
                                Main.DB.updateRecord("citations", Map.of("violtype", citation.violtype.toString()), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                                break;
                            case 2:
                                citation.violtype = Citation.violation.IllegalParking;
                                Main.DB.updateRecord("citations", Map.of("violtype", citation.violtype.toString()), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                                break;
                            case 3:
                                citation.violtype = Citation.violation.SignDisregard;
                                Main.DB.updateRecord("citations", Map.of("violtype", citation.violtype.toString()), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                                break;
                            case 4:
                                break;
                            default:
                                System.out.println("Invalid Input");
                                break;
                        }

                        break;
                    case 6:
                        System.out.print("Enter new Fine Amount: ");
                        
                        if (sc.hasNextFloat())
                        {
                            float fine = sc.nextFloat();
                            sc.nextLine();

                            if (fine > 0)
                            {
                                citation.fineamt = fine;
                                Main.DB.updateRecord("citations", Map.of("fineamt", Float.toString(citation.fineamt)), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                                System.out.println("=[ Successfully Changes ]=");
                            }  
                            else
                            {
                                System.out.println("The fine amount must be greater than 0.");
                            }

                        } 
                        else
                        {
                            System.out.println("Invalid Input.");
                            sc.nextLine();
                        }
                        break;
                    case 7:
                        out = true;
                        break;
                
                    default:
                        System.out.println("Invalid Input.");
                        break;
                }
    
                
            }
        } else
        {
            System.out.printf("Cannot edit %s Citations\n", citation.citstat);
        }

    }

    public Boolean deleteCitation(Citation citation)
    {

        int choice;
        String confirmation;

        if (citation.citstat == Citation.status.Pending)
        {
            
            System.out.println("\n=========================================");
            System.out.println("=[          Deleting Citation          ]=");
            System.out.println("=========================================");
            System.out.printf("%10s %-30s\n", "citno:", citation.citno);
            System.out.printf("%10s %-30s\n", "licno:", citation.licno);
            System.out.printf("%10s %-30s\n", "plateno:", citation.plateno);
            System.out.printf("%10s %-30s\n", "incno:", citation.incno);
            System.out.printf("%10s %-30s\n", "issuedat:", citation.issuedat);
            System.out.printf("%10s %-30s\n", "violtype:", citation.violtype);
            System.out.printf("%10s %-30s\n", "citstat:", citation.citstat);
            System.out.printf("%10s %-30s\n", "fineamt:", citation.fineamt);
            System.out.printf("%10s %-30s\n", "paidat:", citation.paidat);
            System.out.printf("%10s %-30s\n", "paymeth:", citation.paymeth);
            System.out.printf("%10s %-30s\n", "receipt:", citation.receipt);
            System.out.println("=========================================");
            System.out.println("Are you sure?");
            System.out.println("[1] - Yes");
            System.out.println("[2] - No");
            System.out.println("=========================================");
            System.out.print("Enter your choice: ");
            
            choice = getChoice();
            
            if (choice == 1)
            {
                    
                System.out.println("=========================================");
                System.out.println("You are about to permanently delete this citation");
                System.out.print("Enter the Citation Number to Confirm: ");

                confirmation = sc.nextLine();

                if (confirmation.equals(citation.citno))
                {
                    Main.DB.deleteRecord("citations", List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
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

        } else
        {
            System.out.printf("Cannot delete %s Citations\n", citation.citstat);
        }

        return false;

    }

    public void voidCitation(Citation citation)
    {

        int choice;

        if (citation.citstat == Citation.status.Pending)
        {
            
            System.out.println("\n=========================================");
            System.out.println("=[          Voiding Citation           ]=");
            System.out.println("=========================================");
            System.out.printf("%10s %-30s\n", "citno:", citation.citno);
            System.out.printf("%10s %-30s\n", "licno:", citation.licno);
            System.out.printf("%10s %-30s\n", "plateno:", citation.plateno);
            System.out.printf("%10s %-30s\n", "incno:", citation.incno);
            System.out.printf("%10s %-30s\n", "issuedat:", citation.issuedat);
            System.out.printf("%10s %-30s\n", "violtype:", citation.violtype);
            System.out.printf("%10s %-30s\n", "citstat:", citation.citstat);
            System.out.printf("%10s %-30s\n", "fineamt:", citation.fineamt);
            System.out.printf("%10s %-30s\n", "paidat:", citation.paidat);
            System.out.printf("%10s %-30s\n", "paymeth:", citation.paymeth);
            System.out.printf("%10s %-30s\n", "receipt:", citation.receipt);
            System.out.println("=========================================");
            System.out.println("Are you sure?");
            System.out.println("[1] - Yes");
            System.out.println("[2] - No");
            System.out.println("=========================================");
            System.out.print("Enter your choice: ");

            choice = getChoice();

            if (choice == 1)
            {

                citation.citstat = Citation.status.Voided;
                Main.DB.updateRecord("citations", Map.of("citstat", "Voided"), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));

            } else
            {
                System.out.println("Cancelling...");
            }

        } else
        {
            System.out.printf("Cannot void %s Citations\n", citation.citstat);
        }

    }

    public void recordPayment(Citation citation)
    {

        int choice;

        if (citation.citstat == Citation.status.Pending)
        {
            
            System.out.println("\n=========================================");
            System.out.println("=[         Recording Payment           ]=");
            System.out.println("=========================================");
            System.out.printf("%10s %-30s\n", "citno:", citation.citno);
            System.out.printf("%10s %-30s\n", "violtype:", citation.violtype);
            System.out.printf("%10s %-30s\n", "citstat:", citation.citstat);
            System.out.printf("%10s %-30s\n", "fineamt:", citation.fineamt);
            System.out.println("=========================================");
            System.out.println("Choose Payment Method");
            System.out.println("[1] - Cash");
            System.out.println("[2] - Electronic");
            System.out.println("=========================================");
            System.out.print("Enter your choice: ");

            choice = getChoice();

            if (choice == 1 || choice == 2)
            {
                
                if (choice == 1)
                {
                    citation.paymeth = Citation.payment.Cash;
                } else
                {
                    citation.paymeth = Citation.payment.Electronic;
                }

                citation.citstat = Citation.status.Paid;
                citation.paidat = timeNow();
                citation.receipt = Citation.generateID("receipt", "citations");

                Main.DB.updateRecord("citations", Map.of("paymeth", citation.paymeth.toString(),"paidat", citation.paidat, "citstat", "Paid", "receipt", citation.receipt), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));
                System.out.println("Payment Recorded Successfully\n");
            }

        } else
        {
            System.out.printf("Citation is already %s\n", citation.citstat);
        }


    }

    public void report()
    {
        try 
        {
            runReport();
        } 
        catch (Input.Cancelled e)
        {
            System.out.println("Cancelling report.");
        }
    }

    private void runReport()
    {
        System.out.println("\n=========================================");
        System.out.println("=[           Citation Summary          ]=");
        System.out.println("=========================================");
        System.out.println("Type /cancel at any prompt to stop.");

        // prompts the start and end dates
        Input.Period period = Input.askPeriod("Paid from", "Paid until, whole day included");
        LocalDate start = period.start();
        LocalDate end = period.end();

        // displays menu options for vehicle category filter
        String[] vehClasses = { "Private", "ForHire" };
        System.out.println("=[ Choose Vehicle Category ]=");
        System.out.println("[1] - Private");
        System.out.println("[2] - ForHire");
        System.out.println("[3] - All");
        System.out.println("=========================================");
        int vcChoice = Input.askMenu("Enter option: ", 3);
        String vehClass = null;
        if (vcChoice <= 2) // if it's either private or ForHire
        {
            vehClass = vehClasses[vcChoice - 1]; // the corresponding category
        }

        // pulls the list of different types of violations
        Citation.violation[] violations = Citation.violation.values();
        System.out.println("=[ Choose Violation Type ]=");
        for (int i = 0; i < violations.length; i++) 
        {                                                                       // prints each type of violation 
            System.out.println("[" + (i + 1) + "] - " + violations[i].name());  // prints Obstruction, IllegalParking, SignDisregard, and All violations
        }
        System.out.println("[" + (violations.length + 1) + "] - All");
        System.out.println("=========================================");
        int vChoice = Input.askMenu("Enter option: ", violations.length + 1);
        Citation.violation violation = null;
        if (vChoice <= violations.length)
        {
            violation = violations[vChoice - 1]; // the corresponding violation
        }

        // pulls the list of different types of payment methods
        Citation.payment[] methods = Citation.payment.values();
        System.out.println("=[ Choose Payment Method ]=");
        for (int i = 0; i < methods.length; i++)
        {
            System.out.println("[" + (i + 1) + "] - " + methods[i].name()); // prints Cash, Electronic, and All payment methods
        }
        System.out.println("[" + (methods.length + 1) + "] - All");
        System.out.println("=========================================");
        int mChoice = Input.askMenu("Enter option: ", methods.length + 1);
        Citation.payment method = null;
        if (mChoice <= methods.length)
        {
            method = methods[mChoice - 1]; // the corresponding payment method
        }

        // optional minimum collection total
        // lets the user pick the minimum value
        BigDecimal minTotal = askMinCollection();

        // query: the paid citations only
        QueryStructure q = new QueryStructure();
        q.addTable("citations", "c", JoinType.JOIN);
        q.addTable("vehicle", "v", JoinType.JOIN);
        q.addCondition("vehicle", ClauseType.ON, "AND", new Statement("v.plateno", "=", List.of("c.plateno")));

        q.addSelect("c.violtype");
        q.addSelect("c.paymeth");
        q.addSelect("COUNT(c.citno) AS settled_count");
        q.addSelect("SUM(c.fineamt) AS total_collections");

        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.citstat", "=", List.of("Paid")));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.paidat", ">=", List.of(start.toString())));
        q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.paidat", "<", List.of(end.plusDays(1).toString())));

        if (vehClass != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("v.vehclass", "=", List.of(vehClass)));
        }
        if (violation != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.violtype", "=", List.of(violation.name())));
        }
        if (method != null)
        {
            q.addCondition(null, ClauseType.WHERE, "AND", new Statement("c.paymeth", "=", List.of(method.name())));
        }

        q.addGroup("c.violtype");
        q.addGroup("c.paymeth");

        if (minTotal != null)
        {
            q.addCondition(null, ClauseType.HAVING, "AND",
                    new Statement("SUM(c.fineamt)", ">=", List.of(minTotal.toPlainString())));
        }

        q.addOrder("SUM(c.fineamt)", "DESC");
        q.addOrder("c.violtype", "ASC");
        q.addOrder("c.paymeth", "ASC");

        boolean ok = Main.DB.getQuery(q);

        // display labels for the filters
        // vehicle category
        String vehClassText = "All";
        if (vehClass != null)
        {
            vehClassText = vehClass;
        }

        // violation type
        String violationText = "All";
        if (violation != null)
        {
            violationText = violation.name();
        }

        // payment method
        String methodText = "All";
        if (method != null)
        {
            methodText = method.name();
        }

        // minimum collection total
        String minTotalText = "None";
        if (minTotal != null)
        {
            minTotalText = pesos(minTotal);
        }

        System.out.println();
        System.out.println("\n=========================================");
        System.out.println("=[           Citation Summary          ]=");
        System.out.println("=========================================");
        System.out.printf("%20s %-30s%n", "Payment Period:", start + " to " + end + " (inclusive)");
        System.out.printf("%20s %-30s%n", "Vehicle Category:", vehClassText);
        System.out.printf("%20s %-30s%n", "Violation Type:", violationText);
        System.out.printf("%20s %-30s%n", "Payment Method:", methodText);
        System.out.printf("%20s %-30s%n", "Minimum Collection:", minTotalText);
        System.out.println("Note: Includes Paid citations by payment date only (Pending/Voided excluded).");
        System.out.println("=========================================");

        if (!ok) // error
        {
            System.out.println("Error: the report could not be generated. See the database message above.");
            return;
        }

        if (q.resultTable.isEmpty())
        {
            System.out.println("No paid citations match these filters.");
            System.out.println("Settlements may occur even outside the selected filters.");
            System.out.println("=========================================");
            return;
        }

        System.out.printf("%-18s %-14s %10s %18s%n", "Violation", "Payment Method", "Settled", "Total Collections");
        System.out.println("===============================================================");

        int totalCount = 0;
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Map<String, String> row : q.resultTable)
        {
            int count = Integer.parseInt(row.get("settled_count"));
            BigDecimal total = new BigDecimal(row.get("total_collections"));

            totalCount += count;
            grandTotal = grandTotal.add(total);

            System.out.printf("%-18s %-14s %10d %18s%n",
                    cut(row.get("violtype"), 18),
                    cut(row.get("paymeth"), 14),
                    count,
                    pesos(total));
        }

        System.out.println("===============================================================");
        System.out.println("Groups listed: " + q.resultTable.size()
                + " | Settled citations: " + totalCount
                + " | Grand total: " + pesos(grandTotal));
        System.out.println("=========================================");
    }

    private BigDecimal askMinCollection()
    {
        while (true)
        {
            String value = ask("Enter minimum collection total in PHP (press Enter for none): ");
            if (value.isEmpty())
            {
                return null;
            }
            try {
                BigDecimal amount = new BigDecimal(value);
                if (amount.compareTo(BigDecimal.ZERO) >= 0)
                {
                    return amount;
                }
            } catch (NumberFormatException e)
            {
                // falls through to message below
            }
            System.out.println("Invalid Input. Enter a non-negative amount, or press Enter for none.");
        }
    }

    private String pesos(BigDecimal amount)
    {
        return String.format(Locale.US, "PHP %,.2f", amount);
    }


    /* HELPER */
    public Boolean checkIncident(String incno, String plateno, String licno)
    {
        QueryStructure query = new QueryStructure();

        query.addSelect("incno");
        query.addSelect("plateno");
        query.addSelect("licno");

        query.addTable("involvement", "", null);

        query.addCondition("involvement", QueryStructure.ClauseType.WHERE, "AND", new QueryStructure.Statement("incno", "=", List.of(incno)));
        query.addCondition("involvement", QueryStructure.ClauseType.WHERE, "AND", new QueryStructure.Statement("plateno", "=", List.of(plateno)));
        query.addCondition("involvement", QueryStructure.ClauseType.WHERE, "AND", new QueryStructure.Statement("licno", "=", List.of(licno)));

        Main.DB.getQuery(query);

        List<String> list = new ArrayList<>();

        for (Map<String, String> record : query.resultTable)
        {

            for (String value : record.values())
            {
                list.add(value);
            }

        }

        if (list.contains(licno) && list.contains(plateno) && list.contains(licno))
        {
            return true;
        } else
        {
            return false;
        }


    }

    public static List<String> showKeys(String key, List<String> desc, String table)
    {

        QueryStructure query = new QueryStructure();

        query.addSelect(key);
        for (String k: desc)
        {
            query.addSelect(k);
        }
        query.addTable(table, "", null);

        Main.DB.getQuery(query);

        List<String> list = new ArrayList<>();
        int var = 1;
        int count = 0;

        System.out.printf("[%s]\n", table);
        for (Map<String, String> record : query.resultTable)
        {

            for (String column : record.values())
            {

                if (var > desc.size())
                {
                    System.out.printf("%20s || ", column);
                    var = 0;
                    count++;
                    if (count == 2)
                    {
                        count = 0;
                        System.out.print("\n");
                    }
                } else
                {
                    System.out.printf("%20s | ", column);
                    list.add(column);
                }

                var++;

            }

        }

        return list;

    }

    public static String getForeignKey(QueryStructure.Statement condition, String fk, String table)
    {
        QueryStructure query = new QueryStructure();

        query.addSelect(fk);
        query.addTable(table, "", null);
        query.addCondition(table, QueryStructure.ClauseType.WHERE, null, condition);

        Main.DB.getQuery(query);

        for (Map<String, String> record : query.resultTable)
        {

            for (String column : record.keySet())
            {
                if (column.equalsIgnoreCase(fk))
                {
                    return record.get(column);
                }
            }

        }

        return null;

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

    public String timeNow()
    {
        LocalDateTime now = LocalDateTime.now();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return now.format(formatter);
    }


    public String getIncTime(String incno)
    {

        QueryStructure query = new QueryStructure();

        query.addSelect("occurat");
        query.addTable("incidents", "", null);

        query.addCondition("incidents", QueryStructure.ClauseType.WHERE, "AND", new QueryStructure.Statement("incno", "=", List.of(incno)));

        Main.DB.getQuery(query);

        String dateTime = null;

        for (Map<String, String> data : query.resultTable)
        {
            dateTime = data.get("occurat");
            break;
        }

        return dateTime;

    }

}
