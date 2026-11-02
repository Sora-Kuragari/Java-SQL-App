package model;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;

public class QueryStructure
{

    public enum JoinType {
        JOIN,
        LEFTJOIN
    }

    public enum ClauseType {
        ON,
        WHERE,
        HAVING
    }

    // Table {Name} {Abbrev} {JOIN / LEFTJOIN}
    public static record Table(String name, String abbr, JoinType joining) {}

    // Condition {Table} {ON / WHERE / HAVING} {AND / OR} { = / NOT / IN / YEAR / etc.}
    public static record Condition(String table, ClauseType where, String operator, String condition) {}
 
    // Order {Column} {ASC / DESC}
    public static record Order(String column, String sort) {}

    // Data
    public static record Data(List<String> columns, List<String> values) {}

    // SELECT
    public Set<String> selectColumn = new LinkedHashSet<>();
    // FROM
    public Set<Table> fromTable = new LinkedHashSet<>();
    // WHERE AND ON AND HAVING
    public Set<Condition> whereCondition = new LinkedHashSet<>();
    // GROUP BY
    public Set<String> groupColumn = new LinkedHashSet<>();
    // ORDER BY
    public Set<Order> orderTable = new LinkedHashSet<>();

    // RESULTS
    public List<Data> resultTable = new ArrayList<>();
    
    public QueryStructure(Set<String> selectColumn, Set<Table> fromTable, Set<Condition> whereCondition, Set<String> groupColumn, Set<Order> orderTable)
    {
        
        this.selectColumn = selectColumn;
        this.fromTable = fromTable;
        this.whereCondition = whereCondition;
        this.groupColumn = groupColumn;
        this.orderTable = orderTable;

    }

}
