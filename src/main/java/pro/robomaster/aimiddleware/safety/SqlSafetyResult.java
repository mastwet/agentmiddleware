package pro.robomaster.aimiddleware.safety;

import java.util.List;

/**
 * Result of SQL safety validation.
 */
public class SqlSafetyResult {
    private final boolean isValid;
    private final String errorMessage;
    private final String tableName;
    private final String whereClause;
    private final List<String> selectColumns;
    private final boolean isSelectAll;

    public SqlSafetyResult(boolean isValid, String errorMessage, String tableName,
                           String whereClause, List<String> selectColumns, boolean isSelectAll) {
        this.isValid = isValid;
        this.errorMessage = errorMessage;
        this.tableName = tableName;
        this.whereClause = whereClause;
        this.selectColumns = selectColumns;
        this.isSelectAll = isSelectAll;
    }

    public boolean isValid() {
        return isValid;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getTableName() {
        return tableName;
    }

    public String getWhereClause() {
        return whereClause;
    }

    public List<String> getSelectColumns() {
        return selectColumns;
    }

    public boolean isSelectAll() {
        return isSelectAll;
    }
}
