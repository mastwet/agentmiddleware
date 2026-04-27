package pro.robomaster.aimiddleware.controller;

import pro.robomaster.aimiddleware.common.Result;
import pro.robomaster.aimiddleware.util.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Authentication controller
 *
 * @author mastwet@undifine foundation
 */
@Tag(name = "Authentication", description = "Login and authentication APIs")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Operation(summary = "Login")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

            String token = jwtUtil.generateToken(authentication.getName());

            Map<String, Object> data = new HashMap<>();
            data.put("token", token);
            data.put("username", authentication.getName());
            return Result.success("Login successful", data);
        } catch (AuthenticationException e) {
            return Result.fail(401, "Invalid username or password");
        }
    }

    @Operation(summary = "Get current user info")
    @GetMapping("/info")
    public Result<Map<String, String>> info(Authentication authentication) {
        if (authentication == null) {
            return Result.fail(401, "Not authenticated");
        }
        Map<String, String> info = new HashMap<>();
        info.put("username", authentication.getName());
        info.put("roles", authentication.getAuthorities().toString());
        return Result.success(info);
    }

    @Operation(summary = "Reset admin password (temporary)")
    @PostMapping("/reset-password")
    public Result<Map<String, String>> resetPassword(@RequestParam String newPassword) {
        org.springframework.security.crypto.password.PasswordEncoder encoder =
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
        String encoded = encoder.encode(newPassword);
        Map<String, String> data = new HashMap<>();
        data.put("encodedPassword", encoded);
        return Result.success("Generated BCrypt hash for: " + newPassword, data);
    }

    /**
     * Login request DTO
     */
    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
