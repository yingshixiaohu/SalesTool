package com.salesintel.api;

import com.salesintel.model.Models.AuditLog;
import com.salesintel.model.Models.OutreachRecord;
import com.salesintel.model.Models.QuoteRecord;
import com.salesintel.model.Models.SavedRecord;
import com.salesintel.security.AuthContext;
import com.salesintel.service.QuoteService;
import com.salesintel.service.RecordService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/records")
public class RecordController {
  private final RecordService recordService;
  private final QuoteService quoteService;

  public RecordController(RecordService recordService, QuoteService quoteService) {
    this.recordService = recordService;
    this.quoteService = quoteService;
  }

  @GetMapping("/quotes")
  public ApiResponse<List<QuoteRecord>> quoteRecords() {
    return ApiResponse.ok(quoteService.quoteRecords(AuthContext.requireUser()));
  }

  @PostMapping("/outreach")
  public ApiResponse<SavedRecord> saveOutreach(@RequestBody OutreachRecord record) {
    return ApiResponse.ok(recordService.saveOutreach(AuthContext.requireUser(), record));
  }

  @GetMapping("/outreach")
  public ApiResponse<List<OutreachRecord>> outreachRecords() {
    return ApiResponse.ok(recordService.outreachRecords(AuthContext.requireUser()));
  }

  @GetMapping("/audit-logs")
  public ApiResponse<List<AuditLog>> auditLogs() {
    return ApiResponse.ok(recordService.auditLogs(AuthContext.requireUser()));
  }
}
