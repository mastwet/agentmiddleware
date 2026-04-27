package pro.robomaster.aimiddleware.sync;

/** Minimal SQL safety helper. This provides a naive way to enforce a row limit on SELECT statements.
 *  In production, this should be replaced with a robust parser.
 */
public class SqlSafetyParser {
    public static String validateSelectSql(String sql, int rowLimit) {
        if (sql == null || sql.trim().isEmpty()) return sql;
        String trimmed = sql.trim();
        // Very naive: if it already contains LIMIT, return as-is
        String lower = trimmed.toLowerCase();
        if (lower.contains(" limit ")) {
            return trimmed;
        }
        // Append a LIMIT clause if not present; this is DB-agnostic hack – may need adjustment per DB
        return trimmed + " LIMIT " + Math.max(1, rowLimit);
    }
}
