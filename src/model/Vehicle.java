package model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class Vehicle {

    public enum VehClass {
        Private, ForHire
    }

    public enum UsePurp {
        Household, PersonalBusiness
    }

    // unit lengths
    public static final int MAX_PLATENO  = 12;
    public static final int MAX_MAKE     = 40;
    public static final int MAX_MODEL    = 60;
    public static final int MAX_OWNNAME  = 120;
    public static final int MAX_OWNPHONE = 20;
    public static final int MAX_OWNADDR  = 200;
    public static final int MAX_PARKADDR = 200;
    public static final int MAX_FLEETNO  = 12;
    public static final int MAX_DISPNUM  = 20;

    // common vehicle fields
    public final String plateno;
    public final String make;
    public final String model;
    public final VehClass vehclass;

    // owner fields (from owner table)
    public final int ownerid;       // 0 if not yet inserted
    public final String ownname;
    public final String ownphone;
    public final String ownaddr;

    // private subtype fields (null when ForHire)
    public final UsePurp usepurp;
    public final String parkaddr;

    // ForHire subtype fields (null when private)
    public final String fleetno;
    public final String dispnum;

    public Vehicle(
            String plateno,
            String make,
            String model,
            VehClass vehclass,
            int ownerid,
            String ownname,
            String ownphone,
            String ownaddr,
            UsePurp usepurp,
            String parkaddr,
            String fleetno,
            String dispnum)
    {
        this.plateno  = clean(plateno);
        this.make     = clean(make);
        this.model    = clean(model);
        this.vehclass = vehclass;
        this.ownerid  = ownerid;
        this.ownname  = clean(ownname);
        this.ownphone = clean(ownphone);
        this.ownaddr  = clean(ownaddr);
        this.usepurp  = usepurp;
        this.parkaddr = clean(parkaddr);
        this.fleetno  = clean(fleetno);
        this.dispnum  = clean(dispnum);
    }

    public boolean isPrivate()
    {
        return vehclass == VehClass.Private;
    }

    public boolean isForHire()
    {
        return vehclass == VehClass.ForHire;
    }

    public static Vehicle fromRow(Map<String, String> row)
    {
        VehClass vc = VehClass.valueOf(row.get("vehclass"));
        int oid = row.get("ownerid") != null ? Integer.parseInt(row.get("ownerid")) : 0;

        String rawPurp = row.get("usepurp");
        UsePurp purp = (rawPurp != null && !rawPurp.isBlank()) ? UsePurp.valueOf(rawPurp) : null;

        return new Vehicle(
                row.get("plateno"),
                row.get("make"),
                row.get("model"),
                vc,
                oid,
                row.get("ownname"),
                row.get("ownphone"),
                row.get("ownaddr"),
                purp,
                row.get("parkaddr"),
                row.get("fleetno"),
                row.get("dispnum"));
    }

    // columns for INSERT/UPDATE on 'vehicle'
    public Map<String, String> toVehicleRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("plateno", plateno);
        rec.put("make", make);
        rec.put("model", model);
        rec.put("vehclass", vehclass.name());
        rec.put("ownerid", String.valueOf(ownerid));
        return rec;
    }

    // columns for INSERT on 'privvehicle' or 'hirevehicle'
    public Map<String, String> toSubtypeRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("plateno", plateno);
        rec.put("vehclass", vehclass.name());

        if (isPrivate())
        {
            rec.put("usepurp", usepurp.name());
            rec.put("parkaddr", parkaddr);
        } else
        {
            rec.put("ownerid", String.valueOf(ownerid));
            rec.put("fleetno", fleetno);
            rec.put("dispnum", dispnum);
        }
        return rec;
    }

    // columns for INSERT/UPDATE on 'owner'
    public Map<String, String> toOwnerRecord()
    {
        Map<String, String> rec = new LinkedHashMap<>();
        rec.put("ownname", ownname);
        rec.put("ownphone", ownphone);
        rec.put("ownaddr", ownaddr);
        return rec;
    }

    // returns null when valid, shows an error message when there's an error.
    public String validate()
    {
        String err;
        if ((err = checkText("Plate number", plateno, MAX_PLATENO)) != null) return err;
        if ((err = checkText("Manufacturer", make, MAX_MAKE)) != null) return err;
        if ((err = checkText("Model", model, MAX_MODEL)) != null) return err;
        if (vehclass == null) return "Vehicle category is required.";

        if ((err = checkText("Owner name", ownname, MAX_OWNNAME)) != null) return err;
        if ((err = checkPhone("Owner phone", ownphone, MAX_OWNPHONE)) != null) return err;
        if ((err = checkText("Owner address", ownaddr, MAX_OWNADDR)) != null) return err;

        if (isPrivate())
        {
            if (usepurp == null) return "Personal-use purpose is required for Private vehicles.";
            if ((err = checkText("Overnight parking address", parkaddr, MAX_PARKADDR)) != null) return err;
            if (fleetno != null || dispnum != null)
            {
                return "Private vehicles cannot have a fleet reference or dispatch phone.";
            }
        } else if (isForHire())
        {
            if ((err = checkText("Fleet reference", fleetno, MAX_FLEETNO)) != null) return err;
            if ((err = checkPhone("Dispatch phone", dispnum, MAX_DISPNUM)) != null) return err;
            if (usepurp != null || parkaddr != null)
            {
                return "ForHire vehicles cannot have a personal-use purpose or parking address.";
            }
        }
        return null;
    }

    public boolean sameValues(Vehicle o)
    {
        if (o == null) return false;
        return ownerid == o.ownerid
                && Objects.equals(plateno, o.plateno)
                && Objects.equals(make, o.make)
                && Objects.equals(model, o.model)
                && vehclass == o.vehclass
                && Objects.equals(ownname, o.ownname)
                && Objects.equals(ownphone, o.ownphone)
                && Objects.equals(ownaddr, o.ownaddr)
                && usepurp == o.usepurp
                && Objects.equals(parkaddr, o.parkaddr)
                && Objects.equals(fleetno, o.fleetno)
                && Objects.equals(dispnum, o.dispnum);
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

    public static String checkPhone(String label, String value, int max)
    {
        String err = checkText(label, value, max);
        if (err != null) return err;

        if (!value.matches("[0-9+\\-() ]+"))
        {
            return label + " may only contain digits, spaces, +, -, and parentheses.";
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