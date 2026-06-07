package com.salesintel.api;

import static com.salesintel.model.Models.AiSkill;
import static com.salesintel.model.Models.AiInvocation;

import com.salesintel.security.AuthContext;
import com.salesintel.service.AiService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {
  private final AiService aiService;

  public AiController(AiService aiService) {
    this.aiService = aiService;
  }

  @GetMapping("/skills")
  public ApiResponse<List<AiSkill>> skills() {
    return ApiResponse.ok(aiService.skills());
  }

  @PostMapping("/skills/{skillCode}/run")
  public ApiResponse<Map<String, Object>> runSkill(
      @PathVariable String skillCode, @RequestBody Map<String, Object> request) {
    return ApiResponse.ok(aiService.runSkill(AuthContext.requireUser(), skillCode, request));
  }

  @GetMapping("/invocations")
  public ApiResponse<List<AiInvocation>> invocations() {
    return ApiResponse.ok(aiService.invocations(AuthContext.requireUser()));
  }

  @PostMapping("/reports/sales")
  public ApiResponse<Map<String, Object>> report() {
    return ApiResponse.ok(aiService.report(AuthContext.requireUser()));
  }
}
