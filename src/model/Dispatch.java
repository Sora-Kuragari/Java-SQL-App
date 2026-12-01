package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Dispatch {

    // unit lengths
    public static final int MAX_DISPNO  = 12;
    public static final int MAX_PLATENO = 12;
    public static final int MAX_RUNREF  = 20;
    public static final int MAX_ORIGIN  = 100;
    public static final int MAX_DEST    = 100;

    public static final DateTimeFormatter DB_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter SHORT_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    public final String dispno;
    public final String plateno;
    public final String runref;
    public final LocalDateTime departs;
    public final String origin;
    public final String dest;
    public final LocalDateTime confat;

    public Dispatch(
            String dispno,
            String plateno,
            String runref,
            LocalDateTime departs,
            String origin,
            String dest,
            LocalDateTime confat)
    {
        this.dispno  = clean(dispno);
        this.plateno = clean(plateno);
        this.runref  = clean(runref);
        this.departs = departs;
        this.origin  = clean(origin);
        this.dest    = clean(dest);
        this.confat  = confat;
    }

    public LocalDate departureDate()
    {
        return departs != null ? departs.toLocalDate() : null;
    }

    public static Dispatch fromRow(Map<String, String> row)
    {
        return new Dispatch(
                row.get("dispno"),
                row.get("plateno"),
                row.get("runref"),
                parseDateTime(row.get("departs")),
                row.get("origin"),
                row.get("dest"),
                parseDateTime(row.get("confat")));
    }

    public Map<String, String> toRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("dispno", dispno);
        rec.put("plateno", plateno);
        rec.put("runref", runref);
        rec.put("departs", formatDateTime(departs));
        rec.put("origin", origin);
        rec.put("dest", dest);
        rec.put("confat", formatDateTime(confat));
        return rec;
    }

    // returns null when valid, shows an error message when there's an error.
    public String validate()
    {
        String err;
        if ((err = checkText("Dispatch reference", dispno, MAX_DISPNO)) != null) return err;
        if ((err = checkText("Plate number", plateno, MAX_PLATENO)) != null) return err;
        if ((err = checkText("Run reference", runref, MAX_RUNREF)) != null) return err;
        if (departs == null) return "Departure date and time is required.";
        if ((err = checkText("Origin", origin, MAX_ORIGIN)) != null) return err;
        if ((err = checkText("Destination", dest, MAX_DEST)) != null) return err;
        if (confat == null) return "Confirmation date and time is required.";
        return null;
    }

    public boolean sameValues(Dispatch o)
    {
        if (o == null) return false;
        return Objects.equals(dispno, o.dispno)
                && Objects.equals(plateno, o.plateno)
                && Objects.equals(runref, o.runref)
                && Objects.equals(departs, o.departs)
                && Objects.equals(origin, o.origin)
                && Objects.equals(dest, o.dest)
                && Objects.equals(confat, o.confat);
    }

    // Parses YYYY-MM-DD HH:MM:SS or YYYY-MM-DD HH:MM
    public static LocalDateTime parseDateTime(String raw)
    {
        if (raw == null || raw.isBlank())
        {
            throw new IllegalArgumentException("Date and time is required (YYYY-MM-DD HH:MM).");
        }
        String text = raw.trim().replace('T', ' ');
        try {
            return LocalDateTime.parse(text, DB_FORMAT);
        } catch (DateTimeParseException ignored)
        {
            try {
                return LocalDateTime.parse(text, SHORT_FORMAT);
            } catch (DateTimeParseException e)
            {
                throw new IllegalArgumentException(
                        "Invalid date/time format. Use YYYY-MM-DD HH:MM or YYYY-MM-DD HH:MM:SS.");
            }
        }
    }

    public static String formatDateTime(LocalDateTime dt)
    {
        return dt == null ? "" : dt.format(DB_FORMAT);
    }

    public static String checkText(String label, String value, int max)
    {
        if (value == null || value.isBlank())
        {
            return label + " is required.";
        }
        if (value.length() > max)
        {
            return label + " must be at most " + max + " characters.";
        }
        return null;
    }

    private static String clean(String s)
    {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}