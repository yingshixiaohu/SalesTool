package com.salesintel.api;

import static com.salesintel.model.Models.DiscoveryRequest;
import static com.salesintel.model.Models.DiscoveryResponse;
import static com.salesintel.model.Models.DiscoveryRun;
import static com.salesintel.model.Models.ExportFile;
import static com.salesintel.model.Models.Lead;
import static com.salesintel.model.Models.LeadFeedback;
import static com.salesintel.model.Models.LeadFeedbackRequest;
import static com.salesintel.model.Models.LeadFollowUp;
import static com.salesintel.model.Models.LeadFollowUpRequest;
import static com.salesintel.model.Models.LeadProfileDictionaries;
import static com.salesintel.model.Models.LeadReviewUpdate;
import static com.salesintel.model.Models.ProductDictionaries;
import static com.salesintel.model.Models.ProductProfile;
import static com.salesintel.model.Models.ProductTerm;
import static com.salesintel.model.Models.ProductTermRequest;

import com.salesintel.security.AuthContext;
import com.salesintel.service.LeadDictionaryService;
import com.salesintel.service.LeadService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lead")
public class LeadController {
  private final LeadService leadService;
  private final LeadDictionaryService leadDictionaryService;

  public LeadController(LeadService leadService, LeadDictionaryService leadDictionaryService) {
    this.leadService = leadService;
    this.leadDictionaryService = leadDictionaryService;
  }

  @GetMapping("/profile-dictionaries")
  public ApiResponse<LeadProfileDictionaries> dictionaries() {
    return ApiResponse.ok(leadDictionaryService.dictionaries(AuthContext.requireUser()));
  }

  @GetMapping("/product-dictionaries")
  public ApiResponse<ProductDictionaries> productDictionaries() {
    return ApiResponse.ok(leadDictionaryService.productDictionaries(AuthContext.requireUser()));
  }

  @PostMapping("/product-terms")
  public ApiResponse<ProductTerm> saveProductTerm(@RequestBody ProductTermRequest request) {
    return ApiResponse.ok(leadDictionaryService.saveProductTerm(AuthContext.requireUser(), request));
  }

  @GetMapping("/profiles")
  public ApiResponse<List<ProductProfile>> profiles() {
    return ApiResponse.ok(leadService.profiles(AuthContext.requireUser()));
  }

  @PostMapping("/profiles")
  public ApiResponse<ProductProfile> saveProfile(@RequestBody ProductProfile profile) {
    return ApiResponse.ok(leadService.saveProfile(AuthContext.requireUser(), profile));
  }

  @PostMapping("/discovery-runs")
  public ApiResponse<DiscoveryResponse> createRun(@RequestBody DiscoveryRequest request) {
    return ApiResponse.ok(leadService.createRun(AuthContext.requireUser(), request));
  }

  @GetMapping("/discovery-runs/{runId}")
  public ApiResponse<DiscoveryRun> getRun(@PathVariable String runId) {
    return ApiResponse.ok(leadService.getRun(AuthContext.requireUser(), runId));
  }

  @PostMapping("/discovery-runs/{runId}/export")
  public ApiResponse<ExportFile> export(@PathVariable String runId) {
    return ApiResponse.ok(leadService.exportLeads(AuthContext.requireUser(), runId));
  }

  @PostMapping("/leads/{leadId}/convert-inquiry")
  public ApiResponse<Map<String, String>> convert(@PathVariable String leadId) {
    return ApiResponse.ok(Map.of("inquiryId", leadService.convertLead(AuthContext.requireUser(), leadId)));
  }

  @PostMapping("/leads/{leadId}/status")
  public ApiResponse<Lead> updateStatus(@PathVariable String leadId, @RequestBody LeadReviewUpdate update) {
    return ApiResponse.ok(leadService.updateLeadStatus(AuthContext.requireUser(), leadId, update));
  }

  @PostMapping("/leads/{leadId}/feedback")
  public ApiResponse<LeadFeedback> feedback(@PathVariable String leadId, @RequestBody LeadFeedbackRequest request) {
    return ApiResponse.ok(leadService.saveFeedback(AuthContext.requireUser(), leadId, request));
  }

  @PostMapping("/leads/{leadId}/follow-ups")
  public ApiResponse<LeadFollowUp> addFollowUp(
      @PathVariable String leadId, @RequestBody LeadFollowUpRequest request) {
    return ApiResponse.ok(leadService.addFollowUp(AuthContext.requireUser(), leadId, request));
  }

  @GetMapping("/leads/{leadId}/follow-ups")
  public ApiResponse<List<LeadFollowUp>> leadFollowUps(@PathVariable String leadId) {
    return ApiResponse.ok(leadService.leadFollowUps(AuthContext.requireUser(), leadId));
  }

  @GetMapping("/follow-ups")
  public ApiResponse<List<LeadFollowUp>> followUps() {
    return ApiResponse.ok(leadService.followUps(AuthContext.requireUser()));
  }
}
