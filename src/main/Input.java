package main;

public final class Input {

    public static class Cancelled extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    // Reads a whole line, "/cancel" aborts the current action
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

    public static String cut(String text, int max)
    {
        if (text == null) return "";

        return text.length() <= max ? text : text.substring(0, max - 2) + "..";
    }
}