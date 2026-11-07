package testing;

import model.QueryStructure;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class QueryTestData {

    // TEST CASE 1
    // Display incidents and their involved vehicles and drivers.
    public static QueryStructure testCase1() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "i.incno",
            "i.occurat",
            "i.brgyname",
            "i.inctype",
            "v.plateno",
            "v.make",
            "v.model",
            "d.fullname"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("incidents", "i", null),
            new QueryStructure.Table("involvement", "iv", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("vehicles", "v", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("drivers", "d", QueryStructure.JoinType.LEFTJOIN)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // Incidents -> Involvement
            new QueryStructure.Condition(
                "involvement",
                QueryStructure.ClauseType.ON,
                null,
                "i.incno = iv.incno"
            ),

            // Involvement -> Vehicles
            new QueryStructure.Condition(
                "vehicles",
                QueryStructure.ClauseType.ON,
                null,
                "iv.plateno = v.plateno"
            ),

            // Involvement -> Drivers
            new QueryStructure.Condition(
                "drivers",
                QueryStructure.ClauseType.ON,
                null,
                "iv.licno = d.licno"
            ),

            // WHERE
            new QueryStructure.Condition(
                "incidents",
                QueryStructure.ClauseType.WHERE,
                null,
                "i.incstat = 'Open'"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>();

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("i.occurat", "DESC"),
            new QueryStructure.Order("i.incno", "ASC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }


    // TEST CASE 2
    // Display citations, drivers, vehicles, and related incidents.
    public static QueryStructure testCase2() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "c.citno",
            "c.issuedat",
            "c.violtype",
            "c.fineamt",
            "c.citstat",
            "d.fullname",
            "v.plateno",
            "v.make",
            "v.model",
            "i.incno",
            "i.brgyname"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("citations", "c", null),
            new QueryStructure.Table("drivers", "d", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("vehicles", "v", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("incidents", "i", QueryStructure.JoinType.LEFTJOIN)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // Citations -> Drivers
            new QueryStructure.Condition(
                "drivers",
                QueryStructure.ClauseType.ON,
                null,
                "c.licno = d.licno"
            ),

            // Citations -> Vehicles
            new QueryStructure.Condition(
                "vehicles",
                QueryStructure.ClauseType.ON,
                null,
                "c.plateno = v.plateno"
            ),

            // Citations -> Incidents
            new QueryStructure.Condition(
                "incidents",
                QueryStructure.ClauseType.ON,
                null,
                "c.incno = i.incno"
            ),

            // WHERE
            new QueryStructure.Condition(
                "citations",
                QueryStructure.ClauseType.WHERE,
                null,
                "c.citstat = 'Pending'"
            ),

            new QueryStructure.Condition(
                "citations",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "c.fineamt >= 1000"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>();

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("c.issuedat", "DESC"),
            new QueryStructure.Order("c.fineamt", "DESC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }


    // TEST CASE 3
    // Display vehicle dispatch records and their corresponding vehicles.
    public static QueryStructure testCase3() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "ds.dispno",
            "ds.runref",
            "ds.departs",
            "ds.origin",
            "ds.dest",
            "ds.confat",
            "v.plateno",
            "v.make",
            "v.model",
            "v.vehclass"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("dispatches", "ds", null),
            new QueryStructure.Table("vehicles", "v", QueryStructure.JoinType.JOIN)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // Dispatches -> Vehicles
            new QueryStructure.Condition(
                "vehicles",
                QueryStructure.ClauseType.ON,
                null,
                "ds.plateno = v.plateno"
            ),

            // WHERE
            new QueryStructure.Condition(
                "dispatches",
                QueryStructure.ClauseType.WHERE,
                null,
                "ds.departs >= '2026-01-01'"
            ),

            new QueryStructure.Condition(
                "dispatches",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "v.vehclass = 'ForHire'"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>();

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("ds.departs", "DESC"),
            new QueryStructure.Order("ds.dispno", "ASC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }


    // TEST CASE 4
    // Count the number of incidents per barangay and incident type.
    public static QueryStructure testCase4() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "i.brgycode",
            "i.brgyname",
            "i.inctype",
            "COUNT(i.incno) AS IncidentCount"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("incidents", "i", null)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // WHERE
            new QueryStructure.Condition(
                "incidents",
                QueryStructure.ClauseType.WHERE,
                null,
                "i.occurat >= '2025-01-01'"
            ),

            // HAVING
            new QueryStructure.Condition(
                "incidents",
                QueryStructure.ClauseType.HAVING,
                null,
                "COUNT(i.incno) > 1"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>(List.of(
            "i.brgycode",
            "i.brgyname",
            "i.inctype"
        ));

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("IncidentCount", "DESC"),
            new QueryStructure.Order("i.brgyname", "ASC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }


    // TEST CASE 5
    // Display all vehicles and their dispatch records, including vehicles
    // that have not been assigned to any dispatch.
    public static QueryStructure testCase5() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "v.plateno",
            "v.make",
            "v.model",
            "v.vehclass",
            "v.ownname",
            "ds.dispno",
            "ds.runref",
            "ds.departs",
            "ds.dest"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("vehicles", "v", null),
            new QueryStructure.Table("dispatches", "ds", QueryStructure.JoinType.LEFTJOIN)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // Vehicles -> Dispatches
            new QueryStructure.Condition(
                "dispatches",
                QueryStructure.ClauseType.ON,
                null,
                "v.plateno = ds.plateno"
            ),

            // WHERE
            new QueryStructure.Condition(
                "vehicles",
                QueryStructure.ClauseType.WHERE,
                null,
                "v.vehclass = 'ForHire'"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>();

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("v.plateno", "ASC"),
            new QueryStructure.Order("ds.departs", "DESC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }

}
