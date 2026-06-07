package com.salesintel.service;

import com.salesintel.model.Models.LoginRequest;
import com.salesintel.model.Models.LoginResponse;
import com.salesintel.model.Models.ChangePasswordRequest;
import com.salesintel.model.Models.ResetPasswordRequest;
import com.salesintel.model.Models.User;
import com.salesintel.security.UnauthorizedException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
  private static final int MAX_FAILED_LOGIN_COUNT = 5;
  private static final int LOCK_MINUTES = 15;

  private final JdbcTemplate jdbc;
  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  public AuthService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public LoginResponse login(LoginRequest request) {
    UserWithPassword user =
        jdbc.query(
                """
                SELECT id, tenant_id, name, username, password_hash, roles, force_password_change,
                       failed_login_count, locked_until
                FROM app_users
                WHERE username = ? AND enabled = TRUE
                """,
                (rs, rowNum) -> mapUserWithPassword(rs),
                request.username())
            .stream()
            .findFirst()
            .orElseThrow(() -> new UnauthorizedException("Invalid account or password"));

    if (isLocked(user.lockedUntil)) {
      recordLoginFailure(user.user, request.username(), user.failedLoginCount, true);
      throw new UnauthorizedException("Account is temporarily locked, please try again later");
    }

    if (!matchesPassword(request.password(), user.passwordHash)) {
      int failedCount = user.failedLoginCount + 1;
      LocalDateTime lockedUntil = failedCount >= MAX_FAILED_LOGIN_COUNT ? LocalDateTime.now().plusMinutes(LOCK_MINUTES) : null;
      jdbc.update(
          """
          UPDATE app_users
          SET failed_login_count = ?, locked_until = ?
          WHERE id = ?
          """,
          failedCount,
          lockedUntil,
          user.user.id());
      recordLoginFailure(user.user, request.username(), failedCount, lockedUntil != null);
      throw new UnauthorizedException("Invalid account or password");
    }
    if (!isBcrypt(user.passwordHash)) {
      jdbc.update(
          "UPDATE app_users SET password_hash = ?, password_changed_at = CURRENT_TIMESTAMP WHERE id = ?",
          passwordEncoder.encode(request.password()),
          user.user.id());
    }
    jdbc.update("UPDATE app_users SET failed_login_count = 0, locked_until = NULL WHERE id = ?", user.user.id());

    String token = "Bearer " + UUID.randomUUID();
    jdbc.update(
        "INSERT INTO user_sessions (token, user_id, expires_at) VALUES (?, ?, ?)",
        token,
        user.user.id(),
        LocalDateTime.now().plusDays(7));
    audit(user.user, "login", user.user.username(), "User logged in");
    return new LoginResponse(token, user.user);
  }

  public void logout(String token) {
    if (token != null && !token.isBlank()) {
      jdbc.update("DELETE FROM user_sessions WHERE token = ?", token);
    }
  }

  public User requireByToken(String token) {
    if (token == null || token.isBlank()) {
      throw new UnauthorizedException("Login required");
    }
    return findByToken(token).orElseThrow(() -> new UnauthorizedException("Invalid or expired token"));
  }

  public Optional<User> findByToken(String token) {
    return jdbc.query(
            """
            SELECT u.id, u.tenant_id, u.name, u.username, u.roles, u.force_password_change
            FROM user_sessions s
            JOIN app_users u ON u.id = s.user_id
            WHERE s.token = ? AND s.expires_at > ? AND u.enabled = TRUE
            """,
            (rs, rowNum) -> mapUser(rs),
            token,
            LocalDateTime.now())
        .stream()
        .findFirst();
  }

  public List<User> listUsers(User actor) {
    requireAdmin(actor);
    return jdbc.query(
        """
        SELECT id, tenant_id, name, username, roles, force_password_change
        FROM app_users
        WHERE tenant_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) -> mapUser(rs),
        actor.tenantId());
  }

  public User createUser(User actor, User input) {
    requireAdmin(actor);
    String id = "u_" + UUID.randomUUID().toString().substring(0, 8);
    String roles = String.join(",", input.roles() == null ? List.of("sales") : input.roles());
    jdbc.update(
        """
        INSERT INTO app_users (id, tenant_id, name, username, password_hash, roles, enabled, force_password_change, password_changed_at)
        VALUES (?, ?, ?, ?, ?, ?, TRUE, TRUE, CURRENT_TIMESTAMP)
        """,
        id,
        actor.tenantId(),
        input.name(),
        input.username(),
        passwordEncoder.encode("password"),
        roles);
    audit(actor, "user_create", input.username(), "Created user with roles: " + roles);
    return new User(id, actor.tenantId(), input.name(), input.username(), split(roles), true);
  }

  public void disableUser(User actor, String userId) {
    requireAdmin(actor);
    jdbc.update("UPDATE app_users SET enabled = FALSE WHERE tenant_id = ? AND id = ?", actor.tenantId(), userId);
    jdbc.update("DELETE FROM user_sessions WHERE user_id = ?", userId);
    audit(actor, "user_disable", userId, "Disabled user");
  }

  public void resetPassword(User actor, String userId, ResetPasswordRequest request) {
    requireAdmin(actor);
    String newPassword = request == null ? "" : request.newPassword();
    validatePassword(newPassword);
    int updated =
        jdbc.update(
            """
            UPDATE app_users
            SET password_hash = ?, force_password_change = TRUE, failed_login_count = 0,
                locked_until = NULL, password_changed_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND id = ?
            """,
            passwordEncoder.encode(newPassword),
            actor.tenantId(),
            userId);
    if (updated == 0) {
      throw new IllegalArgumentException("User not found");
    }
    jdbc.update("DELETE FROM user_sessions WHERE user_id = ?", userId);
    audit(actor, "user_password_reset", userId, "Reset password and forced password change");
  }

  public void changePassword(User actor, ChangePasswordRequest request) {
    String oldPassword = request == null ? "" : request.oldPassword();
    String newPassword = request == null ? "" : request.newPassword();
    validatePassword(newPassword);
    UserWithPassword user =
        jdbc.query(
                """
                SELECT id, tenant_id, name, username, password_hash, roles, force_password_change,
                       failed_login_count, locked_until
                FROM app_users
                WHERE id = ? AND tenant_id = ? AND enabled = TRUE
                """,
                (rs, rowNum) -> mapUserWithPassword(rs),
                actor.id(),
                actor.tenantId())
            .stream()
            .findFirst()
            .orElseThrow(() -> new UnauthorizedException("Invalid or expired token"));
    if (!matchesPassword(oldPassword, user.passwordHash)) {
      audit(actor, "password_change_failed", actor.username(), "Old password mismatch");
      throw new UnauthorizedException("Invalid old password");
    }
    jdbc.update(
        """
        UPDATE app_users
        SET password_hash = ?, force_password_change = FALSE, failed_login_count = 0,
            locked_until = NULL, password_changed_at = CURRENT_TIMESTAMP
        WHERE id = ?
        """,
        passwordEncoder.encode(newPassword),
        actor.id());
    audit(actor, "password_change", actor.username(), "Changed own password");
  }

  public void audit(User actor, String action, String target, String detail) {
    jdbc.update(
        """
        INSERT INTO audit_logs (id, tenant_id, actor_user_id, action, target, detail)
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        "audit_" + UUID.randomUUID().toString().substring(0, 12),
        actor.tenantId(),
        actor.id(),
        action,
        target,
        detail);
  }

  private static User mapUser(ResultSet rs) throws SQLException {
    return new User(
        rs.getString("id"),
        rs.getString("tenant_id"),
        rs.getString("name"),
        rs.getString("username"),
        split(rs.getString("roles")),
        rs.getBoolean("force_password_change"));
  }

  private static UserWithPassword mapUserWithPassword(ResultSet rs) throws SQLException {
    return new UserWithPassword(
        mapUser(rs),
        rs.getString("password_hash"),
        rs.getInt("failed_login_count"),
        rs.getTimestamp("locked_until") == null ? null : rs.getTimestamp("locked_until").toLocalDateTime());
  }

  private static List<String> split(String value) {
    if (value == null || value.isBlank()) {
      return List.of();
    }
    return Arrays.stream(value.split(",")).map(String::trim).filter(item -> !item.isBlank()).toList();
  }

  private static void requireAdmin(User actor) {
    if (!actor.roles().contains("admin") && !actor.roles().contains("owner")) {
      throw new UnauthorizedException("Admin role required");
    }
  }

  private boolean matchesPassword(String rawPassword, String storedHash) {
    if (isBcrypt(storedHash)) {
      return passwordEncoder.matches(rawPassword, storedHash);
    }
    return storedHash.equals(rawPassword);
  }

  private static boolean isBcrypt(String storedHash) {
    return storedHash != null && (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$"));
  }

  private void recordLoginFailure(User user, String username, int failedCount, boolean locked) {
    audit(user, "login_failed", username, "Failed login count=" + failedCount + (locked ? ", locked=true" : ""));
  }

  private static boolean isLocked(LocalDateTime lockedUntil) {
    return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
  }

  private static void validatePassword(String password) {
    if (password == null || password.length() < 8) {
      throw new IllegalArgumentException("Password must be at least 8 characters");
    }
  }

  private record UserWithPassword(
      User user, String passwordHash, int failedLoginCount, LocalDateTime lockedUntil) {}
}
