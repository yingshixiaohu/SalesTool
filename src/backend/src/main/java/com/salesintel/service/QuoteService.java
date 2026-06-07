package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.margin;
import static com.salesintel.service.DataSupport.money;
import static com.salesintel.service.DataSupport.valueOrDefault;

import com.salesintel.model.Models.ExportFile;
import com.salesintel.model.Models.Inquiry;
import com.salesintel.model.Models.InquiryItem;
import com.salesintel.model.Models.PendingPricingItem;
import com.salesintel.model.Models.PendingPricingUpdate;
import com.salesintel.model.Models.QuoteRule;
import com.salesintel.model.Models.QuoteRecord;
import com.salesintel.model.Models.QuoteRequest;
import com.salesintel.model.Models.QuoteSuggestion;
import com.salesintel.model.Models.QuoteText;
import com.salesintel.model.Models.QuoteTextRequest;
import com.salesintel.model.Models.SavedRecord;
import com.salesintel.model.Models.User;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class QuoteService {
  private final JdbcTemplate jdbc;
  private final AuthService authService;
  private final AiService aiService;
  private final ExchangeRateService exchangeRateService;
  private final ExportFileStorage exportFileStorage;

  public QuoteService(
      JdbcTemplate jdbc,
      AuthService authService,
      AiService aiService,
      ExchangeRateService exchangeRateService,
      ExportFileStorage exportFileStorage) {
    this.jdbc = jdbc;
    this.authService = authService;
    this.aiService = aiService;
    this.exchangeRateService = exchangeRateService;
    this.exportFileStorage = exportFileStorage;
  }

  public List<Inquiry> inquiries(User user) {
    return jdbc.query(
        """
        SELECT id, customer_company, country, source, status, urgent, raw_text
        FROM inquiries
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) -> mapInquiry(user, rs),
        user.tenantId(),
        user.id());
  }

  public Inquiry createInquiry(User user, Inquiry input) {
    String inquiryId = id("inq");
    jdbc.update(
        """
        INSERT INTO inquiries (id, tenant_id, owner_user_id, customer_company, country, source, status, urgent, raw_text, source_context)
        VALUES (?, ?, ?, ?, ?, ?, 'pending_quote', ?, ?, '')
        """,
        inquiryId,
        user.tenantId(),
        user.id(),
        valueOrDefault(input.customerCompany(), "New Customer"),
        valueOrDefault(input.country(), "Unknown"),
        valueOrDefault(input.source(), "manual"),
        input.urgent(),
        valueOrDefault(input.rawText(), "Manual inquiry"));
    if (input.items() == null || input.items().isEmpty()) {
      List<ParsedInquiryItem> parsedItems = parseInquiryItems(input.rawText());
      if (parsedItems.isEmpty()) {
        addItem(inquiryId, "UNMATCHED-SKU", 1);
      } else {
        for (ParsedInquiryItem item : parsedItems) {
          addItem(inquiryId, item.sku(), item.quantity());
        }
      }
    } else {
      for (InquiryItem item : input.items()) {
        addItem(inquiryId, item.sku(), item.quantity());
      }
    }
    authService.audit(user, "inquiry_create", inquiryId, "Created inquiry");
    return findInquiry(user, inquiryId);
  }

  public Inquiry importInquiry(
      User user,
      MultipartFile file,
      String customerCompany,
      String country,
      String source,
      boolean urgent,
      String rawText) {
    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("询盘 Excel 文件不能为空");
    }
    List<ParsedInquiryItem> parsedItems = readInquiryRows(file);
    if (parsedItems.isEmpty()) {
      throw new IllegalArgumentException("未在 Excel 中识别到产品型号和数量，请检查列名是否包含 型号/SKU/Model 与 数量/Qty");
    }
    String itemSummary =
        parsedItems.stream()
            .map(item -> item.sku() + " x " + item.quantity())
            .reduce("", (left, right) -> left + (left.isBlank() ? "" : "\n") + right);
    String fileName = file.getOriginalFilename() == null ? "Excel询盘" : file.getOriginalFilename();
    Inquiry inquiry =
        new Inquiry(
            null,
            valueOrDefault(customerCompany, "Excel Inquiry Buyer"),
            valueOrDefault(country, "Unknown"),
            valueOrDefault(source, "excel_import"),
            "pending_quote",
            urgent,
            valueOrDefault(rawText, "客户 Excel 询盘：" + fileName + "\n" + itemSummary),
            parsedItems.stream()
                .map(item -> new InquiryItem(item.sku(), item.quantity(), null, null, null, "pending_match"))
                .toList());
    Inquiry created = createInquiry(user, inquiry);
    authService.audit(user, "inquiry_import_excel", created.id(), "Imported inquiry Excel " + fileName);
    return created;
  }

  public Inquiry matchProducts(User user, String inquiryId) {
    requireInquiry(user, inquiryId);
    List<ItemRow> rows =
        jdbc.query(
            "SELECT id, sku, quantity FROM inquiry_items WHERE inquiry_id = ?",
            (rs, rowNum) -> new ItemRow(rs.getString("id"), rs.getString("sku"), rs.getInt("quantity")),
            inquiryId);
    for (ItemRow item : rows) {
      jdbc.query(
              """
              SELECT cost_usd FROM product_catalog
              WHERE tenant_id = ? AND owner_user_id = ? AND sku = ?
              """,
              (rs, rowNum) -> rs.getBigDecimal("cost_usd"),
              user.tenantId(),
              user.id(),
              item.sku())
          .stream()
          .findFirst()
          .ifPresentOrElse(
              cost -> {
                BigDecimal price = money(cost.multiply(new BigDecimal("1.20")));
                jdbc.update(
                    """
                    UPDATE inquiry_items
                    SET cost_usd = ?, suggested_price_usd = ?, margin = ?, status = 'matched'
                    WHERE id = ?
                    """,
                    cost,
                    price,
                    margin(cost, price),
                    item.id());
              },
              () -> createPendingPricing(user, inquiryId, item));
    }
    return findInquiry(user, inquiryId);
  }

  public List<PendingPricingItem> pendingPricing(User user) {
    return jdbc.query(
        """
        SELECT id, inquiry_id, sku, quantity, status, requested_at,
               cost_usd, currency, supplier, valid_until, note, resolved_at
        FROM pending_pricing
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY requested_at DESC
        """,
        (rs, rowNum) ->
            new PendingPricingItem(
                rs.getString("id"),
                rs.getString("inquiry_id"),
                rs.getString("sku"),
                rs.getInt("quantity"),
                rs.getString("status"),
                rs.getTimestamp("requested_at").toLocalDateTime(),
                rs.getBigDecimal("cost_usd"),
                rs.getString("currency"),
                rs.getString("supplier"),
                rs.getTimestamp("valid_until") == null ? null : rs.getTimestamp("valid_until").toLocalDateTime(),
                rs.getString("note"),
                rs.getTimestamp("resolved_at") == null ? null : rs.getTimestamp("resolved_at").toLocalDateTime()),
        user.tenantId(),
        user.id());
  }

  public PendingPricingItem resolvePendingPricing(User user, String pendingId, PendingPricingUpdate update) {
    PendingPricingItem item =
        pendingPricing(user).stream()
            .filter(row -> row.id().equals(pendingId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Pending pricing item not found"));
    BigDecimal cost = money(update.costUsd());
    String currency = valueOrDefault(update.currency(), "USD");
    LocalDateTime validUntil =
        update.validUntil() == null || update.validUntil().isBlank()
            ? null
            : LocalDateTime.parse(update.validUntil() + "T00:00:00");
    jdbc.update(
        """
        UPDATE pending_pricing
        SET cost_usd = ?, currency = ?, supplier = ?, valid_until = ?, note = ?,
            status = 'resolved', resolved_at = CURRENT_TIMESTAMP
        WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
        """,
        cost,
        currency,
        valueOrDefault(update.supplier(), ""),
        validUntil,
        valueOrDefault(update.note(), ""),
        user.tenantId(),
        user.id(),
        pendingId);
    jdbc.update(
        """
        UPDATE inquiry_items
        SET cost_usd = ?, suggested_price_usd = ?, margin = ?, status = 'matched'
        WHERE inquiry_id = ? AND sku = ?
        """,
        cost,
        priceFromMargin(cost, quoteRule(user).targetMargin()),
        margin(cost, priceFromMargin(cost, quoteRule(user).targetMargin())),
        item.inquiryId(),
        item.sku());
    if (update.updateProductCatalog()) {
      upsertProductFromPending(user, item.sku(), cost, currency, valueOrDefault(update.supplier(), ""));
    }
    authService.audit(user, "pending_pricing_resolve", pendingId, "Resolved pending pricing for " + item.sku());
    return pendingPricing(user).stream().filter(row -> row.id().equals(pendingId)).findFirst().orElseThrow();
  }

  public QuoteRule quoteRule(User user) {
    return jdbc.query(
            """
            SELECT id, min_margin, target_margin, deal_margin, exchange_rate_buffer, country_adjustment,
                   customer_type, customer_adjustment, quantity_discount, special_brand_rules, updated_at
            FROM quote_rules
            WHERE tenant_id = ? AND owner_user_id = ?
            """,
            (rs, rowNum) ->
                new QuoteRule(
                    rs.getString("id"),
                    rs.getBigDecimal("min_margin"),
                    rs.getBigDecimal("target_margin"),
                    rs.getBigDecimal("deal_margin"),
                    rs.getBigDecimal("exchange_rate_buffer"),
                    rs.getBigDecimal("country_adjustment"),
                    rs.getString("customer_type"),
                    rs.getBigDecimal("customer_adjustment"),
                    rs.getBigDecimal("quantity_discount"),
                    rs.getString("special_brand_rules"),
                    rs.getTimestamp("updated_at").toLocalDateTime()),
            user.tenantId(),
            user.id())
        .stream()
        .findFirst()
        .orElseGet(() -> createDefaultQuoteRule(user));
  }

  public QuoteRule saveQuoteRule(User user, QuoteRule rule) {
    QuoteRule existing = quoteRule(user);
    jdbc.update(
        """
        UPDATE quote_rules
        SET min_margin = ?, target_margin = ?, deal_margin = ?, exchange_rate_buffer = ?,
            country_adjustment = ?, customer_type = ?, customer_adjustment = ?,
            quantity_discount = ?, special_brand_rules = ?, updated_at = CURRENT_TIMESTAMP
        WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
        """,
        nvl(rule.minMargin(), existing.minMargin()),
        nvl(rule.targetMargin(), existing.targetMargin()),
        nvl(rule.dealMargin(), existing.dealMargin()),
        nvl(rule.exchangeRateBuffer(), existing.exchangeRateBuffer()),
        nvl(rule.countryAdjustment(), existing.countryAdjustment()),
        valueOrDefault(rule.customerType(), existing.customerType()),
        nvl(rule.customerAdjustment(), existing.customerAdjustment()),
        nvl(rule.quantityDiscount(), existing.quantityDiscount()),
        valueOrDefault(rule.specialBrandRules(), existing.specialBrandRules()),
        user.tenantId(),
        user.id(),
        existing.id());
    authService.audit(user, "quote_rule_save", existing.id(), "Saved quote rule");
    return quoteRule(user);
  }

  public QuoteSuggestion quoteSuggestion(User user, String inquiryId, QuoteRequest request) {
    Inquiry inquiry = matchProducts(user, inquiryId);
    BigDecimal costTotal =
        inquiry.items().stream()
            .filter(item -> item.costUsd() != null)
            .map(item -> item.costUsd().multiply(BigDecimal.valueOf(item.quantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    QuoteRule rule = quoteRule(user);
    BigDecimal conservative = priceFromMargin(costTotal, rule.targetMargin().add(rule.countryAdjustment()).add(rule.customerAdjustment()).add(rule.exchangeRateBuffer()));
    BigDecimal target = priceFromMargin(costTotal, rule.targetMargin().add(rule.countryAdjustment()).add(rule.customerAdjustment()).subtract(rule.quantityDiscount()));
    BigDecimal deal = priceFromMargin(costTotal, rule.dealMargin().add(rule.exchangeRateBuffer()).subtract(rule.quantityDiscount()));
    BigDecimal minAllowed = priceFromMargin(costTotal, rule.minMargin());
    if (deal.compareTo(minAllowed) < 0) {
      deal = minAllowed;
    }
    Map<String, BigDecimal> prices = new LinkedHashMap<>();
    prices.put("conservative", conservative);
    prices.put("target", target);
    prices.put("deal", deal);
    Map<String, BigDecimal> margins = new LinkedHashMap<>();
    margins.put("conservative", margin(costTotal, conservative));
    margins.put("target", margin(costTotal, target));
    margins.put("deal", margin(costTotal, deal));
    List<String> risks =
        inquiry.items().stream().anyMatch(item -> "pending_pricing".equals(item.status()))
            ? List.of("仍有产品未确认成本，正式导出前必须人工确认")
            : List.of("报价由 AI 辅助生成，发送前仍需人工复核");
    QuoteSuggestion suggestion =
        new QuoteSuggestion(
            id("qs"),
            "generated",
            prices,
            "USD",
            margins,
            List.of("product_catalog", "pricing_rule", "exchange_rate", "customer_country", "manual_review"),
            risks,
            request == null || request.requireManualConfirmation());
    aiService.recordInvocation(
        user,
        "quote_suggestion",
        inquiryId,
        "quote input: " + inquiry.customerCompany(),
        "target=" + target + ", deal=" + deal,
        680);
    return suggestion;
  }

  public QuoteText quoteText(User user, String inquiryId) {
    return quoteText(user, inquiryId, null);
  }

  public QuoteText quoteText(User user, String inquiryId, QuoteTextRequest request) {
    Inquiry inquiry = matchProducts(user, inquiryId);
    QuoteSuggestion suggestion = quoteSuggestion(user, inquiryId, new QuoteRequest("balanced", true));
    String itemLines =
        inquiry.items().stream()
            .map(
                item ->
                    "- "
                        + item.sku()
                        + " x"
                        + item.quantity()
                        + ": "
                        + (item.suggestedPriceUsd() == null
                            ? "cost pending, please confirm before quoting"
                            : "suggested USD " + item.suggestedPriceUsd()))
            .reduce("", (left, right) -> left + right + "\n");
    String template = valueOrDefault(request == null ? null : request.template(), "standard").toLowerCase(Locale.ROOT);
    String signature = valueOrDefault(request == null ? null : request.salesSignature(), "");
    String deliveryNote = valueOrDefault(request == null ? null : request.deliveryNote(), "Lead time and stock must be confirmed before final offer.");
    String text;
    if ("whatsapp".equals(template)) {
      text =
          """
          Hi %s, here is the quick quote draft for manual review:
          %sTarget offer: USD %s. Deal floor: USD %s.
          %s
          manual confirmation is required before sending or committing stock/price.
          %s
          """
              .formatted(
                  inquiry.customerCompany(),
                  itemLines,
                  suggestion.prices().get("target"),
                  suggestion.prices().get("deal"),
                  deliveryNote,
                  signature);
    } else if ("email".equals(template)) {
      text =
          """
          Subject: Quotation draft for %s

          Hello %s,

          Please find the quotation draft below for your review:
          %s
          Recommended target offer: USD %s.
          Conservative offer: USD %s.
          Deal-closing floor: USD %s.

          %s

          This quote is AI-assisted and requires final manual confirmation before sending.

          %s
          """
              .formatted(
                  inquiry.customerCompany(),
                  inquiry.customerCompany(),
                  itemLines,
                  suggestion.prices().get("target"),
                  suggestion.prices().get("conservative"),
                  suggestion.prices().get("deal"),
                  deliveryNote,
                  signature);
    } else {
      text =
          """
          Hello %s,

          Quoted items:
          %s
          Based on the current product cost, availability and exchange-rate snapshot, the recommended target offer is USD %s.
          The conservative offer is USD %s and the deal-closing floor is USD %s.

          %s

          Please note this quote is AI-assisted and requires final manual confirmation before sending.
          %s
          """
              .formatted(
                  inquiry.customerCompany(),
                  itemLines,
                  suggestion.prices().get("target"),
                  suggestion.prices().get("conservative"),
                  suggestion.prices().get("deal"),
                  deliveryNote,
                  signature);
    }
    return new QuoteText(text);
  }

  public ExportFile exportExcel(User user, String inquiryId) {
    Inquiry inquiry = matchProducts(user, inquiryId);
    assertQuoteSafe(inquiry);
    QuoteText quoteText = quoteText(user, inquiryId, null);
    String fileId = id("file");
    byte[] content = createWorkbook(inquiry, quoteText.text());
    String fileName = "quotation-" + inquiryId + ".xlsx";
    exportFileStorage.save(
        user, fileId, fileName, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", content);
    saveQuoteRecord(user, inquiryId, quoteText.text(), true, fileId);
    authService.audit(user, "quote_export", inquiryId, "Exported Excel quote " + fileId);
    return new ExportFile(fileId, "/api/files/" + fileId + "/download");
  }

  public ExportedFile file(User user, String fileId) {
    try {
      ExportedFile file = exportFileStorage.file(user, fileId);
      authService.audit(user, "file_download", fileId, "Downloaded exported quote file");
      return file;
    } catch (IllegalArgumentException exception) {
      authService.audit(user, "file_download_denied", fileId, "Download denied or file not found");
      throw exception;
    }
  }

  public SavedRecord saveQuoteRecord(User user, String inquiryId, String quoteTextContent, boolean manualConfirmed) {
    return saveQuoteRecord(user, inquiryId, quoteTextContent, manualConfirmed, "");
  }

  private SavedRecord saveQuoteRecord(
      User user, String inquiryId, String quoteTextContent, boolean manualConfirmed, String fileId) {
    QuoteSuggestion suggestion = quoteSuggestion(user, inquiryId, new QuoteRequest("balanced", true));
    Inquiry inquiry = findInquiry(user, inquiryId);
    assertQuoteSafe(inquiry);
    QuoteRule rule = quoteRule(user);
    ExchangeRateService.RateSnapshot rateSnapshot = exchangeRateService.currentUsdCny();
    String recordId = id("qr");
    jdbc.update(
        """
        INSERT INTO quote_records (id, tenant_id, owner_user_id, inquiry_id, customer_company, currency, exchange_rate,
                                   exchange_rate_source, exchange_rate_fetched_at,
                                   template, quote_text, rule_snapshot, cost_snapshot,
                                   ai_suggestion, manual_confirmed, file_id)
        VALUES (?, ?, ?, ?, ?, 'USD', ?, ?, ?, 'standard_export', ?, ?, ?, ?, ?, ?)
        """,
        recordId,
        user.tenantId(),
        user.id(),
        inquiryId,
        inquiry.customerCompany(),
        rateSnapshot.rate(),
        rateSnapshot.source(),
        rateSnapshot.fetchedAt(),
        valueOrDefault(quoteTextContent, quoteText(user, inquiryId, null).text()),
        ruleSnapshot(rule),
        costSnapshot(inquiry),
        "target=" + suggestion.prices().get("target") + ", risks=" + suggestion.risks(),
        manualConfirmed,
        fileId == null ? "" : fileId);
    authService.audit(user, "quote_record_save", inquiryId, "Saved quote record " + recordId);
    return new SavedRecord(recordId);
  }

  private void assertQuoteSafe(Inquiry inquiry) {
    List<String> unsafeSkus =
        inquiry.items().stream()
            .filter(
                item ->
                    item.costUsd() == null
                        || "pending_pricing".equals(item.status())
                        || "pending_match".equals(item.status()))
            .map(InquiryItem::sku)
            .distinct()
            .toList();
    if (!unsafeSkus.isEmpty()) {
      throw new IllegalStateException(
          "仍有产品未确认成本，不能保存正式报价或导出报价单：" + String.join(", ", unsafeSkus) + "。请先完成询价/补价并人工复核。");
    }
  }

  public List<QuoteRecord> quoteRecords(User user) {
    return jdbc.query(
        """
        SELECT id, inquiry_id, customer_company, currency, exchange_rate, exchange_rate_source,
               exchange_rate_fetched_at, template, quote_text, rule_snapshot, cost_snapshot,
               manual_confirmed, created_at
        FROM quote_records
        WHERE tenant_id = ? AND owner_user_id = ?
        ORDER BY created_at DESC
        """,
        (rs, rowNum) ->
            new QuoteRecord(
                rs.getString("id"),
                rs.getString("inquiry_id"),
                rs.getString("customer_company"),
                rs.getString("currency"),
                rs.getBigDecimal("exchange_rate"),
                rs.getString("exchange_rate_source"),
                rs.getTimestamp("exchange_rate_fetched_at").toLocalDateTime(),
                rs.getString("template"),
                rs.getString("quote_text"),
                rs.getString("rule_snapshot"),
                rs.getString("cost_snapshot"),
                rs.getBoolean("manual_confirmed"),
                rs.getTimestamp("created_at").toLocalDateTime()),
        user.tenantId(),
        user.id());
  }

  private void addItem(String inquiryId, String sku, int quantity) {
    jdbc.update(
        """
        INSERT INTO inquiry_items (id, inquiry_id, sku, quantity, status)
        VALUES (?, ?, ?, ?, 'pending_match')
        """,
        id("item"),
        inquiryId,
        sku,
        quantity);
  }

  private void createPendingPricing(User user, String inquiryId, ItemRow item) {
    jdbc.update(
        "UPDATE inquiry_items SET status = 'pending_pricing' WHERE id = ?",
        item.id());
    int exists =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM pending_pricing WHERE inquiry_id = ? AND sku = ?",
            Integer.class,
            inquiryId,
            item.sku());
    if (exists == 0) {
      jdbc.update(
          """
          INSERT INTO pending_pricing (id, tenant_id, owner_user_id, inquiry_id, sku, quantity, status)
          VALUES (?, ?, ?, ?, ?, ?, 'open')
          """,
          id("price"),
          user.tenantId(),
          user.id(),
          inquiryId,
          item.sku(),
          item.quantity());
    }
  }

  private QuoteRule createDefaultQuoteRule(User user) {
    String ruleId = id("qrul");
    jdbc.update(
        """
        INSERT INTO quote_rules (id, tenant_id, owner_user_id)
        VALUES (?, ?, ?)
        """,
        ruleId,
        user.tenantId(),
        user.id());
    return quoteRule(user);
  }

  private BigDecimal priceFromMargin(BigDecimal cost, BigDecimal targetMargin) {
    if (cost == null) {
      return null;
    }
    BigDecimal marginValue = targetMargin == null ? new BigDecimal("0.20") : targetMargin;
    BigDecimal divisor = BigDecimal.ONE.subtract(marginValue);
    if (divisor.compareTo(new BigDecimal("0.01")) < 0) {
      divisor = new BigDecimal("0.01");
    }
    return money(cost.divide(divisor, 2, RoundingMode.HALF_UP));
  }

  private BigDecimal nvl(BigDecimal value, BigDecimal fallback) {
    return value == null ? fallback : value;
  }

  private void upsertProductFromPending(User user, String sku, BigDecimal cost, String currency, String supplier) {
    int updated =
        jdbc.update(
            """
            UPDATE product_catalog
            SET cost_usd = ?, currency = ?, updated_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND owner_user_id = ? AND sku = ?
            """,
            cost,
            currency,
            user.tenantId(),
            user.id(),
            sku);
    if (updated == 0) {
      jdbc.update(
          """
          INSERT INTO product_catalog (id, tenant_id, owner_user_id, sku, name, brand, category, cost_usd, currency)
          VALUES (?, ?, ?, ?, ?, ?, 'pending_pricing', ?, ?)
          """,
          id("prod"),
          user.tenantId(),
          user.id(),
          sku,
          sku,
          supplier,
          cost,
          currency);
    }
  }

  private List<ParsedInquiryItem> parseInquiryItems(String rawText) {
    String text = valueOrDefault(rawText, "");
    java.util.regex.Matcher matcher =
        java.util.regex.Pattern.compile("(?i)([A-Z0-9][A-Z0-9._/-]{3,})\\s*(?:x|\\*|qty|数量|:)?\\s*(\\d{1,5})?").matcher(text);
    java.util.Map<String, Integer> items = new LinkedHashMap<>();
    while (matcher.find()) {
      String sku = matcher.group(1).replaceAll("[,;。.!?，；！？]+$", "").trim();
      if (!isLikelySku(sku)) {
        continue;
      }
      int quantity = matcher.group(2) == null ? 1 : Integer.parseInt(matcher.group(2));
      items.merge(sku, quantity, Integer::sum);
    }
    return items.entrySet().stream().map(entry -> new ParsedInquiryItem(entry.getKey(), entry.getValue())).toList();
  }

  private List<ParsedInquiryItem> readInquiryRows(MultipartFile file) {
    try (var input = file.getInputStream(); var workbook = WorkbookFactory.create(input)) {
      if (workbook.getNumberOfSheets() == 0) {
        return List.of();
      }
      Sheet sheet = workbook.getSheetAt(0);
      DataFormatter formatter = new DataFormatter();
      InquiryHeader header = detectInquiryHeader(sheet, formatter);
      Map<String, Integer> items = new LinkedHashMap<>();
      for (int rowIndex = header.firstDataRow(); rowIndex <= sheet.getLastRowNum(); rowIndex++) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) {
          continue;
        }
        String sku = cellText(row, header.skuColumn(), formatter).replaceAll("[,;。；]+$", "").trim();
        if (!isLikelySku(sku) || isHeaderLikeSku(sku)) {
          continue;
        }
        int quantity = parseQuantity(cellText(row, header.quantityColumn(), formatter));
        items.merge(sku, quantity, Integer::sum);
      }
      return items.entrySet().stream().map(entry -> new ParsedInquiryItem(entry.getKey(), entry.getValue())).toList();
    } catch (Exception exception) {
      throw new IllegalArgumentException("解析询盘 Excel 失败：" + exception.getMessage());
    }
  }

  private InquiryHeader detectInquiryHeader(Sheet sheet, DataFormatter formatter) {
    int maxHeaderScan = Math.min(sheet.getLastRowNum(), 6);
    for (int rowIndex = 0; rowIndex <= maxHeaderScan; rowIndex++) {
      Row row = sheet.getRow(rowIndex);
      if (row == null) {
        continue;
      }
      int skuColumn = -1;
      int quantityColumn = -1;
      for (int columnIndex = 0; columnIndex < Math.max(8, row.getLastCellNum()); columnIndex++) {
        String header = normalizeHeader(cellText(row, columnIndex, formatter));
        if (skuColumn < 0 && isSkuHeader(header)) {
          skuColumn = columnIndex;
        }
        if (quantityColumn < 0 && isQuantityHeader(header)) {
          quantityColumn = columnIndex;
        }
      }
      if (skuColumn >= 0) {
        return new InquiryHeader(skuColumn, quantityColumn >= 0 ? quantityColumn : skuColumn + 1, rowIndex + 1);
      }
    }
    return new InquiryHeader(0, 1, 0);
  }

  private String cellText(Row row, int columnIndex, DataFormatter formatter) {
    if (row == null || columnIndex < 0) {
      return "";
    }
    return formatter.formatCellValue(row.getCell(columnIndex)).trim();
  }

  private String normalizeHeader(String value) {
    return valueOrDefault(value, "").toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-./]+", "");
  }

  private boolean isSkuHeader(String value) {
    return List.of("sku", "model", "modelno", "partno", "partnumber", "pn", "item", "itemcode", "型号", "产品型号", "料号", "编码")
        .contains(value);
  }

  private boolean isQuantityHeader(String value) {
    return List.of("qty", "quantity", "count", "amount", "数量", "采购数量", "需求数量").contains(value);
  }

  private boolean isHeaderLikeSku(String value) {
    return isSkuHeader(normalizeHeader(value)) || isQuantityHeader(normalizeHeader(value));
  }

  private int parseQuantity(String value) {
    String cleaned = valueOrDefault(value, "").replaceAll("[^0-9.]", "");
    if (cleaned.isBlank()) {
      return 1;
    }
    try {
      return Math.max(1, new BigDecimal(cleaned).setScale(0, RoundingMode.DOWN).intValue());
    } catch (Exception exception) {
      return 1;
    }
  }

  private boolean isLikelySku(String sku) {
    if (sku == null || sku.length() < 4 || sku.matches("\\d+")) {
      return false;
    }
    String normalized = sku.trim();
    String lower = normalized.toLowerCase(Locale.ROOT);
    if (List.of("need", "please", "quote", "urgent", "thanks", "hello", "kindly", "request").contains(lower)) {
      return false;
    }
    boolean hasSkuShape =
        normalized.matches(".*\\d.*")
            || normalized.contains("-")
            || normalized.contains("/")
            || normalized.contains(".")
            || normalized.equals(normalized.toUpperCase(Locale.ROOT));
    return hasSkuShape;
  }

  private Inquiry findInquiry(User user, String inquiryId) {
    return jdbc.query(
            """
            SELECT id, customer_company, country, source, status, urgent, raw_text
            FROM inquiries
            WHERE tenant_id = ? AND owner_user_id = ? AND id = ?
            """,
            (rs, rowNum) -> mapInquiry(user, rs),
            user.tenantId(),
            user.id(),
            inquiryId)
        .stream()
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Inquiry not found"));
  }

  private void requireInquiry(User user, String inquiryId) {
    findInquiry(user, inquiryId);
  }

  private Inquiry mapInquiry(User user, ResultSet rs) throws SQLException {
    String inquiryId = rs.getString("id");
    List<InquiryItem> items =
        jdbc.query(
            """
            SELECT sku, quantity, cost_usd, suggested_price_usd, margin, status
            FROM inquiry_items
            WHERE inquiry_id = ?
            ORDER BY sku
            """,
            (itemRs, rowNum) ->
                new InquiryItem(
                    itemRs.getString("sku"),
                    itemRs.getInt("quantity"),
                    itemRs.getBigDecimal("cost_usd"),
                    itemRs.getBigDecimal("suggested_price_usd"),
                    itemRs.getBigDecimal("margin"),
                    itemRs.getString("status")),
            inquiryId);
    return new Inquiry(
        inquiryId,
        rs.getString("customer_company"),
        rs.getString("country"),
        rs.getString("source"),
        rs.getString("status"),
        rs.getBoolean("urgent"),
        rs.getString("raw_text"),
        items);
  }

  private String ruleSnapshot(QuoteRule rule) {
    return "{"
        + "\"ruleId\":\"" + jsonEscape(rule.id()) + "\","
        + "\"minMargin\":" + decimal(rule.minMargin()) + ","
        + "\"targetMargin\":" + decimal(rule.targetMargin()) + ","
        + "\"dealMargin\":" + decimal(rule.dealMargin()) + ","
        + "\"exchangeRateBuffer\":" + decimal(rule.exchangeRateBuffer()) + ","
        + "\"countryAdjustment\":" + decimal(rule.countryAdjustment()) + ","
        + "\"customerType\":\"" + jsonEscape(rule.customerType()) + "\","
        + "\"customerAdjustment\":" + decimal(rule.customerAdjustment()) + ","
        + "\"quantityDiscount\":" + decimal(rule.quantityDiscount()) + ","
        + "\"specialBrandRules\":\"" + jsonEscape(rule.specialBrandRules()) + "\""
        + "}";
  }

  private String costSnapshot(Inquiry inquiry) {
    StringBuilder builder = new StringBuilder("[");
    for (int i = 0; i < inquiry.items().size(); i++) {
      InquiryItem item = inquiry.items().get(i);
      if (i > 0) {
        builder.append(",");
      }
      builder
          .append("{")
          .append("\"sku\":\"").append(jsonEscape(item.sku())).append("\",")
          .append("\"quantity\":").append(item.quantity()).append(",")
          .append("\"costUsd\":").append(moneyDecimal(item.costUsd())).append(",")
          .append("\"suggestedPriceUsd\":").append(moneyDecimal(item.suggestedPriceUsd())).append(",")
          .append("\"margin\":").append(decimal(item.margin())).append(",")
          .append("\"status\":\"").append(jsonEscape(item.status())).append("\"")
          .append("}");
    }
    return builder.append("]").toString();
  }

  private String decimal(BigDecimal value) {
    return value == null ? "null" : value.stripTrailingZeros().toPlainString();
  }

  private String moneyDecimal(BigDecimal value) {
    return value == null ? "null" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
  }

  private String jsonEscape(String value) {
    if (value == null) {
      return "";
    }
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "\\r")
        .replace("\n", "\\n");
  }

  private byte[] createWorkbook(Inquiry inquiry, String quoteText) {
    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
      var sheet = workbook.createSheet("Quotation");
      var header = sheet.createRow(0);
      header.createCell(0).setCellValue("Customer");
      header.createCell(1).setCellValue(inquiry.customerCompany());
      var row1 = sheet.createRow(1);
      row1.createCell(0).setCellValue("Quote Text");
      row1.createCell(1).setCellValue(quoteText);
      var row2 = sheet.createRow(3);
      row2.createCell(0).setCellValue("SKU");
      row2.createCell(1).setCellValue("Qty");
      row2.createCell(2).setCellValue("Cost USD");
      row2.createCell(3).setCellValue("Suggested USD");
      row2.createCell(4).setCellValue("Status");
      int rowIndex = 4;
      for (InquiryItem item : inquiry.items()) {
        var row = sheet.createRow(rowIndex++);
        row.createCell(0).setCellValue(item.sku());
        row.createCell(1).setCellValue(item.quantity());
        row.createCell(2).setCellValue(item.costUsd() == null ? 0 : item.costUsd().doubleValue());
        row.createCell(3).setCellValue(item.suggestedPriceUsd() == null ? 0 : item.suggestedPriceUsd().doubleValue());
        row.createCell(4).setCellValue(item.status());
      }
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      workbook.write(output);
      return output.toByteArray();
    } catch (Exception exception) {
      throw new IllegalStateException("Failed to create Excel file: " + exception.getMessage());
    }
  }

  public record ExportedFile(String id, String fileName, String contentType, byte[] content) {}

  private record ItemRow(String id, String sku, int quantity) {}

  private record InquiryHeader(int skuColumn, int quantityColumn, int firstDataRow) {}

  private record ParsedInquiryItem(String sku, int quantity) {}
}
