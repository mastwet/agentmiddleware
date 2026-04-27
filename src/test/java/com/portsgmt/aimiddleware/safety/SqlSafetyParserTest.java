package pro.robomaster.aimiddleware.safety;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SqlSafetyParser.
 */
public class SqlSafetyParserTest {

    @Test
    public void testValidSql_All() {
        SqlSafetyParser parser = new SqlSafetyParser();
        SqlSafetyResult res = parser.validate("SELECT * FROM users");
        assertTrue(res.isValid());
        assertEquals("users", res.getTableName());
        assertTrue(res.isSelectAll());
    }

    @Test
    public void testValidSql_SelectColumnsWithWhere() {
        SqlSafetyParser parser = new SqlSafetyParser();
        SqlSafetyResult res = parser.validate("SELECT id, name FROM users WHERE status = 1");
        assertTrue(res.isValid());
        assertEquals("users", res.getTableName());
        assertFalse(res.isSelectAll());
        assertEquals(2, res.getSelectColumns().size());
    }

    @Test
    public void testInvalidSql_Insert() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("INSERT INTO users (id, name) VALUES (1, 'a')");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("仅允许SELECT查询"));
        }
    }

    @Test
    public void testInvalidSql_Update() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("UPDATE users SET name = 'b' WHERE id = 1");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("仅允许SELECT查询"));
        }
    }

    @Test
    public void testInvalidSql_Delete() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("DELETE FROM users WHERE id = 2");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("仅允许SELECT查询"));
        }
    }

    @Test
    public void testInvalidSql_Join() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("SELECT * FROM users u JOIN orders o ON u.id = o.user_id");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("仅允许单表查询"));
        }
    }

    @Test
    public void testInvalidSql_SubqueryFrom() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("SELECT * FROM (SELECT id FROM users) t");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("仅允许单表查询"));
        }
    }

    @Test
    public void testInvalidSql_SubqueryWhere() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("SELECT * FROM users WHERE id IN (SELECT id FROM user_ids)");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("不允许子查询"));
        }
    }

    @Test
    public void testInvalidSql_DangerousFunction() {
        SqlSafetyParser parser = new SqlSafetyParser();
        try {
            parser.validate("SELECT SLEEP(1) FROM dual");
            fail("Expected validation exception");
        } catch (Exception e) {
            assertTrue(e.getMessage().contains("包含危险函数"));
        }
    }
}
