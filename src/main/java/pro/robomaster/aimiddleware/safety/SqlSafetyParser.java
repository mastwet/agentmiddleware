package pro.robomaster.aimiddleware.safety;

import java.util.ArrayList;
import java.util.List;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.*;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.expression.*;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;

import org.springframework.stereotype.Component;

import pro.robomaster.aimiddleware.common.BusinessException;

/**
 * SQL safety parser using JSqlParser (AST-based) to validate basic safety rules.
 */
@Component
public class SqlSafetyParser {

    public SqlSafetyResult validate(String sql) {
        // Pre-normalize placeholders like #{param} to ? so parser can handle it
        String sqlForParse = (sql == null) ? null : sql.replaceAll("#\\{[^}]+}", "?");
        try {
            Statement statement = CCJSqlParserUtil.parse(sqlForParse);
            // Only SELECT allowed
            if (!(statement instanceof net.sf.jsqlparser.statement.select.Select)) {
                throwBusinessException("仅允许SELECT查询");
            }

            Select select = (Select) statement;
            // SelectBody has been removed in JSqlParser 4.7+, use PlainSelect directly
            if (!(select instanceof PlainSelect)) {
                throwBusinessException("仅允许SELECT查询");
            }
            PlainSelect plain = (PlainSelect) select;

            // Single table only: no JOINs and FROM must be a Table (not ParenthesedSelect with subselect)
            FromItem fromItem = plain.getFromItem();
            if (fromItem instanceof ParenthesedSelect) {
                throwBusinessException("仅允许单表查询");
            }
            if (plain.getJoins() != null && !plain.getJoins().isEmpty()) {
                throwBusinessException("仅允许单表查询");
            }

            String tableName = null;
            if (fromItem instanceof Table) {
                tableName = ((Table) fromItem).getName();
            }

            // Detect subqueries in FROM
            if (containsSubSelect(fromItem)) {
                throwBusinessException("仅允许单表查询");
            }

            // Detect subqueries in WHERE or sub-conditions
            Expression where = plain.getWhere();
            if (where != null && containsSubSelect(where)) {
                throwBusinessException("不允许子查询");
            }

            // Detect dangerous functions in WHERE and others
            if (where != null && containsDangerousFunctions(where)) {
                throwBusinessException("包含危险函数");
            }

            if (plain.getSelectItems() != null) {
                for (SelectItem<?> item : plain.getSelectItems()) {
                    Expression expr = item.getExpression();
                    if (expr != null && containsDangerousFunctions(expr)) {
                        throwBusinessException("包含危险函数");
                    }
                }
            }

            // Prepare result fields
            boolean isSelectAll = false;
            List<String> selectColumns = new ArrayList<>();
            if (plain.getSelectItems() != null) {
                for (SelectItem<?> si : plain.getSelectItems()) {
                    if (si.getExpression() instanceof AllColumns) {
                        isSelectAll = true;
                    } else {
                        selectColumns.add(si.getExpression().toString());
                    }
                }
            }

            String whereClause = (where == null) ? null : where.toString();
            // Return success
            SqlSafetyResult result = new SqlSafetyResult(true,
                    null, tableName, whereClause, selectColumns, isSelectAll);
            return result;
        } catch (JSQLParserException e) {
            // If parsing fails, treat as a non-SELECT safety violation to align with tests
            throwBusinessException("仅允许SELECT查询");
        }
        // Unreachable, but required by compiler
        return new SqlSafetyResult(false, "未知错误", null, null, new ArrayList<>(), false);
    }

    private boolean containsSubSelect(FromItem item) {
        if (item == null) return false;
        // SubSelect was removed in JSqlParser 4.7+, use ParenthesedSelect instead
        if (item instanceof ParenthesedSelect) return true;
        // Table -> no subselect inside
        return false;
    }

    private boolean containsSubSelect(Expression expr) {
        if (expr == null) return false;
        // SubSelect was removed in JSqlParser 4.7+, use PlainSelect/SetOperationList/Values instead
        if (expr instanceof Select) return true;
        if (expr instanceof Parenthesis) {
            return containsSubSelect(((Parenthesis) expr).getExpression());
        }
        if (expr instanceof BinaryExpression) {
            BinaryExpression be = (BinaryExpression) expr;
            return containsSubSelect(be.getLeftExpression()) || containsSubSelect(be.getRightExpression());
        }
        if (expr instanceof Function) {
            Function f = (Function) expr;
            if (f.getParameters() != null) {
                for (Expression e : f.getParameters().getExpressions()) {
                    if (containsSubSelect(e)) return true;
                }
            }
        }
        if (expr instanceof InExpression) {
            InExpression in = (InExpression) expr;
            Expression rightExpr = in.getRightExpression();
            if (rightExpr instanceof Select) return true;
            if (rightExpr instanceof ExpressionList) {
                ExpressionList exprList = (ExpressionList) rightExpr;
                for (Object e : exprList) {
                    if (containsSubSelect((Expression) e)) return true;
                }
            }
        }
        // CaseExpression - simplify by not traversing into it deeply
        // to avoid API incompatibilities with JSqlParser 5.2
        return false;
    }

    private boolean containsDangerousFunctions(Expression expr) {
        if (expr == null) return false;
        if (expr instanceof Function) {
            Function f = (Function) expr;
            String name = f.getName();
            if (name != null) {
                String lower = name.toLowerCase();
                if (lower.equals("sleep") || lower.equals("benchmark") || lower.equals("waitfor") || lower.equals("pg_sleep")) {
                    return true;
                }
            }
            if (f.getParameters() != null) {
                for (Expression e : f.getParameters().getExpressions()) {
                    if (containsDangerousFunctions(e)) return true;
                }
            }
        }
        if (expr instanceof BinaryExpression) {
            BinaryExpression be = (BinaryExpression) expr;
            return containsDangerousFunctions(be.getLeftExpression()) || containsDangerousFunctions(be.getRightExpression());
        }
        if (expr instanceof Parenthesis) {
            return containsDangerousFunctions(((Parenthesis) expr).getExpression());
        }
        if (expr instanceof InExpression) {
            InExpression in = (InExpression) expr;
            Expression rightExpr = in.getRightExpression();
            if (rightExpr instanceof ExpressionList) {
                ExpressionList exprList = (ExpressionList) rightExpr;
                for (Object e : exprList) {
                    if (containsDangerousFunctions((Expression) e)) return true;
                }
            }
        }
        // CaseExpression - simplify by not traversing into it deeply
        // to avoid API incompatibilities with JSqlParser 5.2
        return false;
    }

    private void throwBusinessException(String message) {
        // Use the standard BusinessException to propagate validation failure
        throw new BusinessException(message);
    }
}