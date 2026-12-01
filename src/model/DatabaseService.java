package model;

import java.sql.*;
import java.util.*;

public class DatabaseService {

    private Connection connection;

    public void login(String user, String password) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = this.getConnection(user, password);
        } catch (Exception e) {
            throw new RuntimeException("Login failed: " + e, e);
        }

    }

    private Connection getConnection(String user, String password) throws SQLException
    {
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/G03_vehincident", user, password);
    }

    public void closeConnection() throws SQLException
    {
        connection.close();
    }


    public boolean getQuery(QueryStructure query)
    {
        StringBuilder stringQuery = new StringBuilder();
        String joiningType = "";

        // Stores PreparedStatement values
        List<String> parameters = new ArrayList<>();

        boolean isFirst = true;
        boolean isFirstOn = true;

        // SELECT
        stringQuery.append(" SELECT ");

        if (query.selectColumn != null && !query.selectColumn.isEmpty())
        {
            for (String str : query.selectColumn)
            {
                if (!isFirst)
                {
                    stringQuery.append(", ").append(str);
                } else
                {
                    stringQuery.append(str);
                    isFirst = false;
                }
            }
        } else
        {
            if (query.fromTable == null || query.fromTable.isEmpty()) {
                return false;
            }

            for (QueryStructure.Table table : query.fromTable)
            {
                if (query.fromTable.size() == 1)
                {
                    stringQuery.append("* ");
                } else
                {
                    if (!isFirst) {
                        stringQuery.append(", ").append(table.abbr()).append(".*");
                    } else
                    {
                        stringQuery.append(table.abbr()).append(".*");
                        isFirst = false;
                    }
                }
            }
        }

        isFirst = true;

        // FROM
        stringQuery.append(" FROM ");

        if (query.fromTable != null && !query.fromTable.isEmpty())
        {
            for (QueryStructure.Table table : query.fromTable)
            {
                if (!isFirst)
                {
                    isFirstOn = true;

                    if (table.joining().equals(QueryStructure.JoinType.LEFTJOIN))
                    {
                        joiningType = " LEFT JOIN ";
                    } else
                    {
                        joiningType = " JOIN ";
                    }

                    stringQuery.append(joiningType).append(" ").append(table.name()).append(" ").append(table.abbr()).append(" ");

                    Iterator<QueryStructure.Condition> iterator = query.whereCondition.iterator();

                    // ON
                    while (iterator.hasNext())
                    {
                        QueryStructure.Condition con = iterator.next();

                        if (con.where().equals(QueryStructure.ClauseType.ON) && table.name().equals(con.table()))
                        {
                            QueryStructure.Statement condition = con.condition();

                            if (!isFirstOn)
                            {
                                stringQuery.append(" ").append(con.operator()).append(" ");
                            } else
                            {
                                stringQuery.append(" ON ");
                            }

                            // Column + comparison operator + placeholders
                            stringQuery.append(condition.column()).append(" ").append(condition.operator()).append(" ");

                            if (condition.operator().equals("IN"))
                            {
                                stringQuery.append("(");

                                boolean yes = true;
                                for (int i = 0; i < condition.value().size(); i++)
                                {
                                    if (!yes)
                                    {
                                        stringQuery.append(" , ?");
                                    } else
                                    {
                                        stringQuery.append("?");
                                        yes = false;
                                    }
                                }
                                stringQuery.append(")");

                            } else if (isFirstOn)
                            {
                                stringQuery.append(condition.value().get(0));
                            } else
                            {
                                stringQuery.append(" ? ");
                            }

                            // Collect values
                            if (isFirstOn)
                            {
                                isFirstOn = false;
                            } else
                            {
                                parameters.addAll(condition.value());
                            }
                        }
                    }

                } else
                {
                    stringQuery.append(table.name()).append(" ").append(table.abbr()).append(" ");

                    isFirst = false;
                }
            }
        } else
        {
            return false;
        }

        isFirst = true;

        // WHERE
        if (query.whereCondition != null && !query.whereCondition.isEmpty())
        {
            for (QueryStructure.Condition con : query.whereCondition)
            {
                if (con.where().equals(QueryStructure.ClauseType.WHERE))
                {
                    QueryStructure.Statement condition = con.condition();

                    if (!isFirst)
                    {
                        stringQuery.append(" ").append(con.operator()).append(" ");
                    } else
                    {
                        stringQuery.append(" WHERE ");
                        isFirst = false;
                    }

                    stringQuery.append(condition.column()).append(" ").append(condition.operator()).append(" ");

                    if (condition.operator().equals("IN"))
                    {
                        stringQuery.append("(");

                        boolean yes = true;
                        for (int i = 0; i < condition.value().size(); i++)
                        {
                            if (!yes)
                            {
                                stringQuery.append(" , ?");
                            } else
                            {
                                stringQuery.append("?");
                                yes = false;
                            }
                        }
                        stringQuery.append(")");

                    } else
                    {
                        stringQuery.append("?");
                    }

                    // Collect values
                    parameters.addAll(condition.value());
                }
            }
        }

        isFirst = true;

        // GROUP BY
        if (query.groupColumn != null && !query.groupColumn.isEmpty())
        {
            stringQuery.append(" GROUP BY ");

            for (String str : query.groupColumn)
            {
                if (!isFirst)
                {
                    stringQuery.append(", ").append(str);
                } else
                {
                    stringQuery.append(str);
                    isFirst = false;
                }
            }
        }

        isFirst = true;

        // HAVING
        if (query.whereCondition != null && !query.whereCondition.isEmpty())
        {
            for (QueryStructure.Condition con : query.whereCondition)
            {
                if (con.where().equals(QueryStructure.ClauseType.HAVING))
                {
                    QueryStructure.Statement condition = con.condition();

                    if (!isFirst)
                    {
                        stringQuery.append(" ").append(con.operator()).append(" ");
                    } else
                    {
                        stringQuery.append(" HAVING ");
                        isFirst = false;
                    }

                    stringQuery.append(condition.column()).append(" ").append(condition.operator()).append(" ");

                    if (condition.operator().equals("IN"))
                    {
                        stringQuery.append("(");

                        boolean yes = true;
                        for (int i = 0; i < condition.value().size(); i++)
                        {
                            if (!yes)
                            {
                                stringQuery.append(" , ?");
                            } else
                            {
                                stringQuery.append("?");
                                yes = false;
                            }
                        }
                        stringQuery.append(")");

                    } else
                    {
                        stringQuery.append("?");
                    }

                    // Collect values
                    parameters.addAll(condition.value());
                }
            }
        }

        isFirst = true;

        // ORDER BY
        if (query.orderTable != null && !query.orderTable.isEmpty())
        {
            stringQuery.append(" ORDER BY ");

            for (QueryStructure.Order order : query.orderTable)
            {
                if (!isFirst)
                {
                    stringQuery.append(", ").append(order.column()).append(" ").append(order.sort());
                } else
                {
                    stringQuery.append(order.column()).append(" ").append(order.sort());

                    isFirst = false;
                }
            }
        }

        if (query.lockForUpdate)
        {
            stringQuery.append(" FOR UPDATE");
        }

        stringQuery.append(";");

        String finalQuery = stringQuery.toString();
        query.queryString = finalQuery;

        // For testing on MySQL Workbench
        // System.out.println(finalQuery);

        try (
                PreparedStatement stmt = connection.prepareStatement(finalQuery)
        )
        {

            // Bind parameters
            for (int i = 0; i < parameters.size(); i++)
            {
                stmt.setString(i + 1, parameters.get(i));
            }

            // System.out.println(stmt.toString());

            try (ResultSet results = stmt.executeQuery())
            {
                ResultSetMetaData resultsMetaData = results.getMetaData();

                query.resultTable.clear();

                while (results.next())
                {
                    Map<String, String> data = new LinkedHashMap<>();

                    for (int i = 1; i <= resultsMetaData.getColumnCount(); i++)
                    {
                        data.put(
                                resultsMetaData.getColumnLabel(i),
                                results.getString(i)
                        );
                    }

                    query.resultTable.add(data);
                }

                return true;
            }

        } catch (Exception e) {
            System.out.println(e);
            return false;
        }


        /*
            SELECT {selectColumn}
            FROM {fromTable[0].key} {fromTable[1].value} {fromTable[1].key}
                                    {fromTable[2].value} {fromTable[2].key or onCondition[0].key}
                                    ON {onCondition[0].value}
                                    [etc.]
            WHERE {whereCondition}
            GROUP BY {groupColumn}
            HAVING {havingCondition}
            ORDER BY {orderTable}
        */

    }

    /**
     * Insert a new record
     * @param table - Where the new record is inserted
     * @param insert - A key-value pair (ColumnName = Value)
     * @return
     */
    public boolean addRecord (String table, Map<String, String> insert)
    {
        if (insert.isEmpty())
        {
            return false;
        }

        boolean isFirst = true;

        List<String> columns = new ArrayList<>();
        List<String> values = new ArrayList<>();

        for (Map.Entry<String, String> entry : insert.entrySet())
        {
            columns.add(entry.getKey());
            values.add(entry.getValue());
        }

        StringBuilder statement = new StringBuilder();

        statement.append("INSERT INTO ").append(table).append(" ( ");

        for (String str : columns)
        {
            if (!isFirst)
            {
                statement.append(" , ");
            }
            statement.append(str);
            isFirst = false;
        }

        statement.append(" ) VALUES ( ");

        isFirst = true;
        for (int i = 0; i < values.size(); i++)
        {
            if (!isFirst)
            {
                statement.append(" , ");
            }
            statement.append("?");
            isFirst = false;
        }

        statement.append(" )");

        String finalString = statement.toString();

        try (
                PreparedStatement stmt = connection.prepareStatement(finalString);
        )
        {

            for (int i = 0; i < values.size(); i++)
            {
                stmt.setString(i + 1, values.get(i));
            }

            stmt.executeUpdate();

        } catch (Exception e)
        {
            System.out.println("ERROR: " + e);
            return false;
        }

        return true;

    }

    /**
     * Updates a record
     * @param table - Name of the table where the record is
     * @param insert - KeyValuePair of the column and the value it needs to update
     * @param conditions - The specific ID/s
     * @return
     */
    public boolean updateRecord (String table, Map<String, String> insert, List<QueryStructure.Statement> conditions)
    {
        if (insert.isEmpty() || conditions.isEmpty())
        {
            return false;
        }

        boolean isFirst = true;

        StringBuilder statement = new StringBuilder();

        statement.append("UPDATE ").append(table).append(" SET ");

        for (Map.Entry<String, String> entry : insert.entrySet())
        {
            if (!isFirst)
            {
                statement.append(" , ");
            }

            statement.append(entry.getKey()).append(" = ? ");
            isFirst = false;
        }

        statement.append(" WHERE ");

        isFirst = true;
        for (QueryStructure.Statement condition: conditions)
        {

            if (!isFirst)
            {
                statement.append(" AND ");
            }

            statement.append(condition.column()).append(" ").append(condition.operator());

            if (condition.operator().equals("IN"))
            {
                statement.append("( ");

                isFirst = true;
                for (int i = 0; i < condition.value().size(); i++)
                {
                    if (!isFirst)
                    {
                        statement.append(" , ");
                    }

                    statement.append(" ? ");
                    isFirst = false;
                }

                statement.append(" ) ");
            } else
            {
                statement.append(" ? ");
            }

            isFirst = false;
        }

        String finalString = statement.toString();

        try (
                PreparedStatement stmt = connection.prepareStatement(finalString);
        )
        {
            int i = 1;
            for (Map.Entry<String, String> entry : insert.entrySet())
            {
                stmt.setString(i, entry.getValue());
                i++;
            }

            for (QueryStructure.Statement condition : conditions)
            {
                for (String str : condition.value())
                {
                    stmt.setString(i, str);
                    i++;

                    if (!condition.operator().equals("IN"))
                    {
                        break;
                    }
                }
            }

            stmt.executeUpdate();

        } catch (Exception e)
        {
            System.out.println("ERROR: " + e);
            return false;
        }


        return true;
    }


    /**
     * Delete a record
     * @param table - Name of the table where a record will be deleted
     * @param conditions - Conditions to specify which record to delete
     * @return
     */
    public boolean deleteRecord(String table, List<QueryStructure.Statement> conditions)
    {
        if (conditions.isEmpty())
        {
            return false;
        }

        boolean isFirst = true;

        StringBuilder statement = new StringBuilder();

        statement.append("DELETE FROM ").append(table).append(" WHERE ");

        for (QueryStructure.Statement condition : conditions)
        {
            if (!isFirst)
            {
                statement.append(" AND ");
            }

            statement.append(condition.column()).append(" ").append(condition.operator());

            if (condition.operator().equals("IN"))
            {
                statement.append(" ( ");

                isFirst = true;
                for (int j = 0; j < condition.value().size(); j++)
                {
                    if (!isFirst)
                    {
                        statement.append(" , ");
                    }

                    statement.append(" ? ");
                    isFirst = false;
                }

                statement.append(" ) ");
            } else
            {
                statement.append(" ? ");
            }

            isFirst = false;
        }

        String finalString = statement.toString();

        try (
                PreparedStatement stmt = connection.prepareStatement(finalString);
        )
        {
            int i = 1;
            for (QueryStructure.Statement condition : conditions)
            {
                for (String str : condition.value())
                {
                    stmt.setString(i, str);
                    i++;

                    if (!condition.operator().equals("IN"))
                    {
                        break;
                    }
                }
            }

            stmt.executeUpdate();

        } catch (Exception e)
        {
            System.out.println("ERROR: " + e);
            return false;
        }

        return true;
    }

    /**
     * starts a database transaction (turns off auto-commit).
     * it pairs every call with commit() or rollback().
     */
    public boolean beginTransaction()
    {
        try
        {
            connection.setAutoCommit(false);
            return true;
        } catch (SQLException e)
        {
            System.out.println("ERROR: " + e);
            return false;
        }
    }

    /**
     * commits the current transaction and restores auto-commit.
     */
    public boolean commit()
    {
        try
        {
            connection.commit();
            return true;
        } catch (SQLException e)
        {
            System.out.println("ERROR: " + e);
            return false;
        } finally
        {
            restoreAutoCommit();
        }
    }

    /**
     * rolls back the current transaction and restores auto-commit.
     */
    public void rollback()
    {
        try
        {
            connection.rollback();
        } catch (SQLException e)
        {
            System.out.println("ERROR: " + e);
        } finally
        {
            restoreAutoCommit();
        }
    }

    private void restoreAutoCommit()
    {
        try
        {
            connection.setAutoCommit(true);
        } catch (SQLException e)
        {
            System.out.println("ERROR: " + e);
        }
    }

    /**
     * inserts a new record and returns its AUTO_INCREMENT key (e.g., owner.ownerid),
     * or -1 if the insert failed or no key was generated.
     */
    public int addRecordReturningId(String table, Map<String, String> insert)
    {
        if (insert.isEmpty())
        {
            return -1;
        }

        boolean isFirst = true;

        List<String> columns = new ArrayList<>();
        List<String> values = new ArrayList<>();

        for (Map.Entry<String, String> entry : insert.entrySet())
        {
            columns.add(entry.getKey());
            values.add(entry.getValue());
        }

        StringBuilder statement = new StringBuilder();
        statement.append("INSERT INTO ").append(table).append(" ( ");

        for (String str : columns)
        {
            if (!isFirst)
            {
                statement.append(" , ");
            }
            statement.append(str);
            isFirst = false;
        }

        statement.append(" ) VALUES ( ");

        isFirst = true;
        for (int i = 0; i < values.size(); i++)
        {
            if (!isFirst)
            {
                statement.append(" , ");
            }
            statement.append("?");
            isFirst = false;
        }

        statement.append(" )");

        try (
                PreparedStatement stmt = connection.prepareStatement(
                        statement.toString(), java.sql.Statement.RETURN_GENERATED_KEYS)
        )
        {
            for (int i = 0; i < values.size(); i++)
            {
                stmt.setString(i + 1, values.get(i));
            }

            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys())
            {
                if (keys.next())
                {
                    return keys.getInt(1);
                }
            }
        } catch (Exception e)
        {
            System.out.println("ERROR: " + e);
        }

        return -1;
    }


}