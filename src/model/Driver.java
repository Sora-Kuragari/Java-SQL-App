package model;

import java.util.Map;

import main.Main;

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

}
