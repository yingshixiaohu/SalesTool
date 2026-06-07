package com.salesintel.api;

import com.salesintel.model.Models.User;
import com.salesintel.model.Models.ResetPasswordRequest;
import com.salesintel.security.AuthContext;
import com.salesintel.service.AuthService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
  private final AuthService authService;

  public UserController(AuthService authService) {
    this.authService = authService;
  }

  @GetMapping
  public ApiResponse<List<User>> users() {
    return ApiResponse.ok(authService.listUsers(AuthContext.requireUser()));
  }

  @PostMapping
  public ApiResponse<User> create(@RequestBody User user) {
    return ApiResponse.ok(authService.createUser(AuthContext.requireUser(), user));
  }

  @DeleteMapping("/{userId}")
  public ApiResponse<Boolean> disable(@PathVariable String userId) {
    authService.disableUser(AuthContext.requireUser(), userId);
    return ApiResponse.ok(true);
  }

  @PostMapping("/{userId}/reset-password")
  public ApiResponse<Boolean> resetPassword(
      @PathVariable String userId, @RequestBody ResetPasswordRequest request) {
    authService.resetPassword(AuthContext.requireUser(), userId, request);
    return ApiResponse.ok(true);
  }
}
