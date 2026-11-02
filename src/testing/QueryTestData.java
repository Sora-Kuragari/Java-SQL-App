
package testing;

import model.QueryStructure;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class QueryTestData {

    public static QueryStructure testCase2() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "s.name",
            "c.course_name",
            "COUNT(e.id) AS enrollment_count"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table(
                "students", "s", null
            ),
            new QueryStructure.Table(
                "courses", "c", QueryStructure.JoinType.LEFTJOIN
            ),
            new QueryStructure.Table(
                "enrollments", "e", QueryStructure.JoinType.LEFTJOIN
            )
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // ON conditions for courses
            new QueryStructure.Condition(
                "courses",
                QueryStructure.ClauseType.ON,
                null,
                "s.course_id = c.id"
            ),

            // ON conditions for enrollments
            new QueryStructure.Condition(
                "enrollments",
                QueryStructure.ClauseType.ON,
                null,
                "s.id = e.student_id"
            ),
            new QueryStructure.Condition(
                "enrollments",
                QueryStructure.ClauseType.ON,
                "AND",
                "e.status = 'Enrolled'"
            ),

            // WHERE conditions
            new QueryStructure.Condition(
                "students",
                QueryStructure.ClauseType.WHERE,
                null,
                "s.age >= 18"
            ),
            new QueryStructure.Condition(
                "students",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "s.status = 'Active'"
            ),

            // HAVING conditions
            new QueryStructure.Condition(
                "enrollments",
                QueryStructure.ClauseType.HAVING,
                null,
                "COUNT(e.id) >= 2"
            ),
            new QueryStructure.Condition(
                "enrollments",
                QueryStructure.ClauseType.HAVING,
                "AND",
                "COUNT(e.id) <= 5"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>(List.of(
            "s.name",
            "c.course_name"
        ));

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("enrollment_count", "DESC"),
            new QueryStructure.Order("s.name", "ASC")
        ));

        return new QueryStructure(
            selectColumn,
            fromTable,
            whereCondition,
            groupColumn,
            orderTable
        );
    }

    public static QueryStructure testCase3() {

        Set<String> selectColumn = new LinkedHashSet<>(List.of(
            "a.ApplicantNo",
            "a.LastName",
            "a.FirstName",
            "f.SerialNo",
            "ft.TypeName",
            "pa.ApplicationNo",
            "p.PermitNo",
            "p.ValidityYear",
            "r.RegionName"
        ));

        Set<QueryStructure.Table> fromTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Table("Applicant", "a", null),
            new QueryStructure.Table("Firearm", "f", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("FirearmType", "ft", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("PermitApplication", "pa", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("Permit", "p", QueryStructure.JoinType.JOIN),
            new QueryStructure.Table("Region", "r", QueryStructure.JoinType.LEFTJOIN)
        ));

        Set<QueryStructure.Condition> whereCondition = new LinkedHashSet<>(List.of(

            // Applicant -> Firearm
            new QueryStructure.Condition(
                "Firearm",
                QueryStructure.ClauseType.ON,
                null,
                "a.ApplicantNo = f.ApplicantNo"
            ),

            // Firearm -> FirearmType
            new QueryStructure.Condition(
                "FirearmType",
                QueryStructure.ClauseType.ON,
                null,
                "f.TypeCode = ft.TypeCode"
            ),

            // Firearm -> PermitApplication
            new QueryStructure.Condition(
                "PermitApplication",
                QueryStructure.ClauseType.ON,
                null,
                "f.SerialNo = pa.SerialNo"
            ),

            // PermitApplication -> Permit
            new QueryStructure.Condition(
                "Permit",
                QueryStructure.ClauseType.ON,
                null,
                "pa.ApplicationNo = p.ApplicationNo"
            ),

            // Permit -> Region
            new QueryStructure.Condition(
                "Region",
                QueryStructure.ClauseType.ON,
                null,
                "p.IssuedRegionCode = r.RegionCode"
            ),

            // WHERE conditions
            new QueryStructure.Condition(
                "Applicant",
                QueryStructure.ClauseType.WHERE,
                null,
                "a.ApplicantStatus = 'Active'"
            ),

            new QueryStructure.Condition(
                "Applicant",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "f.FirearmStatus = 'Active'"
            ),

            new QueryStructure.Condition(
                "Applicant",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "p.PermitStatus = 'Active'"
            ),

            new QueryStructure.Condition(
                "Applicant",
                QueryStructure.ClauseType.WHERE,
                "AND",
                "p.ValidityYear = 2026"
            )
        ));

        Set<String> groupColumn = new LinkedHashSet<>(List.of(
            "a.ApplicantNo",
            "a.LastName",
            "a.FirstName",
            "f.SerialNo",
            "ft.TypeName",
            "pa.ApplicationNo",
            "p.PermitNo",
            "p.ValidityYear",
            "r.RegionName"
        ));

        Set<QueryStructure.Order> orderTable = new LinkedHashSet<>(List.of(
            new QueryStructure.Order("a.LastName", "ASC"),
            new QueryStructure.Order("a.FirstName", "ASC"),
            new QueryStructure.Order("p.PermitNo", "ASC")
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
