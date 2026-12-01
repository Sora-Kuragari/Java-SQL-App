package main;

import java.util.Scanner;
import model.DatabaseService;

public class Main {

    public static Scanner sc = new Scanner(System.in);

    public static DatabaseService DB = new DatabaseService();

    public static void main(String[] args) {

        /* TOUCH ONLY IF YOU UNDERSTAND */
        System.out.println("NEED THE G03_vehincident!!!");

        System.out.print("User: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        DB.login(username, password);
        /* END */

        VehicleView vehicleView = new VehicleView();
        DriverView driverView = new DriverView();  
        CitationView citationView = new CitationView();
        IncidentView incidentView = new IncidentView();
        boolean running = true;

        while (running)
        {
            printMenu();

            switch (readChoice())
            {
                case 1:
                    vehicleView.menu();
                    break;
                case 2:
                    driverView.DriverMenu();  
                    break;
                case 3:
                    incidentView.menu();
                    break;
                case 4:
                    citationView.CitationMenu();
                    break;
                case 5:
                    reportsMenu(vehicleView, driverView, citationView, incidentView);
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Enter a number from the menu.");
            }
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

    private static void printMenu()
    {
        System.out.println();
        System.out.println("=== Vehicle Incidents and Violations ===");
        System.out.println("[1] - Vehicle");
        System.out.println("[2] - Driver");
        System.out.println("[3] - Incident");
        System.out.println("[4] - Citation");
        System.out.println("[5] - Reports");
        System.out.println("[0] - Exit");
        System.out.print("Enter a number: ");
    }

    // Reads a whole line so bad input never gets stuck in the Scanner.
    // Returns -1 when the input is not a number.
    private static int readChoice()
    {
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e)
        {
            return -1;
        }
    }

    private static void reportsMenu(VehicleView vehicleView, DriverView driverView, CitationView citationView, IncidentView incidentView)
    {
        boolean back = false;
        while (!back)
        {
            System.out.println();
            System.out.println("=== Reports ===");
            System.out.println("[1] - Report 1: Vehicle Incident Involvement");
            System.out.println("[2] - Report 2: Driver Citation Summary");
            System.out.println("[3] - Report 3: Barangay Incident Summary (Member 3)");
            System.out.println("[4] - Report 4: Citation Settlement Summary (Member 4)");
            System.out.println("[0] - Back to main menu");
            System.out.print("Enter a number: ");

            switch (readChoice())
            {
                case 1:
                    vehicleView.report();
                    break;
                case 2:
                    driverView.generateReport();
                    break;
                case 3:
                    incidentView.report();
                    break;
                case 4:
                    citationView.report();
                    break;
                case 0:
                    back = true;
                    break;
                default:
                    System.out.println("Invalid choice. Enter a number from the menu.");
            }
        }
    }

}