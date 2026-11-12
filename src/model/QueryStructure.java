package model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    // Statment {Column} { = / < / > / IN } {Value}
    public static record Statement(String column, String operator, List<String> value) {}

    // Table {Name} {Abbrev / Alias} {JOIN / LEFTJOIN}
    public static record Table(String name, String abbr, JoinType joining) {}

    // Condition {Table} {ON / WHERE / HAVING} {AND / OR} { condition = value }
    public static record Condition(String table, ClauseType where, String operator, Statement condition) {}
 
    // Order {Column} {ASC / DESC}
    public static record Order(String column, String sort) {}

    // // Data
    // public static record Data(Map<String, String> data) {}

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
    public String queryString;
    public List<Map<String, String>> resultTable = new ArrayList<>();


    /* ADDING AND REMOVING */

    /**
     * Adds a column to be shown for the query
     * @param statement - Name of a column
     */
    public void addSelect(String statement)
    {
        if (!selectColumn.contains(statement))
        {
            selectColumn.add(statement);
        } else
        {
            System.out.println("The statement is already added");
        }
    }

    /**
     * Adds a table for the query
     * @param name - Name of the table
     * @param abbr - Shorten Name of the table
     * @param joining - Joining type (QueryStructure.JoinType.JOIN or QueryStructure.JoinType.LEFTJOIN)
     */
    public void addTable(String name, String abbr, JoinType joining)
    {
        Table table = new Table(name, abbr, joining);

        if (!fromTable.contains(table))
        {
            fromTable.add(table);
        } else
        {
            System.out.println("The table is already added");
        }
    }

    /**
     * Adds a condition for the query (On, Where, and Having)
     * @param table - Provide if its in ON, NULL if not
     * @param where - (QueryStructure.ClauseType.ON , QueryStructure.ClauseType.WHERE , QueryStructure.ClauseType.HAVING)
     * @param operator - (AND , OR)
     * @param condition - Full statement (e.g. "Location IN('PH', 'JP', 'US')")
     */
    public void addCondition(String table, ClauseType where, String operator, Statement condition)
    {
        Condition conditions = new Condition(table, where, operator, condition);

        if (!whereCondition.contains(conditions))
        {
            whereCondition.add(conditions);
        } else
        {
            System.out.println("The Condition is already added");
        }
    }

    /**
     * Adds a group to group for the query
     * @param group - name of the column to group
     */
    public void addGroup(String group)
    {
        if (!groupColumn.contains(group))
        {
            groupColumn.add(group);
        } else
        {
            System.out.println("The Group is already added");
        }
    }

    /**
     * Adds a column for ordering for the query
     * @param column - Name of the column for ordering
     * @param sort - (ASC , DESC)
     */
    public void addOrder(String column, String sort)
    {
        Order order = new Order(column, sort);

        if (!orderTable.contains(order))
        {
            orderTable.add(order);
        } else
        {
            System.out.println("The Order is already added");
        }
    }

    /**
     * Removes a statement from the query
     * @param statement - Name of the column
     */
    public void removeSelect(String statement)
    {
        if (selectColumn.contains(statement))
        {
            selectColumn.remove(statement);
        } else
        {
            System.out.println("The statement doesnt exist");
        }
    }

    /**
     * Removes a table from the query
     * @param table - QueryStructure.Table
     */
    public void removeTable(Table table)
    {
        if (fromTable.contains(table))
        {
            fromTable.remove(table);
        } else
        {
            System.out.println("The table doesnt exist");
        }
    }

    /**
     * Removes a condition from the query
     * @param condition - QueryStructure.Condition
     */
    public void removeCondition(Condition condition)
    {
        if (whereCondition.contains(condition))
        {
            whereCondition.remove(condition);
        } else
        {
            System.out.println("The condition doesnt exist");
        }
    }

    /**
     * Removes a group from the query
     * @param group - Name of the group
     */
    public void removeGroup(String group)
    {
        if (groupColumn.contains(group))
        {
            groupColumn.remove(group);
        } else
        {
            System.out.println("The group doesnt exist");
        }
    }

    /**
     * Removes an order from the query
     * @param order - QueryStructure.Order
     */
    public void removeOrder(Order order)
    {
        if (orderTable.contains(order))
        {
            orderTable.remove(order);
        } else
        {
            System.out.println("The order doesnt exist");
        }
    }

}
