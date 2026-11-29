package main;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Console input helpers shared by every view (driver, vehicle, incident, citation, reports).
 *
 * Every prompt goes through ask(), so typing /cancel at ANY prompt throws Input.Cancelled.
 * Each view's menu catches it and returns to the menu (see DriverView.menu()).
 *
 * Contents:
 *   ask, cut                         basics
 *   confirm                          yes/no before a save, delete or void
 *   confirmByTyping                  "type the key to confirm" before a delete
 *   askMenu                          numbered menu, returns the number
 *   askDate, askPeriod, parseDate    strict YYYY-MM-DD dates and date ranges
 *   askMinimum                       optional whole number, blank = none
 */
public final class Input {

    /** Thrown when the user types /cancel at a prompt. */
    public static class Cancelled extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    /** A date range. Both days are meant to be included. */
    public record Period(LocalDate start, LocalDate end) {}

    // Strict: rejects 2025-02-30, 2025-2-3, etc.
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private Input()
    {
    }

    /* ------------------------------------------------------------------ */
    /* BASICS                                                             */
    /* ------------------------------------------------------------------ */

    /** Reads a whole line, trimmed. "/cancel" aborts the current action. */
    public static String ask(String prompt)
    {
        System.out.print(prompt);

        String line = Main.sc.nextLine().trim();

        if (line.equalsIgnoreCase("/cancel"))
        {
            throw new Cancelled();
        }

        return line;
    }

    /** Shortens text for table columns. null becomes "". */
    public static String cut(String text, int max)
    {
        if (text == null)
        {
            return "";
        }
        if (text.length() <= max)
        {
            return text;
        }

        return text.substring(0, max - 2) + "..";
    }

    /* ------------------------------------------------------------------ */
    /* CONFIRMATIONS                                                      */
    /* ------------------------------------------------------------------ */

    /** Asks yes/no and repeats until the answer is yes, y, no or n. @return true for yes */
    public static boolean confirm(String question)
    {
        while (true)
        {
            String answer = ask(question + " (yes/no): ").toLowerCase();

            if (answer.equals("yes") || answer.equals("y")) return true;
            if (answer.equals("no") || answer.equals("n")) return false;

            System.out.println("Please type yes or no.");
        }
    }

    /**
     * Stronger confirmation for deletes: the user must type the record's key.
     * @param keyName what the key is called, e.g. "license number"
     * @param key the value to type, e.g. the license number
     * @return true only when the typed text matches the key (any other input, even Enter, is false)
     */
    public static boolean confirmByTyping(String keyName, String key)
    {
        String typed = ask("Type the " + keyName + " " + key + " to confirm the deletion (anything else cancels): ");

        return typed.equalsIgnoreCase(key);
    }

    /* ------------------------------------------------------------------ */
    /* MENUS AND NUMBERS                                                  */
    /* ------------------------------------------------------------------ */

    /**
     * The caller prints the numbered options, this reads the choice.
     * @return a number from 1 to max (repeats until valid)
     */
    public static int askMenu(String prompt, int max)
    {
        while (true)
        {
            String value = ask(prompt);

            try {
                int choice = Integer.parseInt(value);

                if (choice >= 1 && choice <= max)
                {
                    return choice;
                }
            } catch (NumberFormatException e)
            {
                // falls through to the message below
            }

            System.out.println("Invalid choice. Enter a number from 1 to " + max + ".");
        }
    }

    /** Optional whole number. Blank = 0 ("no minimum"). Repeats until blank or a number 0 or more. */
    public static int askMinimum(String prompt)
    {
        while (true)
        {
            String value = ask(prompt);

            if (value.isEmpty())
            {
                return 0;
            }

            try {
                int minimum = Integer.parseInt(value);

                if (minimum >= 0)
                {
                    return minimum;
                }
            } catch (NumberFormatException e)
            {
                // falls through to the message below
            }

            System.out.println("Enter a whole number (0 or more), or press Enter for none.");
        }
    }

    /* ------------------------------------------------------------------ */
    /* DATES                                                              */
    /* ------------------------------------------------------------------ */

    /** Strict YYYY-MM-DD. @throws IllegalArgumentException with a message that can be shown to the user */
    public static LocalDate parseDate(String raw)
    {
        if (raw == null || raw.trim().isEmpty())
        {
            throw new IllegalArgumentException("A date is required.");
        }

        try {
            return LocalDate.parse(raw.trim(), DATE_FORMAT);
        } catch (DateTimeParseException e)
        {
            throw new IllegalArgumentException("Enter a real date as YYYY-MM-DD, for example 2001-03-25.");
        }
    }

    /** Required date. Repeats until the input is a real YYYY-MM-DD date. */
    public static LocalDate askDate(String label)
    {
        while (true)
        {
            String value = ask(label + " (YYYY-MM-DD): ");

            try {
                return parseDate(value);
            } catch (IllegalArgumentException e)
            {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    /**
     * Asks for a start and an end date and repeats both until the start is not after the end.
     * Both days are meant to be included. For a SQL query use  column >= start  AND  column < end.plusDays(1).
     */
    public static Period askPeriod(String startLabel, String endLabel)
    {
        while (true)
        {
            LocalDate start = askDate(startLabel);
            LocalDate end = askDate(endLabel);

            if (!start.isAfter(end))
            {
                return new Period(start, end);
            }

            System.out.println("The start date is after the end date. Please enter the period again.");
        }
    }
}