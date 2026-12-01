package model;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import main.Main;
import main.RecordSearch;
import model.QueryStructure.JoinType;

public class Citation {

    public static enum violation {
        Obstruction,
        IllegalParking,
        SignDisregard
    }

    public static enum status {
        Pending,
        Paid,
        Voided
    }

    public static enum payment {
        Cash,
        Electronic
    }

    public static Scanner sc = new Scanner(System.in);



    public String citno;                // Citation Number
    public String licno;                // License Number
    public String plateno;              // Plate Number
    public String incno;                // Involvement Number?
    public String issuedat;             // Issue Date
    public violation violtype;          // Violation Type
    public float fineamt;              // Fine Amount
    public status citstat;              // Citation Status
    public String paidat;               // Paid At
    public payment paymeth;             // Payment Choice
    public String receipt;              // Receipt

    public Citation()
    {
        
    }

    public Citation(Map<String, String> data)
    {
        this.incno = data.get("incno");
        this.citno = data.get("citno");
        this.licno = data.get("licno");
        this.plateno = data.get("plateno");
        this.issuedat = data.get("issuedat");
        this.violtype = violation.valueOf(data.get("violtype"));
        this.fineamt = Float.parseFloat(data.get("fineamt"));
        this.citstat = status.valueOf(data.get("citstat"));
        this.paidat = data.get("paidat");

        if (data.get("paymeth") == null)
        {
            this.paymeth = null;
        } else
        {
            this.paymeth = payment.valueOf(data.get("paymeth"));
        }

        this.receipt = data.get("receipt");
    }

    public void loop(Map<String, String> data)
    {
        for (Map.Entry<String, String> a : data.entrySet())
        {
            System.out.println(a.getKey() + " | " + a.getValue());
        }
    }

    public Citation(String licno, String plateno, String issuedat, violation violtype, float fineamt, status citstat)
    {
        this.citno = generateID(citno, "Citation");
        this.licno = licno;
        this.plateno = plateno;
        
    }

    public Citation(String licno, String plateno, String incno, String issuedat, violation violtype, float fineamt, status citstat, String paidat, payment paymeth, String receipt)
    {

        this.citno = generateID(citno, "Citation");
        this.licno = licno;
        this.plateno = plateno;
        this.issuedat = issuedat;
        this.violtype = violtype;
        this.fineamt = fineamt;
        this.citstat = citstat;
        this.paidat = paidat;
        this.paymeth = paymeth;
        this.receipt = receipt;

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

    public static RecordSearch<Map<String, String>> searchList = new RecordSearch<>()
    {

        protected String title()
        {
            return "Citations";
        }

        protected List<Filter> filters()
        {
            return List.of(
                new Filter("Citation Number (the complete number)", "c.citno", true),
                new Filter("License Number (the complete number)", "c.licno", true),
                new Filter("Driver Name", "d.fullname", false),
                new Filter("Plate Number (the complete number)", "c.plateno", true),
                Filter.from("Issuance Date (After)", "c.issuedat"),
                Filter.until("Issuance Date (Before)", "c.issuedat"),
                Filter.choice("Violation Type", "c.violtype", names(Citation.violation.values())),
                Filter.choice("Citation Status", "c.citstat", names(Citation.status.values()))
            );
        }

        protected void configure(QueryStructure q)
        {
            q.addSelect("c.*");
            q.addSelect("d.fullname");
            
            q.addTable("citations", "c", JoinType.JOIN);
            q.addTable("drivers", "d", JoinType.JOIN);

            q.addCondition("drivers", QueryStructure.ClauseType.ON, "AND", new QueryStructure.Statement("c.licno", "=", List.of("d.licno")));
            q.addOrder("c.issuedat", "DESC");
            q.addOrder("c.citno", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "Citation Number", "License Numbers", "Plate Number", "Full name", "Issuance Date", "Violation", "Status"};
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] { cell(r,"citno"), cell(r,"licno"), cell(r,"plateno"), cell(r,"fullname"), cell(r,"issuedat"), cell(r,"violtype"),  cell(r,"citstat") };
        }

        protected boolean oneFilterOnly()
        {
            return false;
        }
    };

    public static RecordSearch<Driver> driverSearch = new RecordSearch<>()
    {

        // Used in messages such as "3 drivers found" and "No drivers found for: ..."
        protected String title()
        {
            return "drivers";
        }

        // Filter(prompt shown to the user, column in the query, exact match?)
        // true  = column = value (the complete value)
        // false = column LIKE '%value%' (any part of the value)
        // The ORDER of this list is the order of the values passed to driverSearch.query(...)
        protected List<Filter> filters()
        {
            return List.of(
                new Filter("License number (the complete number)", "d.licno", true),
                new Filter("Name (any part of the full name)", "d.fullname", false),
                Filter.from("Birth Date (After)", "d.birthdt"),
                Filter.until("Birth Date (Before)", "d.birthdt"),
                new Filter("Phone (any part of the number)", "d.phone", false),
                new Filter("Address (any part of the address)", "d.address", false)
            );
        }

        // The fixed part of the query: table, columns and ordering.
        // RecordSearch adds the WHERE conditions itself, only for the filters the user filled in.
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

        // Converts one result row (column label -> value) into the object the search returns
        protected Driver fromRow(Map<String, String> row)
        {
            return Driver.fromRow(row);
        }

        // Column titles of the result table. cells() below must have the same number of entries, in the same order.
        protected String[] headers()
        {
            return new String[] { "License", "Full name", "Birth date", "Phone", "Address" };
        }

        // The values of one table row for this driver
        protected String[] cells(Driver d)
        {
            return new String[] { d.licno, d.fullname, d.birthdt.toString(), d.phone, d.address };
        }
        // Spec says license number OR name OR phone: one filter is enough
        protected boolean oneFilterOnly()
        {
            return false;
        }
    };

    public static RecordSearch<Map<String, String>> incidentSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "incidents";
        }

        protected List<Filter> filters()
        {
            return List.of(
                new Filter("Incident Number (the complete number)", "i.incno", true),
                Filter.from("Occurrence Date (Start)", "i.occurat"),
                Filter.until("Occurrence Date (End)", "i.occurat"),
                new Filter("Barangay Code (the complete number)", "i.brgycode", true),
                new Filter("Location (any part of the location)", "i.location", false),
                Filter.choice("Incident Type", "i.inctype", "Collision", "PropertyDamage", "SingleVehicle"),
                Filter.choice("Incident Status", "i.incstat", "Open", "Closed")
            );
        }

        protected void configure(QueryStructure q)
        {
            q.addSelect("i.*");
            
            q.addTable("incidents", "i", JoinType.JOIN);

            q.addOrder("i.occurat", "ASC");
            q.addOrder("i.incno", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "Incident Number", "Occurrence Date", "Barangay Code", "Location", "Incident Type", "Incident Status"};
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] { cell(r,"incno"), cell(r,"occurat"), cell(r,"brgycode"), cell(r,"location"), cell(r,"inctype"), cell(r,"incstat") };
        }

        protected boolean oneFilterOnly()
        {
            return false;
        }
    };

    public static RecordSearch<Map<String, String>> vehicleSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "vehicle";
        }

        protected List<Filter> filters()
        {
            return List.of(
                new Filter("Plate Number (the complete number)", "v.plateno", true),
                new Filter("Make", "v.make", false),
                new Filter("Model", "v.model", false),
                Filter.choice("Vehicle Class", "v.vehclass", "ForHire", "Private"),
                new Filter("Owner (any part of the full name)", "o.ownname", false)
            );
        }

        protected void configure(QueryStructure q)
        {
            q.addSelect("v.*");
            q.addSelect("o.ownname");
            
            q.addTable("vehicle", "v", JoinType.JOIN);
            q.addTable("owner", "o", JoinType.JOIN);

            q.addCondition("owner", QueryStructure.ClauseType.ON, "AND", new QueryStructure.Statement("v.ownerid", "=", List.of("o.ownerid")));

            q.addOrder("v.plateno", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "Plate Number", "Make", "Model", "Vehicle Class", "Owner"};
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] { cell(r,"plateno"), cell(r,"make"), cell(r,"model"), cell(r,"vehclass"), cell(r,"ownname") };
        }

        protected boolean oneFilterOnly()
        {
            return false;
        }
    };

    public static RecordSearch<Map<String, String>> involvementSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "involvement";
        }

        protected List<Filter> filters()
        {
            return List.of(
                // new Filter("Incident Number (the complete number)", "i.plateno", true),
                new Filter("Plate Number (the complete number)", "i.plateno", true),
                new Filter("License Number (the complete number)", "i.licno", true)
            );
        }

        protected void configure(QueryStructure q)
        {
            q.addSelect("i.*");
            
            q.addTable("involvement", "i", JoinType.JOIN);

            q.addOrder("i.incno", "ASC");
            q.addOrder("i.plateno", "ASC");
            q.addOrder("i.licno", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "Incident Number", "Plate Number", "License Number", "Role", "Remarks", "Dispatch Number"};
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] { cell(r,"incno"), cell(r,"plateno"), cell(r,"licno"), cell(r,"role"), cell(r,"remarks"), cell(r,"dispno") };
        }

        protected boolean oneFilterOnly()
        {
            return false;
        }
    };


    public static RecordSearch<Map<String, String>> reportSearch = new RecordSearch<>()
    {

        protected String title()
        {
            return "reports";
        }

        protected List<Filter> filters()
        {
            return List.of(
                Filter.from("Occurrence Date (Start)", "i.occurat"),
                Filter.until("Occurrence Date (End)", "i.occurat"),
                Filter.choice("Vehicle Class", "v.vehclass", "ForHire", "Private"),
                Filter.choice("Violation Type", "c.violtype", "Obstruction", "IllegalParking", "SignDisregard"),
                Filter.choice("Payment Method", "c.paymeth", "Cash", "Electronic"),
                new Filter("Minimum collection(the complete number)", "i.licno", false)
            );
        }

        protected void configure(QueryStructure q)
        {
            q.addSelect("i.occurat");
            q.addSelect("v.vehclass");
            
            q.addTable("involvement", "i", JoinType.JOIN);

            q.addOrder("i.incno", "ASC");
            q.addOrder("i.plateno", "ASC");
            q.addOrder("i.licno", "ASC");
        }

        protected Map<String, String> fromRow(Map<String, String> row)
        {
            return row;
        }

        protected String[] headers()
        {
            return new String[] { "Incident Number", "Plate Number", "License Number", "Role", "Remarks", "Dispatch Number"};
        }

        protected String[] cells(Map<String, String> r)
        {
            return new String[] { cell(r,"incno"), cell(r,"plateno"), cell(r,"licno"), cell(r,"role"), cell(r,"remarks"), cell(r,"dispno") };
        }

        protected boolean oneFilterOnly()
        {
            return false;
        }

        protected boolean inputRequired()
        {
            return true;
        }
    };


}
