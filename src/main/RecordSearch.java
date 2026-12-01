package main;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.JoinType;
import model.QueryStructure.Statement;

/**
 * Generic "filter, list, pick one" search used by every record type.
 *
 * It asks for the filters, runs the query, shows a paged list and lets the user pick a row.
 * A subclass only describes its own record: filters(), configure(), fromRow(), headers(), cells().
 *
 * Two ways to use a subclass:
 *   find(heading)   interactive: prompts, lists, returns the chosen item (null = nothing matched or cancelled)
 *   query(values)   silent: no prompts, returns every match (null = the query failed)
 *
 * find() prints the prompts, the list and the "No ... found" message. It does NOT print the details of the
 * chosen record. The caller does that, as DriverView does with showDriver(chosen).
 *
 * ====================================================================================
 * HOW TO WRITE A SEARCH FOR YOUR OWN RECORD
 * ====================================================================================
 *
 * 1. Create a class in the main package, e.g.  public class MySearch extends RecordSearch<T>
 *    T is what find() returns. Use a model object with a fromRow(...) method (like Driver),
 *    or Map<String, String> to get the raw row (read values with row.get("plateno")).
 *    The Citation class cannot be used as T because its constructor generates a new ID.
 *
 * 2. Fill in the methods:
 *      title()      plural name used in messages, e.g. "vehicles"
 *      filters()    one Filter per search criterion in the case, in the order they are asked
 *      configure()  the fixed query: addTable (with joins), addSelect, addOrder.
 *                   Do NOT add WHERE conditions here. The filters add them for you.
 *      fromRow()    turns one result row into T
 *      headers()    column titles of the list
 *      cells()      the values of one list row, same count and order as headers()
 *      emptyHint()  optional: what "no match" means for this record
 *
 * 3. Choose the kind of each Filter:
 *      Filter.exact(label, column)                  the complete value is typed
 *      Filter.like(label, column)                   any part of the value is typed
 *      Filter.choice(label, column, "A", "B")       fixed menu, the user picks a number
 *      Filter.choice(label, column, lookup(table, valueColumn, labelColumn))
 *                                                   menu read from a lookup table (e.g. barangay)
 *      Filter.from(label, column) then Filter.until(label, column)
 *                                                   date range. Put them one after the other, same column.
 *                                                   The last day is included completely.
 *
 * 4. Things that are easy to get wrong:
 *      - Columns carry the table alias, e.g. "d.licno", and the alias must match addTable.
 *      - A join needs addTable(name, alias, JoinType.JOIN or LEFTJOIN) AND an ON condition:
 *          q.addCondition("tableName", ClauseType.ON, "AND", new Statement("a.x", "=", List.of("b.y")));
 *        The first argument is the table NAME, and the value is a column of the other table.
 *      - Use LEFTJOIN when the other table may have no row (e.g. fleet number of a private vehicle).
 *      - Result columns come back without the alias: "d.fullname" is row.get("fullname").
 *        If two tables share a column name, select one with AS (e.g. "c.licno AS cit_licno").
 *      - Columns that can be NULL: use cell(row, "key") in cells(). It shows "-".
 *      - A join that only one filter needs: override configure(q, values) instead of configure(q)
 *        and add the table only when that filter's value is not blank. This avoids repeated rows.
 *      - The values passed to query() follow the order of filters(). "" skips a filter.
 *
 * 5. Use it:
 *      Map<String, String> row = new MySearch().find("Search / list things");
 *      if (row != null) { ... show it, correct it, delete it ... }
 *
 * ====================================================================================
 * WHAT THE CASE LISTS FOR EACH SEARCH (to check your filters, columns and order)
 * ====================================================================================
 *
 *   Vehicle (Member 1)
 *     Filters: plate, part of owner name, vehicle category, operator-scoped fleet reference
 *     Columns: plate, manufacturer, model, category, current owner, fleet reference
 *     Order:   plate
 *     Tables:  vehicle, owner, hirevehicle (fleet number, only for ForHire vehicles)
 *     Note:    fleet numbers are unique only within one operator
 *
 *   Dispatch verification (Member 1)
 *     Filters: dispatch reference, plate, run reference, departure date range
 *     Columns: reference, plate, run reference, departure, origin, destination, confirmation time
 *     Order:   departure newest first, then reference
 *     Note:    no match must not be presented as proof that a vehicle never operated
 *
 *   Incident (Member 3)
 *     Filters: incident reference, occurrence date range, barangay, category, status, involved plate
 *     Columns: reference, occurrence time, barangay, location, category, status
 *     Order:   newest occurrence first, then reference
 *     Note:    the involved plate needs the involvement table. Join it only when a plate is entered.
 *
 *   Citation (Member 4)
 *     Filters: citation number, license number, driver name, plate, issuance date range, violation, status
 *     Columns: citation number, driver, vehicle, issuance time, violation, assessed amount, status,
 *              settlement details (paid time, method, receipt) when present
 *     Order:   newest issuance first, then citation number
 *     Note:    a blank payment value is not proof of settlement. Only the status says that.
 */
public abstract class RecordSearch<T> {

    /* ------------------------------------------------------------------ */
    /* FILTER TYPES                                                       */
    /* ------------------------------------------------------------------ */

    public enum Kind {
        EXACT,       // column = value                 (typed text, the complete value)
        LIKE,        // column LIKE '%value%'          (typed text, any part of the value)
        CHOICE,      // column = stored value          (the user picks a number from a menu)
        DATE_FROM,   // column >= date                 (first day, included)
        DATE_TO      // column <  date + 1 day         (last day, included completely)
    }

    /** One menu entry: the stored value that goes into the query, and the text the user sees. */
    public record Option(String value, String label) {
        public static Option of(String value)
        {
            return new Option(value, value);
        }
    }

    /**
     * One search criterion.
     * label   the prompt shown to the user. Date labels should include the format, e.g. "Issued from (YYYY-MM-DD)".
     *         Text after " (" is left out of the "No ... found for" message.
     * column  the column in the query, with its table alias (e.g. "d.licno")
     * kind    how the value is compared
     * options only used by CHOICE. A Supplier so a lookup table is read only when the menu is shown.
     */
    public record Filter(String label, String column, Kind kind, Supplier<List<Option>> options) {

        public Filter(String label, String column, boolean exact)
        {
            this(label, column, kindOf(exact), () -> List.of());
        }

        private static Kind kindOf(boolean exact)
        {
            if (exact)
            {
                return Kind.EXACT;
            }

            return Kind.LIKE;
        }

        public static Filter exact(String label, String column)
        {
            return new Filter(label, column, Kind.EXACT, () -> List.of());
        }

        public static Filter like(String label, String column)
        {
            return new Filter(label, column, Kind.LIKE, () -> List.of());
        }

        /** First day of a period. Use together with until() on the same column. */
        public static Filter from(String label, String column)
        {
            return new Filter(label, column, Kind.DATE_FROM, () -> List.of());
        }

        /** Last day of a period. The whole day is included. */
        public static Filter until(String label, String column)
        {
            return new Filter(label, column, Kind.DATE_TO, () -> List.of());
        }

        /** Menu of fixed values where the label is the stored value (e.g. "Open", "Closed"). */
        public static Filter choice(String label, String column, String... values)
        {
            List<Option> list = new ArrayList<>();

            for (String v : values) list.add(Option.of(v));

            return new Filter(label, column, Kind.CHOICE, () -> list);
        }

        /** Menu read from somewhere else, usually lookup(...). */
        public static Filter choice(String label, String column, Supplier<List<Option>> options)
        {
            return new Filter(label, column, Kind.CHOICE, options);
        }
    }

    /* ------------------------------------------------------------------ */
    /* WHAT A SUBCLASS SUPPLIES                                           */
    /* ------------------------------------------------------------------ */

    /** Plural name used in messages, e.g. "drivers". */
    protected abstract String title();

    /** The criteria, in the order the user is asked. The values passed to query() follow this order. */
    protected abstract List<Filter> filters();

    /**
     * The fixed part of the query: tables, joins, selected columns and ordering.
     * Override this one when the query does not depend on what the user typed.
     */
    protected void configure(QueryStructure q)
    {
    }

    /**
     * Same as configure(q), but also receives the values (in filters() order, "" = not filled in).
     * Override this one when a join is only needed for some filters.
     * The default calls configure(q), so existing subclasses keep working.
     */
    protected void configure(QueryStructure q, List<String> values)
    {
        configure(q);
    }

    /** Turns one result row (column label -> value) into the item the search returns. */
    protected abstract T fromRow(Map<String, String> row);

    /** Column titles of the list. cells() must return the same number of entries. */
    protected abstract String[] headers();

    /** The values of one list row. Use cell(row, key) for rows that can contain nulls. */
    protected abstract String[] cells(T item);

    /** Shown after "No ... found for: ...". Override to explain what an empty result means. */
    protected String emptyHint()
    {
        return "That only means no saved record matches these filters. Check the spelling or remove a filter.";
    }

    /**
     * true = the user fills in ONE filter only. Asking stops at the first filter that is not blank,
     * and the remaining filters are skipped.
     * false (default) = every filter is asked and they are combined.
     */
    protected boolean oneFilterOnly()
    {
        return false;
    }

    protected boolean inputRequired()
    {
        return false;
    }

    /* ------------------------------------------------------------------ */
    /* HELPERS FOR SUBCLASSES                                             */
    /* ------------------------------------------------------------------ */

    /** A menu read from a lookup table, e.g. lookup("barangay", "brgycode", "brgyname"). */
    public static Supplier<List<Option>> lookup(String table, String valueColumn, String labelColumn)
    {
        return () -> {
            QueryStructure q = new QueryStructure();

            q.addTable(table, "t", JoinType.JOIN);
            q.addSelect(valueColumn);

            if (!labelColumn.equals(valueColumn))
            {
                q.addSelect(labelColumn);
            }

            q.addOrder(labelColumn, "ASC");

            List<Option> result = new ArrayList<>();

            if (Main.DB.getQuery(q))
            {
                for (Map<String, String> row : q.resultTable)
                {
                    result.add(new Option(row.get(valueColumn), row.get(labelColumn)));
                }
            }

            return result;
        };
    }

    /** Names of an enum's constants, e.g. names(Citation.citation.values()). */
    public static String[] names(Enum<?>[] values)
    {
        String[] result = new String[values.length];

        for (int i = 0; i < values.length; i++) result[i] = values[i].name();

        return result;
    }

    /** A cell value for display. A missing (NULL) or blank value shows as "-". */
    protected static String cell(Map<String, String> row, String key)
    {
        String v = row.get(key);

        if (v == null || v.trim().isEmpty())
        {
            return "-";
        }

        return v;
    }

    /* ------------------------------------------------------------------ */
    /* QUERY                                                              */
    /* ------------------------------------------------------------------ */

    /**
     * Runs the search without prompting.
     * @param values one value per filter, in filters() order. A blank value means the filter is not applied.
     * @return the matches, or null when the query failed
     */
    public List<T> query(List<String> values)
    {
        List<Filter> fs = filters();

        if (values.size() != fs.size())
        {
            throw new IllegalArgumentException(title() + " search expects " + fs.size() + " values but got " + values.size());
        }

        QueryStructure q = new QueryStructure();

        configure(q, values);

        if (q.fromTable.isEmpty())
        {
            throw new IllegalStateException(title() + " search: configure() did not add a table");
        }

        for (int i = 0; i < fs.size(); i++)
        {
            String v = values.get(i);

            if (v == null || v.trim().isEmpty())
            {
                continue;
            }

            Filter f = fs.get(i);
            Statement condition;

            switch (f.kind())
            {
                case LIKE:
                    condition = new Statement(f.column(), "LIKE", List.of(contains(v)));
                    break;
                case DATE_FROM:
                    condition = new Statement(f.column(), ">=", List.of(Input.parseDate(v).toString()));
                    break;
                case DATE_TO:
                    // The last day is included completely: before the day after
                    condition = new Statement(f.column(), "<", List.of(Input.parseDate(v).plusDays(1).toString()));
                    break;
                default:    // EXACT and CHOICE
                    condition = new Statement(f.column(), "=", List.of(v));
            }

            q.addCondition(null, ClauseType.WHERE, "AND", condition);
        }

        if (!Main.DB.getQuery(q))
        {
            return null;
        }

        List<T> result = new ArrayList<>();

        for (Map<String, String> row : q.resultTable)
        {
            result.add(fromRow(row));
        }

        return result;
    }

    /* ------------------------------------------------------------------ */
    /* FIND (INTERACTIVE)                                                 */
    /* ------------------------------------------------------------------ */

    /** @return the chosen item, or null when nothing matched or the user cancelled a list */
    public T find(String heading)
    {
        System.out.println();
        System.out.println("=== " + heading + " ===");
        if (oneFilterOnly())
        {
            System.out.println("Fill in ONE filter (press Enter to skip to the next one). All blank = everything.");
        } else
        {
            System.out.println("Leave a filter blank to skip it (all blank = everything).");
        }

        List<Filter> fs = filters();
        List<String> values = askFilters(fs);

        List<T> found = query(values);

        if (found == null)
        {
            System.out.println("The search could not be completed. See the database message above.");
            return null;
        }

        if (found.isEmpty())
        {
            System.out.println("No " + title() + " found for: " + describe(fs, values));
            System.out.println(emptyHint());
            return null;
        }

        if (found.size() == 1)
        {
            System.out.println("1 record found.");
            return found.get(0);
        }

        System.out.println(found.size() + " " + title() + " found. Select one.");

        return select(found);
    }

    public List<String> askFilters(List<Filter> fs)
    {
        String[] values = new String[fs.size()];
        int i = 0;

        while (i < fs.size())
        {
            Filter f = fs.get(i);

            switch (f.kind())
            {
                case CHOICE:
                    values[i] = askChoice(f);
                    break;
                case DATE_FROM:
                case DATE_TO:
                    values[i] = askDate(f);
                    break;
                default:
                    values[i] = Input.ask(f.label() + ": ");
            }

            // stop asking as soon as one filter has a value
            if (oneFilterOnly() && !values[i].isEmpty())
            {
                for (int j = i + 1; j < values.length; j++) values[j] = "";
                break;
            }

            // Repeat when value is required
            if (inputRequired() && values[i].isEmpty() && f.kind() != Kind.CHOICE)
            {
                System.out.println("Cannot be empty.");
                continue;
            }

            // A period must not end before it starts: ask the start date again
            if (f.kind() == Kind.DATE_TO && i > 0)
            {
                Filter previous = fs.get(i - 1);

                if (previous.kind() == Kind.DATE_FROM
                        && previous.column().equals(f.column())
                        && !values[i - 1].isEmpty()
                        && !values[i].isEmpty()
                        && Input.parseDate(values[i - 1]).isAfter(Input.parseDate(values[i])))
                {
                    System.out.println("The start date is after the end date. Please enter the period again.");
                    i--;
                    continue;
                }
            }

            i++;
        }

        return Arrays.asList(values);
    }

    /** Numbered menu. The value that comes back is the stored value, not the number. Blank = no filter. */
    private String askChoice(Filter f)
    {
        List<Option> options = f.options().get();

        if (options == null || options.isEmpty())
        {
            System.out.println("No choices are available for " + f.label() + ", so this filter is skipped.");
            return "";
        }

        System.out.println(f.label() + " (enter a number):");

        for (int i = 0; i < options.size(); i++)
        {
            Option o = options.get(i);
            String shown = o.label() + " (" + o.value() + ")";

            if (o.label().equals(o.value()))
            {
                shown = o.label();
            }

            System.out.println("  [" + (i + 1) + "] " + shown);
        }

        System.out.println("  [0] Any (no filter)");

        while (true)
        {
            String in = Input.ask("Enter a number (press Enter or 0 for any): ");

            if (in.isEmpty() || in.equals("0"))
            {
                return "";
            }

            try {
                int n = Integer.parseInt(in);

                if (n >= 1 && n <= options.size())
                {
                    return options.get(n - 1).value();
                }
            } catch (NumberFormatException e)
            {
                // falls through to the message below
            }

            System.out.println("Invalid choice. Enter a number from 0 to " + options.size() + ".");
        }
    }

    /** Strict YYYY-MM-DD (same rules as the rest of the program). Blank = no filter. */
    private String askDate(Filter f)
    {
        while (true)
        {
            String in = Input.ask(f.label() + ": ");

            if (in.isEmpty())
            {
                return "";
            }

            try {
                return Input.parseDate(in).toString();
            } catch (IllegalArgumentException e)
            {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    public T select(List<T> list)
    {
        int pages = (list.size() + 14) / 15;
        int page = 0;

        while (true)
        {
            int from = page * 15;
            int to = Math.min(from + 15, list.size());

            printTable(list, from, to);
            System.out.println("Page " + (page + 1) + " of " + pages + " (" + list.size() + " " + title() + ")");

            String in = Input.ask("Enter a row number to select, [N]ext page, [P]revious page, [0] cancel: ").toLowerCase();

            if (in.equals("n"))
            {
                if (page < pages - 1)
                {
                    page++;
                }
                else System.out.println("This is the last page.");
            } else if (in.equals("p"))
            {
                if (page > 0) page--;
                else System.out.println("This is the first page.");
            } else if (in.equals("0"))
            {
                return null;
            } else
            {
                try {
                    int row = Integer.parseInt(in);

                    if (row >= 1 && row <= list.size())
                    {
                        return list.get(row - 1);
                    }
                } catch (NumberFormatException e)
                {
                    // falls through to the message below
                }

                System.out.println("Invalid choice. Enter a row number from the list, N, P or 0.");
            }
        }
    }

    /** Column widths come from the rows on screen (max 30). Also used outside find(), e.g. duplicate warnings. */
    public void printTable(List<T> list, int from, int to)
    {
        String[] h = headers();
        int[] w = new int[h.length];

        for (int j = 0; j < h.length; j++) w[j] = h[j].length();

        for (int i = from; i < to; i++)
        {
            String[] c = cells(list.get(i));

            for (int j = 0; j < h.length; j++)
            {
                w[j] = Math.min(30, Math.max(w[j], Input.cut(c[j], 30).length()));
            }
        }

        StringBuilder fmt = new StringBuilder("%-4s");
        for (int j = 0; j < h.length; j++) fmt.append(" %-").append(w[j]).append("s");
        fmt.append("%n");

        List<String> head = new ArrayList<>();
        head.add("No.");
        head.addAll(Arrays.asList(h));

        System.out.println();
        System.out.printf(fmt.toString(), head.toArray());

        for (int i = from; i < to; i++)
        {
            String[] c = cells(list.get(i));
            List<String> line = new ArrayList<>();

            line.add(String.valueOf(i + 1));
            for (int j = 0; j < h.length; j++) line.add(Input.cut(c[j], w[j]));

            System.out.printf(fmt.toString(), line.toArray());
        }
    }

    /** '%term%' with the LIKE wildcards escaped, so "50%" or "a_b" are searched literally. */
    private String contains(String term)
    {
        return "%" + term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private String describe(List<Filter> fs, List<String> values)
    {
        List<String> parts = new ArrayList<>();

        for (int i = 0; i < fs.size(); i++)
        {
            String v = values.get(i);

            if (v == null || v.isEmpty())
            {
                continue;
            }

            Filter f = fs.get(i);
            String name = f.label().replaceAll("\\s*\\(.*$", "");

            switch (f.kind())
            {
                case LIKE:
                    parts.add(name + " containing \"" + v + "\"");
                    break;
                case DATE_FROM:
                case DATE_TO:
                    parts.add(name + " " + v);
                    break;
                default:
                    parts.add(name + " = " + v);
            }
        }
        if (parts.isEmpty())
        {
            return "(no filters)";
        }

        return String.join(", ", parts);
    }
}