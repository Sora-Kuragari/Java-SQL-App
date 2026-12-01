package model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import main.Main;
import main.RecordSearch;
import model.QueryStructure.JoinType;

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
    public String birthdt;       // Birth Date
    public String phone;            // Telephone Number
    public String address;          // Address

    public Driver(Map<String, String> data)
    {
        this.licno = data.get("licno");
        this.fullname = data.get("fullname");
        this.birthdt = data.get("birthdt");
        this.phone = data.get("phone");
        this.address = data.get("address");
    }

    public Driver(String licno, String fullname, String birthdt, String phone, String address)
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
            row.get("birthdt"),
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

    public static String generateID(String id, String table)
    {
        String newString = "";

        QueryStructure query = new QueryStructure();

        query.addSelect(id);
        query.addTable(table, "", null);
        query.addOrder(id, "DESC");

        if (Main.DB.getQuery(query))
        {
            for (Map<String, String> data : query.resultTable)
            {
                for (String value : data.values())
                {
                    char[] charArray = value.toCharArray();

                    for (int i = charArray.length - 1; i > 0; i--)
                    {
                        if (charArray[i] == '9')
                        {
                            charArray[i] = '0';
                        } else
                        {
                            charArray[i] = (char) (charArray[i] + 1);
                            break;
                        }
                    }

                    newString = new String(charArray);

                    break;
                }
                break;
            }
        }

        return newString;

    }

    public RecordSearch<Driver> driverSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "drivers";
        }

        protected List<Filter> filters()
        {
            return List.of(
                    new Filter("License number (the complete number)", "d.licno", true),
                    new Filter("Name (any part of the full name)", "d.fullname", false),
                    new Filter("Phone (any part of the number)", "d.phone", false));
        }

        protected void configure(QueryStructure q)
        {
            q.addTable("drivers", "d", JoinType.JOIN);

            q.addSelect("d.licno");
            q.addSelect("d.fullname");
            q.addSelect("d.birthdt");
            q.addSelect("d.phone");
            q.addSelect("d.address");

            q.addOrder("d.fullname", "ASC");
            q.addOrder("d.licno", "ASC");
        }

        protected Driver fromRow(Map<String, String> row)
        {
            return Driver.fromRow(row);
        }

        protected String[] headers()
        {
            return new String[] { "License", "Full name", "Birth date", "Phone", "Address" };
        }

        protected String[] cells(Driver d)
        {
            return new String[] { d.licno, d.fullname, d.birthdt.toString(), d.phone, d.address };
        }
        protected boolean oneFilterOnly()
        {
            return true;
        }
    };

}
