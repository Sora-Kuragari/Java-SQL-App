package model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One row of the drivers table.
 * licno is typed in by staff (it is the real license number), so unlike Citation
 * nothing is generated here.
 */
public class Driver {

    // Column sizes of the drivers table
    public static final int MAX_LICNO = 20;
    public static final int MAX_FULLNAME = 120;
    public static final int MAX_PHONE = 20;
    public static final int MAX_ADDRESS = 200;

    // DATETIME values in this database are Philippine local time
    public static final ZoneId OFFICE_ZONE = ZoneId.of("Asia/Manila");

    // Strict: rejects 2025-02-30, 2025-2-3, etc.
    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    public final String licno;      // License Number (primary key, never changed)
    public String fullname;         // Full Name
    public LocalDate birthdt;       // Birth Date
    public String phone;            // Telephone Number
    public String address;          // Address

    public Driver(String licno, String fullname, LocalDate birthdt, String phone, String address)
    {
        this.licno = licno;
        this.fullname = fullname;
        this.birthdt = birthdt;
        this.phone = phone;
        this.address = address;
    }

    /** Builds a Driver from one row returned by DatabaseService.getQuery (column label -> value). */
    public static Driver fromRow(Map<String, String> row)
    {
        return new Driver(
            row.get("licno"),
            row.get("fullname"),
            LocalDate.parse(row.get("birthdt")),
            row.get("phone"),
            row.get("address"));
    }

    /** Column -> value pairs for DatabaseService.addRecord. */
    public Map<String, String> toRecord()
    {
        Map<String, String> record = new LinkedHashMap<>();

        record.put("licno", licno);
        record.put("fullname", fullname);
        record.put("birthdt", birthdt.toString());
        record.put("phone", phone);
        record.put("address", address);

        return record;
    }

    public boolean sameValues(Driver other)
    {
        return other != null
            && Objects.equals(licno, other.licno)
            && Objects.equals(fullname, other.fullname)
            && Objects.equals(birthdt, other.birthdt)
            && Objects.equals(phone, other.phone)
            && Objects.equals(address, other.address);
    }

    /* VALIDATION */

    public static LocalDate today()
    {
        return LocalDate.now(OFFICE_ZONE);
    }

    /** @return an error message, or null when the text is acceptable */
    public static String checkText(String label, String value, int max)
    {
        if (value == null || value.trim().isEmpty())
        {
            return label + " is required.";
        }

        if (value.trim().length() > max)
        {
            return label + " is too long (maximum " + max + " characters).";
        }

        return null;
    }

    /** Strict YYYY-MM-DD parsing. */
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

    /** Birth date: a real date that is not in the future. */
    public static LocalDate parseBirthdate(String raw)
    {
        LocalDate date = parseDate(raw);

        if (date.isAfter(today()))
        {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }

        return date;
    }   

    public static String checkPhone(String value)
    {
    String error = checkText("Phone", value, MAX_PHONE);
    if (error != null)
    {
        return error;
    }

    if (!value.trim().matches("[0-9+\\-() ]*[0-9][0-9+\\-() ]*"))
    {
        return "Phone may only contain digits, spaces and + - ( ), and needs at least one digit.";
    }
    return null;
    }

    /** Full check of every field. Run it again right before saving. @return first error, or null */
    public String validate()
    {
        String error;

        if ((error = checkText("License number", licno, MAX_LICNO)) != null)
        {
            return error;
        }
        if ((error = checkText("Full name", fullname, MAX_FULLNAME)) != null)
        {
            return error;
        }
        if ((error = checkPhone(phone)) != null)
        {
            return error;
        }
        if ((error = checkText("Address", address, MAX_ADDRESS)) != null)
        {
            return error;
        }

        if (birthdt == null)
        {
            return "Birth date is required.";
        }

        if (birthdt.isAfter(today()))
        {
            return "Birth date cannot be in the future.";
        }

        return null;
    }

}
