package pro.robomaster.aimiddleware;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class BcryptTest {

    @Test
    public void testBcrypt() {
        PasswordEncoder encoder = new BCryptPasswordEncoder();

        // 生成新的 admin 密码哈希
        String rawPassword = "admin";
        String encodedPassword = encoder.encode(rawPassword);

        System.out.println("Raw password: " + rawPassword);
        System.out.println("New BCrypt hash: " + encodedPassword);

        // 验证旧哈希
        String oldHash = "$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi";
        boolean oldMatches = encoder.matches(rawPassword, oldHash);
        System.out.println("Old hash matches 'admin': " + oldMatches);

        // 验证新哈希
        boolean newMatches = encoder.matches(rawPassword, encodedPassword);
        System.out.println("New hash matches 'admin': " + newMatches);
    }
}
