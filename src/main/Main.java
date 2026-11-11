package main;


import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import model.DatabaseService;
import model.Master;
import model.QueryStructure;
import model.Citation.citation;
import testing.QueryTestData;

public class Main {

    public static Scanner sc = new Scanner(System.in);

    public static DatabaseService DB = new DatabaseService();

    public static void main(String[] args) {

        int choice = 0;
        boolean running = true;

        System.out.println("NEED THE G03_vehincident!!!");

        System.out.print("User: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        DB.login(username, password);

        // while (running)
        // {
        //     System.out.println("Vehicle Incidents and Violations");
        //     System.out.println("[1] - Vehicle");
        //     System.out.println("[2] - Driver");
        //     System.out.println("[3] - Incident");
        //     System.out.println("[4] - Citation");

        //     if (sc.hasNextInt())
        //     {
        //         choice = sc.nextInt();
        //         if (choice < 1 || choice > 4)
        //         {
        //             System.out.println("Invalid");
        //             continue;
        //         }
        //     } else
        //     {
        //         System.out.println("Invalid");
        //     }


        //     switch (choice) {
        //         case 1:
        //             System.out.println("MEMBER 1 work!");
        //             break;
        //         case 2:
        //             System.out.println("MEMBER 2 work!");
        //             break;
        //         case 3:
        //             System.out.println("MEMBER 3 work!");
        //             break;
        //         case 4:
        //             System.out.println("MEMBER 4 work!");
        //             break;
        //         case 5:
        //             running = false;
        //             break;
            
        //         default:
        //             break;
        //     }

        // }

        /* TEST CASE FOR INSERTING, UPDATING and DELETING */
        /* Need the `C06GunPermitIssuanceDB` */

        // DB.addRecord("FirearmType", QueryTestData.addFirearmTypeTest1());

        // DB.updateRecord(
        //     "FirearmType",
        //     QueryTestData.updateFirearmTypeTest1(),
        //     QueryTestData.firearmTypeConditionTest1()
        // );

        // DB.deleteRecord(
        //     "FirearmType",
        //     QueryTestData.firearmTypeConditionTest1()
        // );


        // Master ms = new Master(5);

        /* TEST CASE FOR GENERATING ID WHEN CREATING NEW RECORD */
        // System.out.println(ms.generateID("citno", "citations"));

        // System.out.println("\n\n\n\n\n");

        /* TEST CASES in QUERY STATEMENTS */
        // QueryStructure query = QueryTestData.testCase1();
        // QueryStructure query = QueryTestData.testCase2();
        // QueryStructure query = QueryTestData.testCase3();
        // QueryStructure query = QueryTestData.testCase4();
        // QueryStructure query = QueryTestData.testCase5();

        /* TEST CASE FOR TESTING FINDING SPECIFIC RECORD */
        // List<String> conds = new ArrayList<>();
        // conds.add("incno = 'I2500729'");
        // conds.add("plateno = 'G03-0171'");
        // QueryStructure query = ms.getRecords(conds, "involvement");



        // /* FOR SEEING THE RESULT */
        // Boolean isFirst = true;

        // if (DB.getQuery(query))
        // {
        //     for (QueryStructure.Data row : query.resultTable)
        //     {
        //         if (isFirst)
        //         {
        //             for (String column : row.columns())
        //             {
        //                 System.out.printf("%15s | ", column);
        //                 isFirst = false;
        //             }

        //         }

        //         System.out.println("");

        //         for (String value : row.values())
        //         {
        //             System.out.printf("%15s | ", value);
        //         }
        //     }
        // } else
        // {
        //     System.out.println("ERROR");
        // }





        // Closing The Connection ALWAYS
        try {
            DB.closeConnection();
        } catch (Exception e)
        {
            System.out.println(e);
        }
    }

}
