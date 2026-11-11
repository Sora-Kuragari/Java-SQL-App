package model;

import java.time.LocalDateTime;

public class Citation extends Master {

    public static enum violation {
        Obstruction,
        IllegalParking,
        SignDisregard
    }

    public static enum citation {
        Pending,
        Paid,
        Voided
    }

    public static enum payment {
        Cash,
        Electronic
    }

    public String citno;                // Citation Number
    public String licno;                // License Number
    public String plateno;              // Plate Number
    public String incno;                // Involvement Number?
    public LocalDateTime issuedat;      // Issue Date
    public violation violtype;          // Violation Type
    public float fineamt;               // Fine Amount
    public citation citstat;            // Citation Status
    public LocalDateTime paidat;        // Paid At
    public payment paymeth;             // Payment Choice
    public String receipt;              // Receipt


    public Citation(String licno, String plateno, String incno, LocalDateTime issuedat, violation violtype, float fineamt, citation citstat, LocalDateTime paidat, payment paymeth, String receipt)
    {
        super(10);

        this.citno = super.generateID(citno, "Citation");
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


}
