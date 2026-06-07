package com.salesintel;

import static org.assertj.core.api.Assertions.assertThat;

import com.salesintel.service.PublicSourceFetcher;
import org.junit.jupiter.api.Test;

class PublicSourceFetcherConnectorTests {
  @Test
  void communityEditionFetcherDoesNotBundleCommercialConnectors() {
    PublicSourceFetcher fetcher = new PublicSourceFetcher();

    assertThat(fetcher.fetchEvidencePages("https://example.com", 5)).isEmpty();
  }
}
