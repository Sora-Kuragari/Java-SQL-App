package main;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import main.RecordSearch;
import model.Citation;
import model.QueryStructure;
import model.QueryStructure.JoinType;

public class CitationView{

    static Scanner sc = new Scanner(System.in);

    List<Citation> citationList = new ArrayList<>();

    

    public static void createCitation()
    {
        List<String> choices;
        int numTemp;

        String licno;
        String plateno;
        Citation.violation violtype;
        String incno;

        while (true)
        {

            // licno
            choices = showKeys("licno", List.of("fullname"), "drivers");
            System.out.print("License Number (Enter licno code [Case-Sensitive]): ");

            licno = sc.nextLine();

            if (!choices.contains(licno))
            {
                System.out.println("Invalid licno.");
                break;
            } 




            // plateno
            choices = showKeys("plateno", List.of("make", "model"), "vehicles");
            System.out.print("Plate Number (Enter plateno code [Case-Sensitive]): ");

            plateno = sc.nextLine();

            if (!choices.contains(plateno))
            {
                System.out.println("Invalid plateno.");
                break;
            } 



            // violtype
            System.out.println("[Violation Type]");
            System.out.println("[1] - Obstruction \n[2] - IllegalParking \n[3] - SignDisregard");
            System.out.print("Violation Type (Enter number): ");

            if (sc.hasNextInt())
            {
                numTemp = sc.nextInt();
            } else
            {
                System.out.println("Invalid Input");
                break;
            }

            switch (numTemp) {
                case 1:
                    violtype = Citation.violation.Obstruction;
                    break;
                case 2:
                    violtype = Citation.violation.IllegalParking;
                    break;
                case 3:
                    violtype = Citation.violation.SignDisregard;
                    break;
            
                default:
                    break;
            }




            
            // incno
            choices = showKeys("incno", List.of("summary"), "incidents");
            System.out.print("Incident Number (leave blank if none): ");

            incno = sc.nextLine();

            if (!choices.contains(incno) || !incno.isEmpty())
            {
                System.out.println("Invalid incno");
                break;
            }


            /* Automatic */
            // issuedat, fineamt
            


            break;

        }


        

    }

    public void CitationMenu()
    {
        int choice;
        Boolean out = false;

        while (!out)
        {

            System.out.println("=========================================");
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

                switch (choice) {
                    case 1:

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
            }

        }
    }

    
    public void displayCitation(Citation citation)
    {
        int choice;

        Boolean out = false;

        while (!out)
        {

            System.out.println("=========================================");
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
                        deleteCitation(citation);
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
    
                System.out.println("=========================================");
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
    
                switch (choice) {
                    case 1:
                        
                        break;
                    case 2:
                        
                        break;
                    case 3:
                        
                        break;
                    case 4:
                        
                        break;
                    case 5:
                        
                        break;
                    case 6:
                        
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

    public void deleteCitation(Citation citation)
    {

        int choice;
        String confirmation;

        if (citation.citstat == Citation.status.Pending)
        {
            
            System.out.println("=========================================");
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

    }

    public void voidCitation(Citation citation)
    {

        int choice;

        if (citation.citstat == Citation.status.Pending)
        {
            
            System.out.println("=========================================");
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
            
            System.out.println("=========================================");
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
                citation.fineamt = 0;
                
                if (choice == 1)
                {
                    citation.paymeth = Citation.payment.Cash;
                } else
                {
                    citation.paymeth = Citation.payment.Electronic;
                }

                citation.citstat = Citation.status.Paid;
                citation.paidat = timeNow();
                citation.receipt = citation.generateID("receipt", "citation");

                Main.DB.updateRecord("citations", Map.of("fineamt", "0", "paymeth", citation.paymeth.toString(),"paidat", citation.paidat, "citstat", "Paid", "receipt", citation.receipt), List.of(new QueryStructure.Statement("citno", "=", List.of(citation.citno))));

            }

        } else
        {
            System.out.printf("Citation is already %s\n", citation.citstat);
        }


    }



    /* HELPER */
    public Boolean checkIncident(String incno, String plateno, String licno)
    {
        QueryStructure query = new QueryStructure();

        query.addSelect(licno);
        query.addSelect(plateno);
        query.addSelect(licno);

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
            return sc.nextInt();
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

}
