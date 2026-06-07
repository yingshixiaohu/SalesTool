package com.salesintel.service;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PublicSourceFetcher {
  public Optional<FetchedPage> fetch(String url) {
    return Optional.empty();
  }

  public List<FetchedPage> fetchEvidencePages(String url, int maxLinkedPages) {
    return List.of();
  }

  public List<FetchedPage> fetchEvidencePages(String url, int maxLinkedPages, ParseProfile profile) {
    return List.of();
  }

  public List<FetchedPage> previewEvidencePages(String url, ParseProfile profile, int maxItems) {
    return List.of();
  }

  public record ParseProfile(
      String id,
      String status,
      String listItemSelector,
      String companyNameSelector,
      String websiteSelector,
      String excerptSelector,
      String contactRegex,
      int minExpectedItems) {}

  public record FetchedPage(
      String url, String title, String excerpt, String contactSource, List<String> sameOriginLinks) {}
}
