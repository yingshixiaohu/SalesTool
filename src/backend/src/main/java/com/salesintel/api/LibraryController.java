package com.salesintel.api;

import com.salesintel.model.Models.CatalogImportResult;
import com.salesintel.model.Models.LeadEvidencePage;
import com.salesintel.model.Models.Product;
import com.salesintel.model.Models.SourceDiscoveryJob;
import com.salesintel.model.Models.SourceDiscoveryRequest;
import com.salesintel.model.Models.SourceFetchJob;
import com.salesintel.model.Models.SourceHealthSummary;
import com.salesintel.model.Models.SourceItem;
import com.salesintel.model.Models.SourceLibrary;
import com.salesintel.model.Models.SourceParsePreview;
import com.salesintel.model.Models.SourceParseProfile;
import com.salesintel.model.Models.SourceParseProfileRequest;
import com.salesintel.model.Models.SourceRefreshResult;
import com.salesintel.model.Models.SourceSearchDiagnostics;
import com.salesintel.model.Models.SourceUpsertRequest;
import com.salesintel.model.Models.SourceValidationResult;
import com.salesintel.security.AuthContext;
import com.salesintel.service.LibraryService;
import com.salesintel.service.SourceDiscoveryService;
import com.salesintel.service.SourceParseProfileService;
import com.salesintel.service.SourceSearchClient;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/library")
public class LibraryController {
  private final LibraryService libraryService;
  private final SourceDiscoveryService sourceDiscoveryService;
  private final SourceParseProfileService sourceParseProfileService;
  private final SourceSearchClient sourceSearchClient;

  public LibraryController(
      LibraryService libraryService,
      SourceDiscoveryService sourceDiscoveryService,
      SourceParseProfileService sourceParseProfileService,
      SourceSearchClient sourceSearchClient) {
    this.libraryService = libraryService;
    this.sourceDiscoveryService = sourceDiscoveryService;
    this.sourceParseProfileService = sourceParseProfileService;
    this.sourceSearchClient = sourceSearchClient;
  }

  @GetMapping("/products")
  public ApiResponse<List<Product>> products() {
    return ApiResponse.ok(libraryService.products(AuthContext.requireUser()));
  }

  @PostMapping("/products/import")
  public ApiResponse<CatalogImportResult> importProducts(@RequestParam("file") MultipartFile file) {
    return ApiResponse.ok(libraryService.importProducts(AuthContext.requireUser(), file));
  }

  @GetMapping("/sources")
  public ApiResponse<SourceLibrary> sources() {
    return ApiResponse.ok(libraryService.sourceLibrary(AuthContext.requireUser()));
  }

  @PostMapping("/source-discovery-jobs")
  public ApiResponse<SourceDiscoveryJob> createSourceDiscoveryJob(@RequestBody SourceDiscoveryRequest request) {
    return ApiResponse.ok(sourceDiscoveryService.createJob(AuthContext.requireUser(), request));
  }

  @GetMapping("/source-discovery-jobs")
  public ApiResponse<List<SourceDiscoveryJob>> sourceDiscoveryJobs() {
    return ApiResponse.ok(sourceDiscoveryService.jobs(AuthContext.requireUser()));
  }

  @GetMapping("/source-search-diagnostics")
  public ApiResponse<SourceSearchDiagnostics> sourceSearchDiagnostics() {
    AuthContext.requireUser();
    return ApiResponse.ok(sourceSearchClient.diagnostics());
  }

  @PostMapping("/sources")
  public ApiResponse<SourceItem> createSource(@RequestBody SourceUpsertRequest request) {
    return ApiResponse.ok(libraryService.createSource(AuthContext.requireUser(), request));
  }

  @PutMapping("/sources/{sourceId}")
  public ApiResponse<SourceItem> updateSource(
      @PathVariable String sourceId, @RequestBody SourceUpsertRequest request) {
    return ApiResponse.ok(libraryService.updateSource(AuthContext.requireUser(), sourceId, request));
  }

  @DeleteMapping("/sources/{sourceId}")
  public ApiResponse<SourceItem> disableSource(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.disableSource(AuthContext.requireUser(), sourceId));
  }

  @PostMapping("/sources/{sourceId}/refresh")
  public ApiResponse<SourceRefreshResult> refreshSource(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.refreshSource(AuthContext.requireUser(), sourceId));
  }

  @PostMapping("/sources/{sourceId}/parse-profile")
  public ApiResponse<SourceParseProfile> saveParseProfile(
      @PathVariable String sourceId, @RequestBody SourceParseProfileRequest request) {
    return ApiResponse.ok(sourceParseProfileService.saveProfile(AuthContext.requireUser(), sourceId, request));
  }

  @GetMapping("/sources/{sourceId}/parse-profiles")
  public ApiResponse<List<SourceParseProfile>> parseProfiles(@PathVariable String sourceId) {
    return ApiResponse.ok(sourceParseProfileService.profiles(AuthContext.requireUser(), sourceId));
  }

  @PostMapping("/sources/{sourceId}/parse-preview")
  public ApiResponse<SourceParsePreview> parsePreview(@PathVariable String sourceId) {
    return ApiResponse.ok(sourceParseProfileService.preview(AuthContext.requireUser(), sourceId));
  }

  @PostMapping("/sources/{sourceId}/validate")
  public ApiResponse<SourceValidationResult> validateSource(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.validateSource(AuthContext.requireUser(), sourceId));
  }

  @PostMapping("/sources/{sourceId}/promote")
  public ApiResponse<SourceItem> promote(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.promoteCandidate(AuthContext.requireUser(), sourceId));
  }

  @GetMapping("/sources/{sourceId}/fetch-jobs")
  public ApiResponse<List<SourceFetchJob>> sourceFetchJobs(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.sourceFetchJobs(AuthContext.requireUser(), sourceId));
  }

  @GetMapping("/sources/{sourceId}/evidence-pages")
  public ApiResponse<List<LeadEvidencePage>> sourceEvidencePages(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.sourceEvidencePages(AuthContext.requireUser(), sourceId));
  }

  @GetMapping("/sources/{sourceId}/health")
  public ApiResponse<SourceHealthSummary> sourceHealth(@PathVariable String sourceId) {
    return ApiResponse.ok(libraryService.sourceHealth(AuthContext.requireUser(), sourceId));
  }
}
