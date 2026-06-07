package com.salesintel.api;

public record ApiResponse<T>(boolean success, int code, String message, T data) {
  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(true, 200, "ok", data);
  }

  public static <T> ApiResponse<T> fail(int code, String message) {
    return new ApiResponse<>(false, code, message, null);
  }
}
