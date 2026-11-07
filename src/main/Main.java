package main;


import java.util.Scanner;

import database.DatabaseService;
import model.QueryStructure;
import testing.QueryTestData;

public class Main {

    public static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("NEED THE G03_vehincident FOR TESTING");

        System.out.print("User: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        DatabaseService DB = new DatabaseService(username, password);

        // QueryStructure query = QueryTestData.testCase1();
        // QueryStructure query = QueryTestData.testCase2();
        // QueryStructure query = QueryTestData.testCase3();
        QueryStructure query = QueryTestData.testCase4();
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

        try {
            DB.closeConnection();
        } catch (Exception e)
        {
            System.out.println(e);
        }

    }

}
