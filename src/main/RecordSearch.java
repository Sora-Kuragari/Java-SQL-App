package main;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.QueryStructure;
import model.QueryStructure.ClauseType;
import model.QueryStructure.Statement;

// Generic "filter, list, pick one" search. A subclass only describes its own table.
public abstract class RecordSearch<T> {

    // exact = true uses "=", otherwise LIKE '%term%'
    public record Filter(String label, String column, boolean exact) {}

    private static final int PAGE_SIZE = 15;

    /* What a subclass supplies */
    protected abstract String title();                          // plural, ex: "drivers"
    protected abstract List<Filter> filters();
    protected abstract void configure(QueryStructure q);        // tables, selects, joins, order
    protected abstract T fromRow(Map<String, String> row);
    protected abstract String[] headers();
    protected abstract String[] cells(T item);                  // same length as headers()

    // Values are in the same order as filters(). Blank = not applied. @return null if the query failed
    public List<T> query(List<String> values)
    {
        QueryStructure q = new QueryStructure();
        configure(q);

        List<Filter> fs = filters();

        for (int i = 0; i < fs.size(); i++)
        {
            String v = values.get(i);

            if (v.isEmpty()) continue;

            Filter f = fs.get(i);

            q.addCondition(null, ClauseType.WHERE, "AND", f.exact()
                    ? new Statement(f.column(), "=", List.of(v))
                    : new Statement(f.column(), "LIKE", List.of(contains(v))));
        }

        if (!Main.DB.getQuery(q)) return null;

        List<T> result = new ArrayList<>();

        for (Map<String, String> row : q.resultTable)
        {
            result.add(fromRow(row));
        }

        return result;
    }

    // return the chosen item, or null when nothing matched / the user cancelled
    public T find(String heading)
    {
        System.out.println();
        System.out.println("=== " + heading + " ===");
        System.out.println("Leave a filter blank to skip it (all blank = everything). Type /cancel to stop.");

        List<Filter> fs = filters();
        List<String> values = new ArrayList<>();

        for (Filter f : fs)
        {
            values.add(Input.ask(f.label() + ": "));
        }

        List<T> found = query(values);

        if (found == null)
        {
            System.out.println("The search could not be completed. See the database message above.");
            return null;
        }

        if (found.isEmpty())
        {
            System.out.println("No " + title() + " found for: " + describe(fs, values));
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

    private T select(List<T> list)
    {
        int pages = (list.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        int page = 0;

        while (true)
        {
            int from = page * PAGE_SIZE;
            int to = Math.min(from + PAGE_SIZE, list.size());

            printTable(list, from, to);
            System.out.println("Page " + (page + 1) + " of " + pages + " (" + list.size() + " " + title() + ")");

            String in = Input.ask("Enter a row number to select, [N]ext page, [P]revious page, [0] cancel: ").toLowerCase();

            if (in.equals("n"))
            {
                if (page < pages - 1) page++;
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

                    if (row >= 1 && row <= list.size()) return list.get(row - 1);
                } catch (NumberFormatException e)
                {
                    // falls through to the message below
                }

                System.out.println("Invalid choice. Enter a row number from the list, N, P or 0.");
            }
        }
    }

    // Column widths are computed from the rows on screen (max 30).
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
        for (String s : h) head.add(s);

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

    // '%term%' with the LIKE wildcards escaped
    private String contains(String term)
    {
        return "%" + term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    private String describe(List<Filter> fs, List<String> values)
    {
        List<String> parts = new ArrayList<>();

        for (int i = 0; i < fs.size(); i++)
        {
            if (!values.get(i).isEmpty()) parts.add(fs.get(i).label() + " = " + values.get(i));
        }

        return parts.isEmpty() ? "(no filters)" : String.join(", ", parts);
    }
}