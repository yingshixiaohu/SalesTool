package com.salesintel.api;

import static com.salesintel.model.Models.ExportFile;
import static com.salesintel.model.Models.Inquiry;
import static com.salesintel.model.Models.PendingPricingItem;
import static com.salesintel.model.Models.PendingPricingUpdate;
import static com.salesintel.model.Models.QuoteRequest;
import static com.salesintel.model.Models.QuoteRule;
import static com.salesintel.model.Models.QuoteRecord;
import static com.salesintel.model.Models.QuoteSuggestion;
import static com.salesintel.model.Models.QuoteText;
import static com.salesintel.model.Models.QuoteTextRequest;
import static com.salesintel.model.Models.SavedRecord;

import com.salesintel.security.AuthContext;
import com.salesintel.service.QuoteService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/quote")
public class QuoteController {
  private final QuoteService quoteService;

  public QuoteController(QuoteService quoteService) {
    this.quoteService = quoteService;
  }

  @GetMapping("/inquiries")
  public ApiResponse<List<Inquiry>> inquiries() {
    return ApiResponse.ok(quoteService.inquiries(AuthContext.requireUser()));
  }

  @PostMapping("/inquiries")
  public ApiResponse<Inquiry> createInquiry(@RequestBody Inquiry inquiry) {
    return ApiResponse.ok(quoteService.createInquiry(AuthContext.requireUser(), inquiry));
  }

  @PostMapping("/inquiries/import")
  public ApiResponse<Inquiry> importInquiry(
      @RequestParam("file") MultipartFile file,
      @RequestParam(value = "customerCompany", required = false) String customerCompany,
      @RequestParam(value = "country", required = false) String country,
      @RequestParam(value = "source", required = false) String source,
      @RequestParam(value = "urgent", required = false, defaultValue = "false") boolean urgent,
      @RequestParam(value = "rawText", required = false) String rawText) {
    return ApiResponse.ok(
        quoteService.importInquiry(AuthContext.requireUser(), file, customerCompany, country, source, urgent, rawText));
  }

  @PostMapping("/inquiries/{id}/match-products")
  public ApiResponse<Inquiry> matchProducts(@PathVariable String id) {
    return ApiResponse.ok(quoteService.matchProducts(AuthContext.requireUser(), id));
  }

  @GetMapping("/pending-pricing")
  public ApiResponse<List<PendingPricingItem>> pendingPricing() {
    return ApiResponse.ok(quoteService.pendingPricing(AuthContext.requireUser()));
  }

  @PostMapping("/pending-pricing/{id}/resolve")
  public ApiResponse<PendingPricingItem> resolvePendingPricing(
      @PathVariable String id, @RequestBody PendingPricingUpdate update) {
    return ApiResponse.ok(quoteService.resolvePendingPricing(AuthContext.requireUser(), id, update));
  }

  @GetMapping("/quote-rule")
  public ApiResponse<QuoteRule> quoteRule() {
    return ApiResponse.ok(quoteService.quoteRule(AuthContext.requireUser()));
  }

  @PostMapping("/quote-rule")
  public ApiResponse<QuoteRule> saveQuoteRule(@RequestBody QuoteRule rule) {
    return ApiResponse.ok(quoteService.saveQuoteRule(AuthContext.requireUser(), rule));
  }

  @PostMapping("/inquiries/{id}/ai-quote")
  public ApiResponse<QuoteSuggestion> aiQuote(
      @PathVariable String id, @RequestBody(required = false) QuoteRequest request) {
    return ApiResponse.ok(quoteService.quoteSuggestion(AuthContext.requireUser(), id, request));
  }

  @PostMapping("/inquiries/{id}/quote-text")
  public ApiResponse<QuoteText> quoteText(
      @PathVariable String id, @RequestBody(required = false) QuoteTextRequest request) {
    return ApiResponse.ok(quoteService.quoteText(AuthContext.requireUser(), id, request));
  }

  @PostMapping("/inquiries/{id}/export-excel")
  public ApiResponse<ExportFile> exportExcel(@PathVariable String id) {
    return ApiResponse.ok(quoteService.exportExcel(AuthContext.requireUser(), id));
  }

  @PostMapping("/inquiries/{id}/quote-records")
  public ApiResponse<SavedRecord> saveRecord(@PathVariable String id) {
    return ApiResponse.ok(quoteService.saveQuoteRecord(AuthContext.requireUser(), id, "", true));
  }

  @GetMapping("/quote-records")
  public ApiResponse<List<QuoteRecord>> quoteRecords() {
    return ApiResponse.ok(quoteService.quoteRecords(AuthContext.requireUser()));
  }
}
