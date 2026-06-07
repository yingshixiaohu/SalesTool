package com.salesintel.security;

import com.salesintel.model.Models.User;

public final class AuthContext {
  private static final ThreadLocal<User> CURRENT = new ThreadLocal<>();

  private AuthContext() {}

  public static void set(User user) {
    CURRENT.set(user);
  }

  public static User requireUser() {
    User user = CURRENT.get();
    if (user == null) {
      throw new UnauthorizedException("Login required");
    }
    return user;
  }

  public static void clear() {
    CURRENT.remove();
  }
}
