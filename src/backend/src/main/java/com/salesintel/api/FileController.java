package com.salesintel.api;

import com.salesintel.security.AuthContext;
import com.salesintel.service.QuoteService;
import com.salesintel.service.QuoteService.ExportedFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
public class FileController {
  private final QuoteService quoteService;

  public FileController(QuoteService quoteService) {
    this.quoteService = quoteService;
  }

  @GetMapping("/{fileId}/download")
  public ResponseEntity<byte[]> download(@PathVariable String fileId) {
    ExportedFile file = quoteService.file(AuthContext.requireUser(), fileId);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.contentType()))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(file.fileName()).build().toString())
        .body(file.content());
  }
}
