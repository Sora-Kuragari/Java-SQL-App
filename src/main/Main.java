package main;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

        /* TOUCH ONLY IF YOU UNDERSTAND */
        System.out.println("NEED THE G03_vehincident!!!");

        System.out.print("User: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        DB.login(username, password);
        /* END */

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

        // GET QUERY
        QueryStructure query = QueryTestData.testCase1();
        // QueryStructure query = QueryTestData.getQueryTest2();
        // QueryStructure query = QueryTestData.getQueryTest3();




        

        /* FOR SEEING THE RESULT */
        Boolean isFirst = true;

        if (DB.getQuery(query))
        {
            for (Map<String, String> row : query.resultTable)
            {
                if (isFirst)
                {
                    for (String column : row.keySet())
                    {
                        System.out.printf("%15s | ", column);
                    }

                    System.out.println();
                    isFirst = false;
                }

                for (String value : row.values())
                {
                    System.out.printf("%15s | ", value);
                }

                System.out.println();
            }

            if (query.resultTable.isEmpty())
            {
                System.out.println("No records found.");
            }

        }
        else
        {
            System.out.println("ERROR");
        }




        /* DO NOT TOUCH */
        // Closing The Connection ALWAYS
        try {
            DB.closeConnection();
        } catch (Exception e)
        {
            System.out.println(e);
        }
    }

}
