package model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import main.Main;

public class Master {
    
    public int numberOfColumns;

    public Master(int num)
    {
        this.numberOfColumns = num;
    }

    /**
     * Generates the Key - Increases by one from the previous recorded data
     * @param id - The Primary Key (Column)
     * @param table - Table
     * @return newKey - Value of the Primary Key of the new record
     */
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

    /**
     * Gets the data of a certain record
     * @param key - Conditions identifying the record
     *              (e.g. new QueryStructure.Statement("citno", "=", List.of("C25000001")))
     * @param table - Where it will find
     * @return the first matching row (column label -> value), or an empty map when nothing matched
     */
    public Map<String, String> getRecords (List<QueryStructure.Statement> key, String table)
    {
        QueryStructure query = new QueryStructure();

        query.addTable(table, "", null);

        for (QueryStructure.Statement condition : key)
        {
            query.addCondition(table, QueryStructure.ClauseType.WHERE, "AND", condition);
        }

        if (Main.DB.getQuery(query) && !query.resultTable.isEmpty())
        {
            return query.resultTable.get(0);
        }

        return new LinkedHashMap<>();
    }

}
