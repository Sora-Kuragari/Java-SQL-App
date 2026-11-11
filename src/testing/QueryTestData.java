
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

        // FROM
        query.addTable("incidents", "i", null);
        query.addTable("involvement", "iv", QueryStructure.JoinType.JOIN);
        query.addTable("vehicles", "v", QueryStructure.JoinType.JOIN);
        query.addTable("drivers", "d", QueryStructure.JoinType.LEFTJOIN);

        // ON
        query.addCondition("involvement", QueryStructure.ClauseType.ON, null,
                "i.incno = iv.incno");

        query.addCondition("vehicles", QueryStructure.ClauseType.ON, null,
                "iv.plateno = v.plateno");

        query.addCondition("drivers", QueryStructure.ClauseType.ON, null,
                "iv.licno = d.licno");

        // WHERE
        query.addCondition("incidents", QueryStructure.ClauseType.WHERE, null,
                "i.incstat = 'Open'");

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
                "c.licno = d.licno");

        query.addCondition("vehicles", QueryStructure.ClauseType.ON, null,
                "c.plateno = v.plateno");

        query.addCondition("incidents", QueryStructure.ClauseType.ON, null,
                "c.incno = i.incno");

        // WHERE
        query.addCondition("citations", QueryStructure.ClauseType.WHERE, null,
                "c.citstat = 'Pending'");

        query.addCondition("citations", QueryStructure.ClauseType.WHERE, "AND",
                "c.fineamt >= 1000");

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
                "ds.plateno = v.plateno");

        // WHERE
        query.addCondition("dispatches", QueryStructure.ClauseType.WHERE, null,
                "ds.departs >= '2025-01-01'");

        query.addCondition("dispatches", QueryStructure.ClauseType.WHERE, "AND",
                "v.vehclass = 'ForHire'");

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
                "i.occurat >= '2025-01-01'");

        // GROUP BY
        query.addGroup("i.brgycode");
        query.addGroup("i.brgyname");
        query.addGroup("i.inctype");

        // HAVING
        query.addCondition("incidents", QueryStructure.ClauseType.HAVING, null,
                "COUNT(i.incno) > 1");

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
                "v.plateno = ds.plateno");

        // WHERE
        query.addCondition("vehicles", QueryStructure.ClauseType.WHERE, null,
                "v.vehclass = 'ForHire'");

        // ORDER BY
        query.addOrder("v.plateno", "ASC");
        query.addOrder("ds.departs", "DESC");

        return query;
    }

    public static Map<String, String> addFirearmTypeTest1()
        {
        Map<String, String> insert = new LinkedHashMap<>();
        insert.put("TypeCode", "EX");
        insert.put("TypeName", "Explosive");
        return insert;
        }

        public static Map<String, String> addFirearmTypeTest2()
        {
        Map<String, String> insert = new LinkedHashMap<>();
        insert.put("TypeCode", "SR");
        insert.put("TypeName", "Sniper Rifle");
        return insert;
        }

        public static Map<String, String> updateFirearmTypeTest1()
        {
        Map<String, String> update = new LinkedHashMap<>();
        update.put("TypeName", "Updated");
        return update;
        }

        public static List<QueryStructure.Statement> firearmTypeConditionTest1()
        {
        return List.of(
                new QueryStructure.Statement("TypeCode", "=", List.of("EX"))
        );
        }

        public static List<QueryStructure.Statement> firearmTypeConditionTest2()
        {
        return List.of(
                new QueryStructure.Statement("TypeName", "LIKE", List.of("%Rifle%"))
        );
        }

}
