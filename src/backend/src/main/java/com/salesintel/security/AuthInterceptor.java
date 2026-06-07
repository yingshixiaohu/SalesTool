package com.salesintel.security;

import com.salesintel.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
  private final AuthService authService;

  public AuthInterceptor(AuthService authService) {
    this.authService = authService;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      return true;
    }
    var user = authService.requireByToken(request.getHeader("Authorization"));
    AuthContext.set(user);
    if (user.forcePasswordChange() && !isPasswordChangeAllowed(request)) {
      throw new UnauthorizedException("Please change password before using business APIs");
    }
    return true;
  }

  private boolean isPasswordChangeAllowed(HttpServletRequest request) {
    String path = request.getRequestURI();
    return path.equals("/api/auth/me")
        || path.equals("/api/auth/change-password")
        || path.equals("/api/auth/logout");
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    AuthContext.clear();
  }
}
