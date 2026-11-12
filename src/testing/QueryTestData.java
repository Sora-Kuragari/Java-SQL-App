
package testing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import model.QueryStructure;

public class QueryTestData {

    // TEST CASE 1
    // Display incidents, involved vehicles, and drivers.
    public static QueryStructure testCase1() {

        QueryStructure query = new QueryStructure();

        // SELECT
        query.addSelect("i.incno");
        query.addSelect("i.occurat");
        query.addSelect("i.brgyname");
        query.addSelect("i.inctype");
        query.addSelect("v.plateno");
        query.addSelect("v.make");
        query.addSelect("v.model");
        query.addSelect("d.fullname");
        query.addSelect("iv.role");

        // FROM
        query.addTable("incidents", "i", null);
        query.addTable("involvement", "iv", QueryStructure.JoinType.JOIN);
        query.addTable("vehicles", "v", QueryStructure.JoinType.JOIN);
        query.addTable("drivers", "d", QueryStructure.JoinType.LEFTJOIN);

        // ON
        query.addCondition("involvement", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("i.incno", "=", List.of("iv.incno")));

        query.addCondition("vehicles", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("iv.plateno", "=", List.of("v.plateno")));

        query.addCondition("drivers", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("iv.licno", "=", List.of("d.licno")));

        // WHERE
        query.addCondition("incidents", QueryStructure.ClauseType.WHERE, null,
                new QueryStructure.Statement("i.incstat", "=", List.of("Open")));

        // ORDER BY
        query.addOrder("i.occurat", "DESC");
        query.addOrder("i.incno", "ASC");

        return query;
    }


    // TEST CASE 2
    // Display pending citations and their corresponding records.
    public static QueryStructure testCase2() {

        QueryStructure query = new QueryStructure();

        // SELECT
        query.addSelect("c.citno");
        query.addSelect("c.issuedat");
        query.addSelect("c.violtype");
        query.addSelect("c.fineamt");
        query.addSelect("c.citstat");
        query.addSelect("d.fullname");
        query.addSelect("v.plateno");
        query.addSelect("v.make");
        query.addSelect("v.model");
        query.addSelect("i.incno");
        query.addSelect("i.brgyname");

        // FROM
        query.addTable("citations", "c", null);
        query.addTable("drivers", "d", QueryStructure.JoinType.JOIN);
        query.addTable("vehicles", "v", QueryStructure.JoinType.JOIN);
        query.addTable("incidents", "i", QueryStructure.JoinType.LEFTJOIN);

        // ON
        query.addCondition("drivers", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("c.licno", "=", List.of("d.licno")));

        query.addCondition("vehicles", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("c.plateno", "=", List.of("v.plateno")));

        query.addCondition("incidents", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("c.incno", "=", List.of("i.incno")));

        // WHERE
        query.addCondition("citations", QueryStructure.ClauseType.WHERE, null,
                new QueryStructure.Statement("c.citstat", "=", List.of("Pending")));

        query.addCondition("citations", QueryStructure.ClauseType.WHERE, "AND",
                new QueryStructure.Statement("c.fineamt", ">=", List.of("1000")));

        // ORDER BY
        query.addOrder("c.issuedat", "DESC");
        query.addOrder("c.fineamt", "DESC");

        return query;
    }


    // TEST CASE 3
    // Display vehicle dispatch records.
    public static QueryStructure testCase3() {

        QueryStructure query = new QueryStructure();

        // SELECT
        query.addSelect("ds.dispno");
        query.addSelect("ds.runref");
        query.addSelect("ds.departs");
        query.addSelect("ds.origin");
        query.addSelect("ds.dest");
        query.addSelect("ds.confat");
        query.addSelect("v.plateno");
        query.addSelect("v.make");
        query.addSelect("v.model");
        query.addSelect("v.vehclass");

        // FROM
        query.addTable("dispatches", "ds", null);
        query.addTable("vehicles", "v", QueryStructure.JoinType.JOIN);

        // ON
        query.addCondition("vehicles", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("ds.plateno", "=", List.of("v.plateno")));

        // WHERE
        query.addCondition("dispatches", QueryStructure.ClauseType.WHERE, null,
                new QueryStructure.Statement("ds.departs", ">=", List.of("2025-01-01")));

        query.addCondition("vehicles", QueryStructure.ClauseType.WHERE, "AND",
                new QueryStructure.Statement("v.vehclass", "=", List.of("ForHire")));

        // ORDER BY
        query.addOrder("ds.departs", "DESC");
        query.addOrder("ds.dispno", "ASC");

        return query;
    }


    // TEST CASE 4
    // Count incidents per barangay and incident type.
    public static QueryStructure testCase4() {

        QueryStructure query = new QueryStructure();

        // SELECT
        query.addSelect("i.brgycode");
        query.addSelect("i.brgyname");
        query.addSelect("i.inctype");
        query.addSelect("COUNT(i.incno) AS IncidentCount");

        // FROM
        query.addTable("incidents", "i", null);

        // WHERE
        query.addCondition("incidents", QueryStructure.ClauseType.WHERE, null,
                new QueryStructure.Statement("i.occurat", ">=", List.of("2025-01-01")));

        // GROUP BY
        query.addGroup("i.brgycode");
        query.addGroup("i.brgyname");
        query.addGroup("i.inctype");

        // HAVING
        query.addCondition("incidents", QueryStructure.ClauseType.HAVING, null,
                new QueryStructure.Statement("COUNT(i.incno)", ">", List.of("1")));

        // ORDER BY
        query.addOrder("IncidentCount", "DESC");
        query.addOrder("i.brgyname", "ASC");

        return query;
    }


    // TEST CASE 5
    // Display all vehicles, including those without dispatch records.
    public static QueryStructure testCase5() {

        QueryStructure query = new QueryStructure();

        // SELECT
        query.addSelect("v.plateno");
        query.addSelect("v.make");
        query.addSelect("v.model");
        query.addSelect("v.vehclass");
        query.addSelect("v.ownname");
        query.addSelect("ds.dispno");
        query.addSelect("ds.runref");
        query.addSelect("ds.departs");
        query.addSelect("ds.dest");

        // FROM
        query.addTable("vehicles", "v", null);
        query.addTable("dispatches", "ds", QueryStructure.JoinType.LEFTJOIN);

        // ON
        query.addCondition("dispatches", QueryStructure.ClauseType.ON, null,
                new QueryStructure.Statement("v.plateno", "=", List.of("ds.plateno")));

        // WHERE
        query.addCondition("vehicles", QueryStructure.ClauseType.WHERE, null,
                new QueryStructure.Statement("v.vehclass", "=", List.of("ForHire")));

        // ORDER BY
        query.addOrder("v.plateno", "ASC");
        query.addOrder("ds.departs", "DESC");

        return query;
    }


    // INSERT TEST 1
    // Insert a new incident.
    public static Map<String, String> addIncidentTest1() {

        Map<String, String> insert = new LinkedHashMap<>();

        insert.put("incno", "TST-INC-01");
        insert.put("occurat", "2025-10-15 08:30:00");
        insert.put("brgycode", "B001");
        insert.put("brgyname", "Test Barangay");
        insert.put("location", "Test Road");
        insert.put("inctype", "Collision");
        insert.put("summary", "Test incident record");
        insert.put("incstat", "Open");

        return insert;
    }


    // INSERT TEST 2
    // Insert another new incident.
    public static Map<String, String> addIncidentTest2() {

        Map<String, String> insert = new LinkedHashMap<>();

        insert.put("incno", "TST-INC-02");
        insert.put("occurat", "2025-11-20 14:00:00");
        insert.put("brgycode", "B002");
        insert.put("brgyname", "Sample Barangay");
        insert.put("location", "Sample Street");
        insert.put("inctype", "PropertyDamage");
        insert.put("summary", "Another test incident record");
        insert.put("incstat", "Closed");

        return insert;
    }


    // UPDATE TEST 1
    // Update the summary and status of an incident.
    public static Map<String, String> updateIncidentTest1() {

        Map<String, String> update = new LinkedHashMap<>();

        update.put("summary", "Updated test incident");
        update.put("incstat", "Closed");

        return update;
    }


    // UPDATE TEST 2
    // Update the incident type.
    public static Map<String, String> updateIncidentTest2() {

        Map<String, String> update = new LinkedHashMap<>();

        update.put("inctype", "SingleVehicle");

        return update;
    }


    // CONDITION TEST 1
    // Find an incident using its incident number.
    public static List<QueryStructure.Statement> incidentConditionTest1() {

        return List.of(
                new QueryStructure.Statement("incno", "=", List.of("TST-INC-01"))
        );
    }


    // CONDITION TEST 2
    // Find multiple incidents using their incident numbers.
    public static List<QueryStructure.Statement> incidentConditionTest2() {

        return List.of(
                new QueryStructure.Statement("incno", "IN",
                        List.of("TST-INC-01", "TST-INC-02"))
        );
    }


    // CONDITION TEST 3
    // Find incidents using their status.
    public static List<QueryStructure.Statement> incidentConditionTest3() {

        return List.of(
                new QueryStructure.Statement("incstat", "=", List.of("Open"))
        );
    }


    // CONDITION TEST 4
    // Empty condition list.
    public static List<QueryStructure.Statement> incidentConditionTest4() {

        return new ArrayList<>();
    }
}
