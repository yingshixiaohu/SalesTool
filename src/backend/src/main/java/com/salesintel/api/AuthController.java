package com.salesintel.api;

import static com.salesintel.model.Models.LoginRequest;
import static com.salesintel.model.Models.LoginResponse;
import static com.salesintel.model.Models.ChangePasswordRequest;
import static com.salesintel.model.Models.User;

import com.salesintel.security.AuthContext;
import com.salesintel.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/login")
  public ApiResponse<LoginResponse> login(@RequestBody LoginRequest request) {
    return ApiResponse.ok(authService.login(request));
  }

  @PostMapping("/logout")
  public ApiResponse<Boolean> logout(HttpServletRequest request) {
    authService.logout(request.getHeader("Authorization"));
    return ApiResponse.ok(true);
  }

  @PostMapping("/change-password")
  public ApiResponse<Boolean> changePassword(@RequestBody ChangePasswordRequest request) {
    authService.changePassword(AuthContext.requireUser(), request);
    return ApiResponse.ok(true);
  }

  @GetMapping("/me")
  public ApiResponse<User> me() {
    return ApiResponse.ok(AuthContext.requireUser());
  }
}
