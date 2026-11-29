package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import main.Main;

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

    public static Map<violation, Double> fine = Map.of(
        violation.Obstruction, 500.0,
        violation.IllegalParking, 700.0,
        violation.SignDisregard, 1000.0
    );

    public static Scanner sc = new Scanner(System.in);



    public String citno;                // Citation Number
    public String licno;                // License Number
    public String plateno;              // Plate Number
    public String incno;                // Involvement Number?
    public LocalDateTime issuedat;      // Issue Date
    public violation violtype;          // Violation Type
    public double fineamt;               // Fine Amount
    public status citstat;            // Citation Status
    public LocalDateTime paidat;        // Paid At
    public payment paymeth;             // Payment Choice
    public String receipt;              // Receipt

    public Citation()
    {
        
    }

    public Citation(String licno, String plateno, LocalDateTime issuedat, violation violtype, float fineamt, status citstat)
    {
        this.citno = generateID(citno, "Citation");
        this.licno = licno;
        this.plateno = plateno;
        
    }

    public Citation(String licno, String plateno, String incno, LocalDateTime issuedat, violation violtype, float fineamt, status citstat, LocalDateTime paidat, payment paymeth, String receipt)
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

    public static boolean createCitation()
    {
        /*
        NN: citno, licno, plateno, issuedat, violtype, fineamt, citstat (have default)
        UQ: receipt
        */

        String input;

        Citation citation = new Citation();

        citation.citno = citation.generateID(citation.citno, "Citation");

        System.out.print("License number: ");
        input = sc.nextLine();

        // Licno Validation
        while (true)
        {
            QueryStructure cond = new QueryStructure();

            cond.addSelect("licno");
            cond.addTable("drivers", "", null);
            cond.addCondition("drivers", QueryStructure.ClauseType.WHERE, null, new QueryStructure.Statement("licno", "=", List.of(input)));

            Main.DB.getQuery(cond);

            if (cond.resultTable.isEmpty())
            {
                return false;
            }

            for (Map<String, String> row : cond.resultTable)
            {
                citation.licno = row.get("licno");
                if (citation.licno == null)
                {
                    return false;
                }
                break;
            }

            break;
        }

        System.out.print("Plate number: ");
        input = sc.nextLine();

        // Plateno Validation
        while (true)
        {
            QueryStructure cond = new QueryStructure();

            cond.addSelect("plateno");
            cond.addTable("vehicles", "", null);
            cond.addCondition("vehicles", QueryStructure.ClauseType.WHERE, null, new QueryStructure.Statement("plateno", "=", List.of(input)));

            Main.DB.getQuery(cond);

            if (cond.resultTable.isEmpty())
            {
                return false;
            }

            for (Map<String, String> row : cond.resultTable)
            {
                citation.licno = row.get("plateno");
                if (citation.licno == null)
                {
                    return false;
                }
                break;
            }

            break;
        }

        // Violation Type and Fine Amount
        System.out.print("Violation (Obstruction, IllegalParking, SignDisregard): ");
        input = sc.nextLine();

        for (Citation.violation vio : Citation.violation.values())
        {
            if (input.equalsIgnoreCase(vio.name()))
            {
                citation.violtype = vio;
                break;
            }
        }

        if (citation.violtype == null)
        {
            return false;
        }

        citation.fineamt = Citation.fine.get(citation.violtype);


        System.out.print("Plate number (leave blank if none): ");
        input = sc.nextLine();

        // Incno Validation
        if (input.isBlank())
        {
            while (true)
            {
                QueryStructure cond = new QueryStructure();

                cond.addSelect("incno");
                cond.addTable("vehicles", "", null);
                cond.addCondition("vehicles", QueryStructure.ClauseType.WHERE, null, new QueryStructure.Statement("incno", "=", List.of(input)));

                Main.DB.getQuery(cond);

                if (cond.resultTable.isEmpty())
                {
                    return false;
                }

                for (Map<String, String> row : cond.resultTable)
                {
                    citation.licno = row.get("incno");
                    if (citation.licno == null)
                    {
                        return false;
                    }
                    break;
                }

                break;
            }
        }

        // citstat
        citation.citstat = Citation.status.Pending;

        // issuedat
        citation.issuedat = LocalDateTime.now();

        return true;

    }

    public String generateID(String id, String table)
    {
        String newString = "";

        QueryStructure query = new QueryStructure();

        query.addTable(table, "", null);

        query.addOrder(id, "DESC");

        if (Main.DB.getQuery(query))
        {
            for (Map<String, String> data : query.resultTable)
            {
                for (String value : data.values())
                {
                    System.out.println(value + " | ");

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

                    System.out.println(newString);

                    break;
                }
                break;
            }
        }

        return newString;

    }


}
