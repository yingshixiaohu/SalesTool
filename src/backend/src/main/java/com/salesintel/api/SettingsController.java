package com.salesintel.api;

import static com.salesintel.model.Models.AiSettings;
import static com.salesintel.model.Models.PersonalSettings;

import com.salesintel.security.AuthContext;
import com.salesintel.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {
  private final SettingsService settingsService;

  public SettingsController(SettingsService settingsService) {
    this.settingsService = settingsService;
  }

  @GetMapping("/personal")
  public ApiResponse<PersonalSettings> personalSettings() {
    return ApiResponse.ok(settingsService.personalSettings(AuthContext.requireUser()));
  }

  @PutMapping("/personal")
  public ApiResponse<PersonalSettings> savePersonalSettings(@RequestBody PersonalSettings settings) {
    return ApiResponse.ok(settingsService.savePersonalSettings(AuthContext.requireUser(), settings));
  }

  @GetMapping("/ai-model")
  public ApiResponse<AiSettings> aiSettings() {
    return ApiResponse.ok(settingsService.aiSettings(AuthContext.requireUser()));
  }

  @PutMapping("/ai-model")
  public ApiResponse<AiSettings> saveAiSettings(@RequestBody AiSettings settings) {
    return ApiResponse.ok(settingsService.saveAiSettings(AuthContext.requireUser(), settings));
  }
}
