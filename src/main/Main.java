package main;


import java.util.Scanner;

import model.DatabaseService;
import model.QueryStructure;
import testing.QueryTestData;

public class Main {

    public static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        int choice;
        boolean running = true;

        System.out.println("NEED THE G03_vehincident!!!");

        System.out.print("User: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        DatabaseService DB = new DatabaseService(username, password);

        while (running)
        {
            System.out.println("Vehicle Incidents and Violations");
            System.out.println("[1] - Vehicle");
            System.out.println("[2] - Driver");
            System.out.println("[3] - Incident");
            System.out.println("[4] - Citation");

            if (sc.hasNextInt())
            {
                choice = sc.nextInt();
                if (choice < 1 || choice > 4)
                {
                    System.out.println("Invalid");
                    continue;
                }
            } else
            {
                System.out.println("Invalid");
                continue;
            }


            switch (choice) {
                case 1:
                    System.out.println("MEMBER 1 work!");
                    break;
                case 2:
                    System.out.println("MEMBER 2 work!");
                    break;
                case 3:
                    System.out.println("MEMBER 3 work!");
                    break;
                case 4:
                    System.out.println("MEMBER 4 work!");
                    break;
                case 5:
                    running = false;
                    break;
            
                default:
                    break;
            }

        }






        QueryStructure query = QueryTestData.testCase1();
        // QueryStructure query = QueryTestData.testCase2();
        // QueryStructure query = QueryTestData.testCase3();
        // QueryStructure query = QueryTestData.testCase4();
        // QueryStructure query = QueryTestData.testCase5();

        Boolean isFirst = true;

        if (DB.getQuery(query))
        {
            for (QueryStructure.Data row : query.resultTable)
            {
                if (isFirst)
                {
                    for (String column : row.columns())
                    {
                        System.out.printf("%15s | ", column);
                        isFirst = false;
                    }

                }

                System.out.println("");

                for (String value : row.values())
                {
                    System.out.printf("%15s | ", value);
                }
            }
        } else
        {
            System.out.println("ERROR");
        }





        // Closing The Connection ALWAYS
        try {
            DB.closeConnection();
        } catch (Exception e)
        {
            System.out.println(e);
        }
    }

}
