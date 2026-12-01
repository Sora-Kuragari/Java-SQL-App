package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One row of the incidents table (plus barangay name when loaded via JOIN barangay).
 */
public class Incident {

    public enum IncStat {
        Open, Closed
    }

    // Column sizes from the revised incidents table
    public static final int MAX_INCNO    = 12;
    public static final int MAX_BRGYCODE = 8;
    public static final int MAX_LOCATION = 200;
    public static final int MAX_INCTYPE  = 20;
    public static final int MAX_SUMMARY  = 500;

    // Catches and rejects impossible dates like 2025-02-30
    public static final DateTimeFormatter DB_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter SHORT_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    public final String incno;
    public final LocalDateTime occurat;
    public final String brgycode;
    public final String brgyname;     
    public final String location;
    public final String inctype;      // FK to inctype(name)
    public final String summary;
    public final IncStat incstat;

    public Incident(
            String incno,
            LocalDateTime occurat,
            String brgycode,
            String brgyname,
            String location,
            String inctype,
            String summary,
            IncStat incstat)
    {
        this.incno    = clean(incno);
        this.occurat  = occurat;
        this.brgycode = clean(brgycode);
        this.brgyname = clean(brgyname);
        this.location = clean(location);
        this.inctype  = clean(inctype);
        this.summary  = clean(summary);
        this.incstat  = incstat;
    }

    public boolean isOpen()
    {
        return incstat == IncStat.Open;
    }

    public boolean isClosed()
    {
        return incstat == IncStat.Closed;
    }

    // Builds an Incident from one row returned by DatabaseService.getQuery
    public static Incident fromRow(Map<String, String> row)
    {
        return new Incident(
                row.get("incno"),
                parseDateTime(row.get("occurat")),
                row.get("brgycode"),
                row.get("brgyname"),
                row.get("location"),
                row.get("inctype"),
                row.get("summary"),
                IncStat.valueOf(row.get("incstat")));
    }

    // Column -> value pairs for INSERT into incidents
    public Map<String, String> toRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("incno", incno);
        rec.put("occurat", formatDateTime(occurat));
        rec.put("brgycode", brgycode);
        rec.put("location", location);
        rec.put("inctype", inctype);
        rec.put("summary", summary);
        rec.put("incstat", incstat.name());
        return rec;
    }

    // Compares all persisted columns of incidents
    public boolean sameValues(Incident o)
    {
        if (o == null) return false;
        return Objects.equals(incno, o.incno)
                && Objects.equals(occurat, o.occurat)
                && Objects.equals(brgycode, o.brgycode)
                && Objects.equals(location, o.location)
                && Objects.equals(inctype, o.inctype)
                && Objects.equals(summary, o.summary)
                && incstat == o.incstat;
    }

    // Full save-time validation. Returns a field-specific error message, or null if valid
    public String validate()
    {
        String err;
        if ((err = checkText("Incident Reference", incno, MAX_INCNO)) != null) return err;
        if (occurat == null) return "Invalid [Occurrence Date & Time]: Occurrence date and time is required.";
        if ((err = checkText("Barangay", brgycode, MAX_BRGYCODE)) != null) return err;
        if ((err = checkText("Specific Location", location, MAX_LOCATION)) != null) return err;
        if ((err = checkText("Incident Category", inctype, MAX_INCTYPE)) != null) return err;
        if ((err = checkText("Factual Summary", summary, MAX_SUMMARY)) != null) return err;
        if (incstat == null) return "Invalid [Review Status]: Review status is required.";
        return null;
    }

    public static String checkText(String fieldLabel, String value, int max)
    {
        if (value == null || value.isBlank())
        {
            return "Invalid [" + fieldLabel + "]: This field is required and cannot be blank.";
        }
        if (value.trim().length() > max)
        {
            return "Invalid [" + fieldLabel + "]: Must be at most " + max + " characters.";
        }
        return null;
    }

    public static LocalDateTime parseDateTime(String raw)
    {
        if (raw == null || raw.isBlank())
        {
            throw new IllegalArgumentException(
                    "Invalid [Occurrence Date & Time]: Required (use YYYY-MM-DD HH:MM or YYYY-MM-DD HH:MM:SS).");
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
                        "Invalid [Occurrence Date & Time]: Enter a real date and 24-hour time as YYYY-MM-DD HH:MM (e.g., 2025-06-15 14:30).");
            }
        }
    }

    public static String formatDateTime(LocalDateTime dt)
    {
        return dt == null ? "" : dt.format(DB_FORMAT);
    }

    private static String clean(String s)
    {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}