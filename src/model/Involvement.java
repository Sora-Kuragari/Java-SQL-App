package model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One row of the involvement table.
 * Composite primary key: (incno, plateno)
 */
public class Involvement {

    // Column sizes from the revised involvement table
    public static final int MAX_INCNO   = 12;
    public static final int MAX_PLATENO = 12;
    public static final int MAX_LICNO   = 20;
    public static final int MAX_ROLE    = 20;
    public static final int MAX_REMARKS = 255;
    public static final int MAX_DISPNO  = 12;

    public final String incno;
    public final String plateno;
    public final String licno;     // nullable (unattended or unidentified driver)
    public final String role;      // FK to invrole(name): Moving, Parked, Other
    public final String remarks;   // nullable
    public final String dispno;    // nullable 

    public Involvement(
            String incno,
            String plateno,
            String licno,
            String role,
            String remarks,
            String dispno)
    {
        this.incno   = clean(incno);
        this.plateno = clean(plateno);
        this.licno   = clean(licno);
        this.role    = clean(role);
        this.remarks = clean(remarks);
        this.dispno  = clean(dispno);
    }

    public static Involvement fromRow(Map<String, String> row)
    {
        return new Involvement(
                row.get("incno"),
                row.get("plateno"),
                row.get("licno"),
                row.get("role"),
                row.get("remarks"),
                row.get("dispno"));
    }

    // Column -> value pairs for INSERT into involvement, null optional fields stay SQL NULL
    public Map<String, String> toRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("incno", incno);
        rec.put("plateno", plateno);
        rec.put("licno", licno);
        rec.put("role", role);
        rec.put("remarks", remarks);
        rec.put("dispno", dispno);
        return rec;
    }

    public boolean sameValues(Involvement o)
    {
        if (o == null) return false;
        return Objects.equals(incno, o.incno)
                && Objects.equals(plateno, o.plateno)
                && Objects.equals(licno, o.licno)
                && Objects.equals(role, o.role)
                && Objects.equals(remarks, o.remarks)
                && Objects.equals(dispno, o.dispno);
    }

    /**
     * Full save-time validation
     * @param vehicleIsPrivate true when the involved vehicle is registered as Private
     * @return field-specific error message, or null when valid
     */
    public String validate(boolean vehicleIsPrivate)
    {
        String err;
        if ((err = checkRequired("Incident Reference", incno, MAX_INCNO)) != null) return err;
        if ((err = checkRequired("Vehicle Plate Number", plateno, MAX_PLATENO)) != null) return err;
        if ((err = checkOptional("Driver License Number", licno, MAX_LICNO)) != null) return err;
        if ((err = checkRequired("Participation Role", role, MAX_ROLE)) != null) return err;
        if ((err = checkOptional("Observations", remarks, MAX_REMARKS)) != null) return err;
        if ((err = checkOptional("Verified Dispatch Reference", dispno, MAX_DISPNO)) != null) return err;

        if (vehicleIsPrivate && dispno != null)
        {
            return "Invalid [Verified Dispatch Reference]: Private vehicles cannot have a verified dispatch reference.";
        }
        return null;
    }

    public static String checkRequired(String fieldLabel, String value, int max)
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

    public static String checkOptional(String fieldLabel, String value, int max)
    {
        if (value == null || value.isBlank())
        {
            return null;
        }
        if (value.trim().length() > max)
        {
            return "Invalid [" + fieldLabel + "]: Must be at most " + max + " characters.";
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