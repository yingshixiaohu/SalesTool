package com.salesintel.service;

import static com.salesintel.service.DataSupport.id;
import static com.salesintel.service.DataSupport.join;
import static com.salesintel.service.DataSupport.split;

import com.salesintel.model.Models.LeadProfileDictionaries;
import com.salesintel.model.Models.LeadProfileTerm;
import com.salesintel.model.Models.ProductDictionaries;
import com.salesintel.model.Models.ProductTerm;
import com.salesintel.model.Models.ProductTermRequest;
import com.salesintel.model.Models.User;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class LeadDictionaryService {
  public static final String BUYER_ROLE = "buyer_role";
  public static final String PROJECT_SCENARIO = "project_scenario";
  public static final String EXCLUDED_TERM = "excluded_term";

  private final JdbcTemplate jdbc;

  public LeadDictionaryService(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public LeadProfileDictionaries dictionaries(User user) {
    seedDefaults(user);
    List<LeadProfileTerm> terms =
        jdbc.query(
            """
            SELECT id, term_type, label_zh, aliases_en, normalized_terms, alignment_status, builtin, usage_count
            FROM lead_profile_terms
            WHERE tenant_id = ? AND owner_user_id = ?
            ORDER BY builtin DESC, sort_order ASC, usage_count DESC, label_zh ASC
            """,
            (rs, rowNum) -> mapTerm(rs),
            user.tenantId(),
            user.id());
    return new LeadProfileDictionaries(
        terms.stream().filter(term -> BUYER_ROLE.equals(term.type())).toList(),
        terms.stream().filter(term -> PROJECT_SCENARIO.equals(term.type())).toList(),
        terms.stream().filter(term -> EXCLUDED_TERM.equals(term.type())).toList());
  }

  public ProductDictionaries productDictionaries(User user) {
    seedProductDefaults(user);
    return new ProductDictionaries(
        jdbc.query(
            """
            SELECT t.id, t.label_zh, t.aliases_en, t.normalized_terms, t.recommended_source_types,
                   t.default_buyer_roles, t.default_project_scenarios, t.default_excluded_terms,
                   t.alignment_status, t.builtin, t.usage_count,
                   (SELECT COUNT(*) FROM source_registry s
                    WHERE s.tenant_id = t.tenant_id AND s.is_candidate = TRUE
                      AND LOWER(s.product_category) LIKE CONCAT('%', LOWER(t.label_zh), '%')) AS candidate_source_count,
                   (SELECT COUNT(*) FROM source_registry s
                    WHERE s.tenant_id = t.tenant_id AND s.is_candidate = FALSE
                      AND LOWER(s.product_category) LIKE CONCAT('%', LOWER(t.label_zh), '%')) AS formal_source_count,
                   (SELECT COUNT(*) FROM leads l
                    JOIN discovery_runs r ON r.id = l.run_id
                    WHERE r.tenant_id = t.tenant_id AND r.owner_user_id = t.owner_user_id
                      AND LOWER(r.product_description) LIKE CONCAT('%', LOWER(t.label_zh), '%')) AS accepted_lead_count
            FROM lead_product_terms t
            WHERE t.tenant_id = ? AND t.owner_user_id = ?
            ORDER BY t.builtin DESC, t.sort_order ASC, t.usage_count DESC, t.label_zh ASC
            """,
            (rs, rowNum) -> mapProductTerm(rs),
            user.tenantId(),
            user.id()));
  }

  public ProductTerm saveProductTerm(User user, ProductTermRequest request) {
    if (request == null || clean(request.labelZh()).isBlank()) {
      throw new IllegalArgumentException("产品/行业名称不能为空");
    }
    if (looksCorruptedLabel(request.labelZh())) {
      throw new IllegalArgumentException("产品/行业名称疑似编码异常，请使用中文或英文重新输入");
    }
    seedProductDefaults(user);
    ProductAlignment alignment = alignProduct(clean(request.labelZh()));
    upsertProductTerm(
        user,
        clean(request.labelZh()),
        firstNonEmpty(request.aliasesEn(), alignment.aliasesEn()),
        firstNonEmpty(request.normalizedTerms(), alignment.normalizedTerms()),
        firstNonEmpty(request.recommendedSourceTypes(), alignment.recommendedSourceTypes()),
        firstNonEmpty(request.defaultBuyerRoles(), alignment.defaultBuyerRoles()),
        firstNonEmpty(request.defaultProjectScenarios(), alignment.defaultProjectScenarios()),
        firstNonEmpty(request.defaultExcludedTerms(), alignment.defaultExcludedTerms()),
        alignment.status(),
        false,
        100,
        true);
    return findProductTerm(user, request.labelZh()).orElseThrow();
  }

  public ProductTerm learnProductTerm(User user, String labelZh) {
    if (clean(labelZh).isBlank()) {
      throw new IllegalArgumentException("产品/行业名称不能为空");
    }
    if (looksCorruptedLabel(labelZh)) {
      throw new IllegalArgumentException("产品/行业名称疑似编码异常，请使用中文或英文重新输入");
    }
    seedProductDefaults(user);
    ProductAlignment alignment = alignProduct(labelZh);
    upsertProductTerm(
        user,
        clean(labelZh),
        alignment.aliasesEn(),
        alignment.normalizedTerms(),
        alignment.recommendedSourceTypes(),
        alignment.defaultBuyerRoles(),
        alignment.defaultProjectScenarios(),
        alignment.defaultExcludedTerms(),
        alignment.status(),
        false,
        100,
        true);
    return findProductTerm(user, labelZh).orElseThrow();
  }

  public void learnProfileTerms(User user, List<String> buyerRoles, List<String> scenarios, List<String> excludedTerms) {
    seedDefaults(user);
    learnTerms(user, BUYER_ROLE, buyerRoles);
    learnTerms(user, PROJECT_SCENARIO, scenarios);
    learnTerms(user, EXCLUDED_TERM, excludedTerms);
  }

  public List<String> expandBuyerRoles(User user, List<String> values) {
    return expandTerms(user, BUYER_ROLE, values);
  }

  public List<String> expandScenarios(User user, List<String> values) {
    return expandTerms(user, PROJECT_SCENARIO, values);
  }

  public List<String> expandProductDescription(String productDescription) {
    ProductAlignment alignment = alignProduct(productDescription);
    return merge(List.of(clean(productDescription)), alignment.aliasesEn(), alignment.normalizedTerms());
  }

  public List<String> expandProductDescription(User user, String productDescription) {
    if (user == null) {
      return expandProductDescription(productDescription);
    }
    seedProductDefaults(user);
    Set<String> expanded = new LinkedHashSet<>(expandProductDescription(productDescription));
    findProductTerm(user, productDescription)
        .ifPresent(
            term -> {
              expanded.add(term.labelZh());
              expanded.addAll(term.aliasesEn());
              expanded.addAll(term.normalizedTerms());
            });
    return expanded.stream().filter(item -> !item.isBlank()).distinct().toList();
  }

  public List<String> recommendedSourceTypes(User user, String productDescription) {
    seedProductDefaults(user);
    ProductAlignment alignment = alignProduct(productDescription);
    return findProductTerm(user, productDescription)
        .map(ProductTerm::recommendedSourceTypes)
        .filter(list -> !list.isEmpty())
        .map(list -> merge(list, alignment.recommendedSourceTypes()))
        .orElseGet(alignment::recommendedSourceTypes);
  }

  public List<String> defaultBuyerRolesForProduct(User user, String productDescription) {
    seedProductDefaults(user);
    ProductAlignment alignment = alignProduct(productDescription);
    return findProductTerm(user, productDescription)
        .map(ProductTerm::defaultBuyerRoles)
        .filter(list -> !list.isEmpty())
        .map(list -> merge(list, alignment.defaultBuyerRoles()))
        .orElseGet(alignment::defaultBuyerRoles);
  }

  public List<String> defaultScenariosForProduct(User user, String productDescription) {
    seedProductDefaults(user);
    ProductAlignment alignment = alignProduct(productDescription);
    return findProductTerm(user, productDescription)
        .map(ProductTerm::defaultProjectScenarios)
        .filter(list -> !list.isEmpty())
        .map(list -> merge(list, alignment.defaultProjectScenarios()))
        .orElseGet(alignment::defaultProjectScenarios);
  }

  private Optional<ProductTerm> findProductTerm(User user, String value) {
    String normalized = normalize(value);
    if (normalized.isBlank()) {
      return Optional.empty();
    }
    return productDictionaries(user).productTerms().stream()
        .filter(
            term ->
                normalize(term.labelZh()).equals(normalized)
                    || term.aliasesEn().stream().map(this::normalize).anyMatch(normalized::equals)
                    || term.normalizedTerms().stream().map(this::normalize).anyMatch(normalized::equals)
                    || normalize(value).contains(normalize(term.labelZh()))
                    || term.aliasesEn().stream().map(this::normalize).anyMatch(alias -> normalize(value).contains(alias)))
        .findFirst();
  }

  private List<String> expandTerms(User user, String type, List<String> values) {
    if (values == null || values.isEmpty()) {
      return List.of();
    }
    seedDefaults(user);
    Set<String> expanded = new LinkedHashSet<>();
    for (String value : values) {
      if (value == null || value.isBlank() || looksCorruptedLabel(value)) {
        continue;
      }
      expanded.add(value.trim());
      ProfessionalAlignment alignment = align(type, value);
      expanded.addAll(alignment.aliasesEn());
      expanded.addAll(alignment.normalizedTerms());
      findStoredTerm(user, type, value)
          .ifPresent(
              term -> {
                expanded.addAll(term.aliasesEn());
                expanded.addAll(term.normalizedTerms());
              });
    }
    return expanded.stream().filter(item -> !item.isBlank()).distinct().toList();
  }

  private Optional<LeadProfileTerm> findStoredTerm(User user, String type, String value) {
    String normalized = normalize(value);
    LeadProfileDictionaries dictionaries = dictionaries(user);
    return mergeTerms(dictionaries).stream()
        .filter(term -> type.equals(term.type()))
        .filter(
            term ->
                normalize(term.labelZh()).equals(normalized)
                    || term.aliasesEn().stream().map(this::normalize).anyMatch(normalized::equals)
                    || term.normalizedTerms().stream().map(this::normalize).anyMatch(normalized::equals))
        .findFirst();
  }

  private List<LeadProfileTerm> mergeTerms(LeadProfileDictionaries dictionaries) {
    return merge(dictionaries.buyerRoles(), dictionaries.projectScenarios(), dictionaries.excludedTerms()).stream()
        .map(LeadProfileTerm.class::cast)
        .toList();
  }

  private void seedDefaults(User user) {
    cleanupCorruptedDictionaryRows(user, "lead_profile_terms");
    int order = 1;
    for (DefaultTerm term : defaultTerms()) {
      upsertTerm(user, term.type(), term.labelZh(), term.aliasesEn(), term.normalizedTerms(), "aligned", true, order++, false);
    }
  }

  private void seedProductDefaults(User user) {
    cleanupCorruptedDictionaryRows(user, "lead_product_terms");
    int order = 1;
    for (ProductSeed seed : productSeeds()) {
      upsertProductTerm(
          user,
          seed.labelZh(),
          seed.aliasesEn(),
          seed.normalizedTerms(),
          seed.recommendedSourceTypes(),
          seed.defaultBuyerRoles(),
          seed.defaultProjectScenarios(),
          seed.defaultExcludedTerms(),
          "aligned",
          true,
          order++,
          false);
    }
  }

  private void cleanupCorruptedDictionaryRows(User user, String tableName) {
    String sql =
        """
        DELETE FROM %s
        WHERE tenant_id = ? AND owner_user_id = ?
          AND (
            label_zh LIKE '%%???%%'
            OR label_zh LIKE '%%�%%'
            OR label_zh LIKE '%%ç%%'
            OR label_zh LIKE '%%å%%'
            OR label_zh LIKE '%%æ%%'
            OR label_zh LIKE '%%ä%%'
            OR label_zh LIKE '%%è%%'
            OR label_zh LIKE '%%é%%'
          )
        """
            .formatted(tableName);
    jdbc.update(sql, user.tenantId(), user.id());
  }

  private void learnTerms(User user, String type, List<String> terms) {
    if (terms == null) {
      return;
    }
    for (String term : terms) {
      String cleaned = clean(term);
      if (cleaned.isBlank() || looksCorruptedLabel(cleaned)) {
        continue;
      }
      ProfessionalAlignment alignment = align(type, cleaned);
      upsertTerm(user, type, cleaned, alignment.aliasesEn(), alignment.normalizedTerms(), alignment.status(), false, 100, true);
    }
  }

  private void upsertTerm(
      User user,
      String type,
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      String alignmentStatus,
      boolean builtin,
      int sortOrder,
      boolean incrementUsage) {
    String cleaned = clean(labelZh);
    int updated =
        jdbc.update(
            """
            UPDATE lead_profile_terms
            SET aliases_en = ?, normalized_terms = ?, alignment_status = ?,
                builtin = builtin OR ?, usage_count = usage_count + ?, sort_order = LEAST(sort_order, ?),
                updated_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND owner_user_id = ? AND term_type = ? AND label_zh = ?
            """,
            join(aliasesEn),
            join(normalizedTerms),
            alignmentStatus,
            builtin,
            incrementUsage ? 1 : 0,
            sortOrder,
            user.tenantId(),
            user.id(),
            type,
            cleaned);
    if (updated > 0) {
      return;
    }
    jdbc.update(
        """
        INSERT INTO lead_profile_terms (id, tenant_id, owner_user_id, term_type, label_zh, aliases_en,
                                        normalized_terms, alignment_status, builtin, usage_count, sort_order)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        id("term"),
        user.tenantId(),
        user.id(),
        type,
        cleaned,
        join(aliasesEn),
        join(normalizedTerms),
        alignmentStatus,
        builtin,
        incrementUsage ? 1 : 0,
        sortOrder);
  }

  private void upsertProductTerm(
      User user,
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      List<String> recommendedSourceTypes,
      List<String> defaultBuyerRoles,
      List<String> defaultProjectScenarios,
      List<String> defaultExcludedTerms,
      String alignmentStatus,
      boolean builtin,
      int sortOrder,
      boolean incrementUsage) {
    String cleaned = clean(labelZh);
    int updated =
        jdbc.update(
            """
            UPDATE lead_product_terms
            SET aliases_en = ?, normalized_terms = ?, recommended_source_types = ?,
                default_buyer_roles = ?, default_project_scenarios = ?, default_excluded_terms = ?,
                alignment_status = ?, builtin = builtin OR ?, usage_count = usage_count + ?,
                sort_order = LEAST(sort_order, ?), updated_at = CURRENT_TIMESTAMP
            WHERE tenant_id = ? AND owner_user_id = ? AND label_zh = ?
            """,
            join(aliasesEn),
            join(normalizedTerms),
            join(recommendedSourceTypes),
            join(defaultBuyerRoles),
            join(defaultProjectScenarios),
            join(defaultExcludedTerms),
            alignmentStatus,
            builtin,
            incrementUsage ? 1 : 0,
            sortOrder,
            user.tenantId(),
            user.id(),
            cleaned);
    if (updated > 0) {
      return;
    }
    jdbc.update(
        """
        INSERT INTO lead_product_terms
          (id, tenant_id, owner_user_id, label_zh, aliases_en, normalized_terms,
           recommended_source_types, default_buyer_roles, default_project_scenarios, default_excluded_terms,
           alignment_status, builtin, usage_count, sort_order)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        id("prodterm"),
        user.tenantId(),
        user.id(),
        cleaned,
        join(aliasesEn),
        join(normalizedTerms),
        join(recommendedSourceTypes),
        join(defaultBuyerRoles),
        join(defaultProjectScenarios),
        join(defaultExcludedTerms),
        alignmentStatus,
        builtin,
        incrementUsage ? 1 : 0,
        sortOrder);
  }

  private LeadProfileTerm mapTerm(ResultSet rs) throws SQLException {
    return new LeadProfileTerm(
        rs.getString("id"),
        rs.getString("term_type"),
        rs.getString("label_zh"),
        split(rs.getString("aliases_en")),
        split(rs.getString("normalized_terms")),
        rs.getString("alignment_status"),
        rs.getBoolean("builtin"),
        rs.getInt("usage_count"));
  }

  private ProductTerm mapProductTerm(ResultSet rs) throws SQLException {
    return new ProductTerm(
        rs.getString("id"),
        rs.getString("label_zh"),
        split(rs.getString("aliases_en")),
        split(rs.getString("normalized_terms")),
        split(rs.getString("recommended_source_types")),
        split(rs.getString("default_buyer_roles")),
        split(rs.getString("default_project_scenarios")),
        split(rs.getString("default_excluded_terms")),
        rs.getString("alignment_status"),
        rs.getBoolean("builtin"),
        rs.getInt("usage_count"),
        rs.getInt("candidate_source_count"),
        rs.getInt("formal_source_count"),
        rs.getInt("accepted_lead_count"));
  }

  private ProfessionalAlignment align(String type, String value) {
    String cleaned = clean(value);
    String normalized = normalize(cleaned);
    DefaultTerm exact = defaultTermsByType(type).get(normalized);
    if (exact != null) {
      return new ProfessionalAlignment(exact.aliasesEn(), exact.normalizedTerms(), "aligned");
    }
    ProfessionalAlignment phrase = phraseAlignment(type, cleaned);
    if (!phrase.aliasesEn().isEmpty()) {
      return phrase;
    }
    boolean ascii = cleaned.chars().allMatch(ch -> ch < 128);
    return new ProfessionalAlignment(
        ascii ? List.of(cleaned) : List.of(),
        ascii ? List.of(cleaned) : List.of(cleaned),
        ascii ? "aligned" : "needs_review");
  }

  private ProductAlignment alignProduct(String value) {
    String cleaned = clean(value);
    String normalized = normalize(cleaned);
    List<ProductSeed> phraseSeeds = phraseMatchedProductSeeds(normalized);
    if (phraseSeeds.size() > 1) {
      return mergeProductSeeds(phraseSeeds);
    }
    for (ProductSeed seed : productSeeds()) {
      if (normalize(seed.labelZh()).equals(normalized)
          || seed.aliasesEn().stream().map(this::normalize).anyMatch(normalized::equals)
          || (!normalized.isBlank() && normalize(seed.labelZh()).contains(normalized))
          || seed.aliasesEn().stream().map(this::normalize).anyMatch(normalized::contains)) {
        return seed.toAlignment();
      }
    }
    if (containsAny(normalized, "信息通信行业", "ict industry", "information and communications technology")) {
      return productSeed("信息通信行业").toAlignment();
    }
    if (containsAny(normalized, "企业it", "系统集成", "it服务", "managed it", "system integration", "enterprise it")) {
      return productSeed("企业IT/系统集成").toAlignment();
    }
    if (containsAny(normalized, "高科技", "科技产品分销", "technology distributor", "enterprise technology distribution")) {
      return productSeed("高科技产品分销").toAlignment();
    }
    if (containsAny(normalized, "ict", "信息通信", "基础设施", "机房", "弱电", "布线", "network infrastructure", "ict infrastructure", "structured cabling", "low voltage")) {
      if (containsAny(normalized, "机房", "弱电", "布线", "server room", "low voltage", "structured cabling")) {
        return productSeed("机房/弱电工程设备").toAlignment();
      }
      return productSeed("ICT基础设施").toAlignment();
    }
    if (containsAny(normalized, "批发", "分销", "经销", "渠道", "consumer electronics wholesale", "mobile phone wholesaler", "computer wholesaler")) {
      return productSeed("消费电子批发").toAlignment();
    }
    if (containsAny(normalized, "企业终端", "政企终端", "办公终端", "enterprise endpoint", "business laptop", "enterprise smartphone")) {
      return productSeed("企业终端设备").toAlignment();
    }
    if (containsAny(normalized, "网络", "交换机", "路由器", "防火墙", "network", "router", "switch", "firewall")) {
      if (containsAny(normalized, "交换机", "路由器", "光模块", "ethernet switch", "network switch", "router", "optical module")) {
        return productSeed("交换机/路由器").toAlignment();
      }
      if (containsAny(normalized, "防火墙", "网络安全", "firewall", "network security", "security appliance")) {
        return productSeed("网络安全设备").toAlignment();
      }
      return productSeed("网络设备").toAlignment();
    }
    if (containsAny(normalized, "光模块", "线缆", "网线", "sfp", "qsfp", "optical transceiver", "fiber cable", "network cable")) {
      return productSeed("光模块/线缆").toAlignment();
    }
    if (containsAny(normalized, "服务器", "存储", "server", "storage", "nas", "san")) {
      return productSeed("服务器/存储").toAlignment();
    }
    if (containsAny(normalized, "电脑", "笔记本", "台式机", "computer", "laptop", "desktop", "workstation")) {
      return productSeed("电脑/笔记本").toAlignment();
    }
    if (containsAny(normalized, "手机", "移动终端", "平板", "smartphone", "mobile device", "tablet")) {
      return productSeed("手机/移动终端").toAlignment();
    }
    if (containsAny(normalized, "视频会议", "会议室", "摄像头", "conference", "meeting room", "webcam", "video bar")) {
      return productSeed("视频会议设备").toAlignment();
    }
    if (containsAny(normalized, "无线", "wifi", "wi-fi", "ap", "access point", "wlan")) {
      return productSeed("无线AP/WiFi设备").toAlignment();
    }
    if (containsAny(normalized, "实验室", "仪器", "lab", "laboratory", "scientific instrument")) {
      return productSeed("实验室仪器").toAlignment();
    }
    if (containsAny(normalized, "阀门", "valve")) {
      return productSeed("工业阀门").toAlignment();
    }
    if (containsAny(normalized, "安防", "监控", "门禁", "surveillance", "access control")) {
      return productSeed("安防设备").toAlignment();
    }
    if (containsAny(normalized, "office", "插件", "add-in", "microsoft 365")) {
      return productSeed("Office插件").toAlignment();
    }
    boolean ascii = cleaned.chars().allMatch(ch -> ch < 128);
    return new ProductAlignment(
        ascii ? List.of(cleaned) : List.of(),
        ascii ? List.of(cleaned) : List.of(cleaned),
        List.of("company_directory", "association", "exhibition", "tender"),
        List.of("采购负责人", "经销商", "项目承包商"),
        List.of("公开采购", "区域分销拓展", "项目采购"),
        List.of("招聘信息", "培训课程", "新闻资讯", "个人用户"),
        ascii ? "aligned" : "needs_review");
  }

  private List<ProductSeed> phraseMatchedProductSeeds(String normalized) {
    List<ProductSeed> seeds = new java.util.ArrayList<>();
    if (containsAny(normalized, "思科", "cisco", "华为", "huawei", "tplink", "tp-link", "交换机", "路由器", "防火墙", "network", "router", "switch", "firewall")) {
      seeds.add(productSeed("交换机/路由器"));
    }
    if (containsAny(normalized, "信息通信行业", "ict industry", "information and communications technology")) {
      seeds.add(productSeed("信息通信行业"));
    }
    if (containsAny(normalized, "企业it", "系统集成", "it服务", "managed it", "system integration", "enterprise it")) {
      seeds.add(productSeed("企业IT/系统集成"));
    }
    if (containsAny(normalized, "高科技", "科技产品分销", "technology distributor", "enterprise technology distribution")) {
      seeds.add(productSeed("高科技产品分销"));
    }
    if (containsAny(normalized, "ict", "信息通信", "基础设施", "network infrastructure", "ict infrastructure", "政企", "园区", "运营商")) {
      seeds.add(productSeed("ICT基础设施"));
    }
    if (containsAny(normalized, "企业终端", "政企终端", "办公终端", "endpoint", "business laptop", "enterprise smartphone")) {
      seeds.add(productSeed("企业终端设备"));
    }
    if (containsAny(normalized, "消费电子", "批发", "分销", "经销", "手机批发", "电脑批发", "consumer electronics wholesale", "wholesaler")) {
      seeds.add(productSeed("消费电子批发"));
    }
    if (containsAny(normalized, "机房", "弱电", "布线", "server room", "low voltage", "structured cabling")) {
      seeds.add(productSeed("机房/弱电工程设备"));
    }
    if (containsAny(normalized, "光模块", "线缆", "网线", "sfp", "qsfp", "optical transceiver", "fiber cable", "network cable")) {
      seeds.add(productSeed("光模块/线缆"));
    }
    if (containsAny(normalized, "服务器", "存储", "server", "storage", "nas", "san")) {
      seeds.add(productSeed("服务器/存储"));
    }
    if (containsAny(normalized, "电脑", "笔记本", "台式机", "computer", "laptop", "desktop", "workstation")) {
      seeds.add(productSeed("电脑/笔记本"));
    }
    if (containsAny(normalized, "手机", "移动终端", "平板", "smartphone", "mobile device", "tablet")) {
      seeds.add(productSeed("手机/移动终端"));
    }
    if (containsAny(normalized, "视频会议", "会议室", "conference", "meeting room", "video bar")) {
      seeds.add(productSeed("视频会议设备"));
    }
    if (containsAny(normalized, "无线", "wifi", "wi-fi", "ap", "access point", "wlan")) {
      seeds.add(productSeed("无线AP/WiFi设备"));
    }
    return seeds.stream().distinct().toList();
  }

  private ProductAlignment mergeProductSeeds(List<ProductSeed> seeds) {
    return new ProductAlignment(
        mergeSeedLists(seeds.stream().map(ProductSeed::aliasesEn).toList()),
        mergeSeedLists(seeds.stream().map(ProductSeed::normalizedTerms).toList()),
        mergeSeedLists(seeds.stream().map(ProductSeed::recommendedSourceTypes).toList()),
        mergeSeedLists(seeds.stream().map(ProductSeed::defaultBuyerRoles).toList()),
        mergeSeedLists(seeds.stream().map(ProductSeed::defaultProjectScenarios).toList()),
        mergeSeedLists(seeds.stream().map(ProductSeed::defaultExcludedTerms).toList()),
        "aligned");
  }

  private List<String> mergeSeedLists(List<List<String>> groups) {
    Set<String> values = new LinkedHashSet<>();
    for (List<String> group : groups) {
      if (group != null) {
        group.stream().filter(item -> item != null && !item.isBlank()).forEach(values::add);
      }
    }
    return List.copyOf(values);
  }

  private ProfessionalAlignment alignFreeText(String value) {
    ProductAlignment productAlignment = alignProduct(value);
    Set<String> aliases = new LinkedHashSet<>(productAlignment.aliasesEn());
    Set<String> normalizedTerms = new LinkedHashSet<>(productAlignment.normalizedTerms());
    String text = normalize(value);
    for (DefaultTerm term : defaultTerms()) {
      String label = normalize(term.labelZh());
      boolean labelHit = !label.isBlank() && text.contains(label);
      boolean aliasHit = term.aliasesEn().stream().map(this::normalize).anyMatch(text::contains);
      if (labelHit || aliasHit) {
        aliases.addAll(term.aliasesEn());
        normalizedTerms.addAll(term.normalizedTerms());
      }
    }
    return new ProfessionalAlignment(List.copyOf(aliases), List.copyOf(normalizedTerms), "aligned");
  }

  private ProfessionalAlignment phraseAlignment(String type, String value) {
    String text = normalize(value);
    if (BUYER_ROLE.equals(type) && containsAny(text, "弱电", "low voltage")) {
      return new ProfessionalAlignment(
          List.of("low voltage engineering contractor", "electrical contractor"),
          List.of("electrical contractor", "project contractor", "system integrator"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "网络工程", "network engineering")) {
      return new ProfessionalAlignment(
          List.of("network engineering contractor", "network project contractor"),
          List.of("network engineering contractor", "project contractor", "system integrator"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "it分销", "it 分销", "IT分销", "technology distributor", "it distributor")) {
      return new ProfessionalAlignment(
          List.of("IT distributor", "technology distributor"),
          List.of("IT distributor", "value added reseller", "channel partner"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "增值经销", "value added", "var")) {
      return new ProfessionalAlignment(
          List.of("value added reseller", "VAR"),
          List.of("value added reseller", "solution provider", "channel partner"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "电信", "运营商", "isp", "telecom")) {
      return new ProfessionalAlignment(
          List.of("telecom ISP contractor", "telecom infrastructure contractor"),
          List.of("telecom contractor", "ISP contractor", "network infrastructure contractor"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "企业it", "it服务", "managed it", "it service")) {
      return new ProfessionalAlignment(
          List.of("enterprise IT service provider", "managed IT service provider"),
          List.of("IT service provider", "managed service provider", "system integrator"),
          "aligned");
    }
    if (BUYER_ROLE.equals(type) && containsAny(text, "工程", "承包")) {
      return new ProfessionalAlignment(
          List.of("project contractor", "EPC contractor"),
          List.of("project contractor", "EPC contractor", "implementation partner"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "机房", "数据中心", "data center", "datacenter")) {
      return new ProfessionalAlignment(
          List.of("data center construction project", "data center project"),
          List.of("data center project", "infrastructure project", "facility upgrade"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "办公终端", "电脑采购", "office endpoint", "pc refresh")) {
      return new ProfessionalAlignment(
          List.of("office endpoint bulk purchase", "enterprise PC refresh"),
          List.of("endpoint procurement", "enterprise IT refresh", "bulk device purchase"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "移动终端", "手机采购", "mobile device", "smartphone rollout")) {
      return new ProfessionalAlignment(
          List.of("mobile device bulk purchase", "enterprise smartphone rollout"),
          List.of("mobile device procurement", "enterprise endpoint rollout", "bulk device purchase"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "酒店", "门店", "无线覆盖", "hotel wifi", "retail wifi")) {
      return new ProfessionalAlignment(
          List.of("hotel retail WiFi deployment", "branch wireless coverage project"),
          List.of("enterprise WLAN", "campus WiFi", "branch IT upgrade"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "灾备", "存储扩容", "备份", "storage expansion", "disaster recovery")) {
      return new ProfessionalAlignment(
          List.of("disaster recovery storage expansion", "backup storage upgrade"),
          List.of("storage expansion", "disaster recovery", "data center project"),
          "aligned");
    }
    if (PROJECT_SCENARIO.equals(type) && containsAny(text, "安防", "安全")) {
      return new ProfessionalAlignment(
          List.of("security project", "network security project"),
          List.of("security projects", "network security", "facility upgrade"),
          "aligned");
    }
    if (EXCLUDED_TERM.equals(type) && containsAny(text, "学生", "student")) {
      return new ProfessionalAlignment(List.of("student user"), List.of("student", "education consumer"), "aligned");
    }
    if (EXCLUDED_TERM.equals(type) && containsAny(text, "家用", "个人", "consumer")) {
      return new ProfessionalAlignment(List.of("consumer buyer"), List.of("consumer", "home user"), "aligned");
    }
    if (EXCLUDED_TERM.equals(type) && containsAny(text, "新闻", "资讯", "博客", "news", "blog")) {
      return new ProfessionalAlignment(List.of("news article"), List.of("news", "blog", "media article"), "aligned");
    }
    if (EXCLUDED_TERM.equals(type) && containsAny(text, "维修", "教程", "repair", "tutorial")) {
      return new ProfessionalAlignment(List.of("repair tutorial"), List.of("repair guide", "tutorial", "how-to article"), "aligned");
    }
    return new ProfessionalAlignment(List.of(), List.of(), "needs_review");
  }

  private Map<String, DefaultTerm> defaultTermsByType(String type) {
    Map<String, DefaultTerm> terms = new LinkedHashMap<>();
    defaultTerms().stream()
        .filter(term -> type.equals(term.type()))
        .forEach(
            term -> {
              terms.put(normalize(term.labelZh()), term);
              term.aliasesEn().forEach(alias -> terms.put(normalize(alias), term));
            });
    return terms;
  }

  private List<DefaultTerm> defaultTerms() {
    return List.of(
        new DefaultTerm(BUYER_ROLE, "系统集成商", List.of("system integrator"), List.of("system integrator", "solution provider")),
        new DefaultTerm(BUYER_ROLE, "项目承包商", List.of("project contractor"), List.of("project contractor", "EPC contractor")),
        new DefaultTerm(BUYER_ROLE, "经销商", List.of("distributor"), List.of("distributor", "reseller", "channel partner")),
        new DefaultTerm(BUYER_ROLE, "解决方案商", List.of("solution provider"), List.of("solution provider", "implementation partner")),
        new DefaultTerm(BUYER_ROLE, "采购经理", List.of("procurement manager"), List.of("procurement manager", "purchasing manager", "sourcing manager")),
        new DefaultTerm(BUYER_ROLE, "EPC工程商", List.of("EPC contractor"), List.of("EPC contractor", "project contractor")),
        new DefaultTerm(BUYER_ROLE, "网络工程承包商", List.of("network engineering contractor"), List.of("network engineering contractor", "project contractor", "system integrator")),
        new DefaultTerm(BUYER_ROLE, "IT分销商", List.of("IT distributor"), List.of("IT distributor", "technology distributor", "channel partner")),
        new DefaultTerm(BUYER_ROLE, "增值经销商", List.of("value added reseller", "VAR"), List.of("value added reseller", "solution provider", "channel partner")),
        new DefaultTerm(BUYER_ROLE, "MSP托管服务商", List.of("managed service provider", "MSP"), List.of("managed service provider", "IT service provider", "solution provider")),
        new DefaultTerm(BUYER_ROLE, "弱电工程商", List.of("low voltage engineering contractor"), List.of("electrical contractor", "low voltage contractor", "system integrator")),
        new DefaultTerm(BUYER_ROLE, "政府/学校/医院信息化部门", List.of("public sector IT department"), List.of("public sector IT", "education IT", "healthcare IT procurement")),
        new DefaultTerm(BUYER_ROLE, "电信/ISP工程商", List.of("telecom ISP contractor"), List.of("telecom contractor", "ISP contractor", "network infrastructure contractor")),
        new DefaultTerm(BUYER_ROLE, "企业IT服务商", List.of("enterprise IT service provider"), List.of("IT service provider", "managed service provider", "system integrator")),
        new DefaultTerm(BUYER_ROLE, "B2B批发商", List.of("B2B wholesaler"), List.of("wholesaler", "bulk distributor", "channel partner")),
        new DefaultTerm(BUYER_ROLE, "工程采购商", List.of("project procurement buyer"), List.of("project procurement", "sourcing manager", "EPC procurement")),
        new DefaultTerm(BUYER_ROLE, "数据中心承包商", List.of("data center contractor"), List.of("data center contractor", "infrastructure contractor", "system integrator")),
        new DefaultTerm(BUYER_ROLE, "ICT项目总包商", List.of("ICT prime contractor", "ICT main contractor"), List.of("ICT contractor", "project contractor", "system integrator")),
        new DefaultTerm(BUYER_ROLE, "数据中心运营商", List.of("data center operator"), List.of("data center operator", "colocation provider", "infrastructure buyer")),
        new DefaultTerm(BUYER_ROLE, "企业终端批发商", List.of("enterprise device wholesaler"), List.of("endpoint distributor", "bulk device reseller", "B2B wholesaler")),
        new DefaultTerm(BUYER_ROLE, "政府采购单位", List.of("government procurement unit"), List.of("public sector procurement", "government buyer", "tender buyer")),
        new DefaultTerm(BUYER_ROLE, "大型园区业主", List.of("campus facility owner"), List.of("facility owner", "campus owner", "project owner")),
        new DefaultTerm(BUYER_ROLE, "学校/医院采购方", List.of("education healthcare procurement buyer"), List.of("education IT procurement", "healthcare IT procurement", "public sector buyer")),
        new DefaultTerm(BUYER_ROLE, "数据中心集成商", List.of("data center system integrator"), List.of("data center integrator", "system integrator", "infrastructure contractor")),
        new DefaultTerm(BUYER_ROLE, "结构化布线承包商", List.of("structured cabling contractor"), List.of("structured cabling contractor", "low voltage contractor", "network contractor")),
        new DefaultTerm(BUYER_ROLE, "企业设备经销商", List.of("enterprise hardware reseller"), List.of("enterprise hardware reseller", "technology reseller", "channel partner")),
        new DefaultTerm(BUYER_ROLE, "运营商采购部门", List.of("telecom operator procurement team"), List.of("telecom procurement", "carrier procurement", "network infrastructure buyer")),
        new DefaultTerm(BUYER_ROLE, "通信工程承包商", List.of("telecom engineering contractor"), List.of("telecom contractor", "network infrastructure contractor", "project contractor")),
        new DefaultTerm(BUYER_ROLE, "手机/电脑批发商", List.of("mobile phone computer wholesaler"), List.of("mobile phone wholesaler", "computer wholesaler", "consumer electronics wholesaler")),
        new DefaultTerm(BUYER_ROLE, "政企采购负责人", List.of("public enterprise procurement lead"), List.of("public sector procurement", "enterprise procurement", "government buyer")),
        new DefaultTerm(BUYER_ROLE, "机房工程商", List.of("server room engineering contractor"), List.of("server room contractor", "data center contractor", "low voltage contractor")),
        new DefaultTerm(PROJECT_SCENARIO, "数据中心建设项目", List.of("data center construction project"), List.of("data center project", "infrastructure project")),
        new DefaultTerm(PROJECT_SCENARIO, "机房建设项目", List.of("data center construction project", "server room construction project"), List.of("server room project", "data center project", "infrastructure project")),
        new DefaultTerm(PROJECT_SCENARIO, "园区网络升级", List.of("campus network upgrade"), List.of("campus network upgrade", "network upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "基础设施项目", List.of("infrastructure project"), List.of("infrastructure projects", "facility upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "公开采购", List.of("public procurement"), List.of("public procurement", "tender", "rfq")),
        new DefaultTerm(PROJECT_SCENARIO, "区域分销拓展", List.of("regional distribution"), List.of("regional distribution", "partner discovery")),
        new DefaultTerm(PROJECT_SCENARIO, "运营商/ISP扩容", List.of("ISP network expansion"), List.of("telecom network expansion", "ISP upgrade", "carrier project")),
        new DefaultTerm(PROJECT_SCENARIO, "政府信息化采购", List.of("government IT procurement"), List.of("public sector procurement", "government tender", "IT modernization")),
        new DefaultTerm(PROJECT_SCENARIO, "学校/医院网络改造", List.of("education healthcare network upgrade"), List.of("campus network upgrade", "hospital network upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "办公终端批量采购", List.of("office endpoint bulk purchase"), List.of("enterprise PC refresh", "endpoint procurement", "bulk device purchase")),
        new DefaultTerm(PROJECT_SCENARIO, "移动终端批量采购", List.of("mobile device bulk purchase"), List.of("enterprise smartphone rollout", "mobile device procurement")),
        new DefaultTerm(PROJECT_SCENARIO, "分支机构IT更新", List.of("branch office IT refresh"), List.of("branch IT upgrade", "retail store IT refresh", "endpoint rollout")),
        new DefaultTerm(PROJECT_SCENARIO, "酒店/门店无线覆盖", List.of("hotel retail WiFi deployment"), List.of("enterprise WLAN", "campus WiFi", "branch IT upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "灾备/存储扩容", List.of("disaster recovery storage expansion"), List.of("storage expansion", "disaster recovery", "data center project")),
        new DefaultTerm(PROJECT_SCENARIO, "视频会议系统升级", List.of("video conferencing system upgrade"), List.of("meeting room upgrade", "collaboration room", "enterprise AV project")),
        new DefaultTerm(PROJECT_SCENARIO, "云/虚拟化基础设施", List.of("cloud virtualization infrastructure"), List.of("virtualization infrastructure", "private cloud", "data center project")),
        new DefaultTerm(PROJECT_SCENARIO, "校园网络建设", List.of("campus network construction"), List.of("campus network", "education network upgrade", "WLAN deployment")),
        new DefaultTerm(PROJECT_SCENARIO, "医院信息化项目", List.of("hospital IT modernization project"), List.of("healthcare IT procurement", "hospital network upgrade", "IT modernization")),
        new DefaultTerm(PROJECT_SCENARIO, "工厂网络改造", List.of("factory network upgrade"), List.of("industrial network upgrade", "facility network project", "OT network")),
        new DefaultTerm(PROJECT_SCENARIO, "批量终端换新", List.of("bulk endpoint refresh"), List.of("enterprise PC refresh", "mobile device rollout", "endpoint procurement")),
        new DefaultTerm(PROJECT_SCENARIO, "弱电智能化工程", List.of("low voltage smart building project"), List.of("low voltage project", "building automation", "system integration")),
        new DefaultTerm(PROJECT_SCENARIO, "机房搬迁/扩容", List.of("server room migration expansion"), List.of("server room expansion", "data center migration", "infrastructure upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "分支机构网络改造", List.of("branch network upgrade"), List.of("branch network upgrade", "retail branch IT refresh", "network upgrade")),
        new DefaultTerm(PROJECT_SCENARIO, "楼宇弱电智能化", List.of("smart building low voltage project"), List.of("smart building project", "low voltage project", "structured cabling")),
        new DefaultTerm(PROJECT_SCENARIO, "公共部门设备更新", List.of("public sector equipment refresh"), List.of("public sector procurement", "government IT modernization", "equipment refresh")),
        new DefaultTerm(PROJECT_SCENARIO, "通信基础设施建设", List.of("telecom infrastructure construction"), List.of("telecom infrastructure project", "carrier network rollout", "network infrastructure")),
        new DefaultTerm(PROJECT_SCENARIO, "政企终端集采", List.of("public enterprise endpoint bulk procurement"), List.of("public sector endpoint procurement", "enterprise endpoint rollout", "bulk device purchase")),
        new DefaultTerm(PROJECT_SCENARIO, "通信网络新建/扩容", List.of("telecom network rollout expansion"), List.of("telecom network expansion", "carrier network rollout", "network infrastructure project")),
        new DefaultTerm(PROJECT_SCENARIO, "机房弱电工程", List.of("server room low voltage engineering project"), List.of("server room project", "low voltage project", "structured cabling")),
        new DefaultTerm(PROJECT_SCENARIO, "经销渠道补货", List.of("dealer channel replenishment"), List.of("channel replenishment", "regional distribution", "wholesale procurement")),
        new DefaultTerm(EXCLUDED_TERM, "终端消费者", List.of("consumer buyer"), List.of("consumer", "home user")),
        new DefaultTerm(EXCLUDED_TERM, "个人用户", List.of("individual user"), List.of("consumer", "home user", "personal buyer")),
        new DefaultTerm(EXCLUDED_TERM, "家用路由器", List.of("home router"), List.of("home router", "consumer router")),
        new DefaultTerm(EXCLUDED_TERM, "二手个人卖家", List.of("used personal seller"), List.of("used goods", "individual seller", "second hand forum")),
        new DefaultTerm(EXCLUDED_TERM, "品牌厂商官网", List.of("vendor official website"), List.of("manufacturer website", "brand marketing page", "product page")),
        new DefaultTerm(EXCLUDED_TERM, "品牌宣传页", List.of("brand marketing page"), List.of("manufacturer website", "brand marketing page", "product page")),
        new DefaultTerm(EXCLUDED_TERM, "招聘信息", List.of("job posting"), List.of("career", "job", "recruitment")),
        new DefaultTerm(EXCLUDED_TERM, "培训课程", List.of("training course"), List.of("training", "course", "certification")),
        new DefaultTerm(EXCLUDED_TERM, "新闻资讯", List.of("news article"), List.of("news", "media article", "blog")),
        new DefaultTerm(EXCLUDED_TERM, "维修教程", List.of("repair tutorial"), List.of("repair guide", "tutorial", "how-to article")),
        new DefaultTerm(EXCLUDED_TERM, "论坛帖子", List.of("forum post"), List.of("forum", "community thread", "discussion")),
        new DefaultTerm(EXCLUDED_TERM, "论文/学术文章", List.of("academic paper"), List.of("paper", "journal", "research article")),
        new DefaultTerm(EXCLUDED_TERM, "驱动下载", List.of("driver download"), List.of("driver", "firmware download", "download center")),
        new DefaultTerm(EXCLUDED_TERM, "评测文章", List.of("product review article"), List.of("review", "unboxing", "comparison article")),
        new DefaultTerm(EXCLUDED_TERM, "用户手册", List.of("user manual"), List.of("manual", "datasheet", "installation guide")),
        new DefaultTerm(EXCLUDED_TERM, "二手回收", List.of("used equipment recycling"), List.of("used equipment", "recycling", "refurbished marketplace")),
        new DefaultTerm(EXCLUDED_TERM, "电商零售页", List.of("retail ecommerce page"), List.of("retail", "consumer ecommerce", "shopping page")),
        new DefaultTerm(EXCLUDED_TERM, "零售电商", List.of("retail ecommerce page"), List.of("retail", "consumer ecommerce", "shopping page")),
        new DefaultTerm(EXCLUDED_TERM, "报价比价页", List.of("price comparison page"), List.of("price comparison", "shopping comparison", "retail price page")),
        new DefaultTerm(EXCLUDED_TERM, "个人维修店", List.of("individual repair shop"), List.of("repair shop", "individual repair", "phone repair")),
        new DefaultTerm(EXCLUDED_TERM, "拆机评测", List.of("teardown review"), List.of("teardown", "product review", "unboxing")),
        new DefaultTerm(EXCLUDED_TERM, "个人评测", List.of("individual product review"), List.of("personal review", "unboxing", "consumer review")),
        new DefaultTerm(EXCLUDED_TERM, "游戏玩家", List.of("gaming consumer"), List.of("gaming", "gamer", "consumer PC")),
        new DefaultTerm(EXCLUDED_TERM, "游戏电脑装机", List.of("gaming PC build"), List.of("gaming PC", "PC build", "consumer PC")));
  }

  private List<ProductSeed> productSeeds() {
    return List.of(
        new ProductSeed(
            "信息通信行业",
            List.of("information and communications technology industry", "ICT industry", "ICT infrastructure market"),
            List.of("ICT industry", "ICT infrastructure", "network infrastructure", "enterprise technology", "telecom infrastructure"),
            List.of("partner_locator", "exhibition", "association", "company_directory", "tender"),
            List.of("系统集成商", "通信工程承包商", "ICT项目总包商", "政企采购负责人", "电信/ISP工程商"),
            List.of("通信基础设施建设", "数据中心建设项目", "园区网络升级", "政企终端集采"),
            List.of("终端消费者", "品牌厂商官网", "新闻资讯", "招聘信息")),
        new ProductSeed(
            "企业IT/系统集成",
            List.of("enterprise IT system integration", "IT system integrator", "managed IT service provider"),
            List.of("enterprise IT", "system integration", "managed IT service", "solution provider", "implementation partner"),
            List.of("company_directory", "association", "partner_locator", "exhibition", "tender"),
            List.of("系统集成商", "企业IT服务商", "MSP托管服务商", "增值经销商", "采购经理"),
            List.of("分支机构IT更新", "办公终端批量采购", "云/虚拟化基础设施", "政府信息化采购"),
            List.of("培训课程", "招聘信息", "个人用户", "新闻资讯")),
        new ProductSeed(
            "高科技产品分销",
            List.of("enterprise technology distributor", "ICT hardware distributor", "technology value added reseller"),
            List.of("technology distributor", "ICT hardware distribution", "enterprise hardware reseller", "channel partner", "bulk distributor"),
            List.of("partner_locator", "marketplace", "company_directory", "exhibition", "association"),
            List.of("IT分销商", "增值经销商", "企业设备经销商", "B2B批发商", "手机/电脑批发商"),
            List.of("区域分销拓展", "经销渠道补货", "批量终端换新", "政企终端集采"),
            List.of("零售电商", "个人评测", "二手个人卖家", "报价比价页")),
        new ProductSeed(
            "网络设备",
            List.of("network equipment", "router", "switch", "firewall"),
            List.of("network equipment", "network security", "router", "switch", "firewall"),
            List.of("partner_locator", "exhibition", "company_directory", "tender"),
            List.of("系统集成商", "项目承包商", "经销商"),
            List.of("数据中心建设项目", "基础设施项目", "园区网络升级"),
            List.of("家用路由器", "终端消费者", "招聘信息", "培训课程")),
        new ProductSeed(
            "交换机/路由器",
            List.of("ethernet switch", "network switch", "enterprise router", "Cisco switch", "Huawei router", "TP-Link router"),
            List.of("ethernet switch", "network switch", "router", "optical module", "campus network", "data center network", "Cisco", "Huawei", "TP-Link"),
            List.of("partner_locator", "company_directory", "exhibition", "tender"),
            List.of("系统集成商", "网络工程承包商", "IT分销商", "增值经销商"),
            List.of("数据中心建设项目", "园区网络升级", "机房建设项目", "运营商/ISP扩容"),
            List.of("家用路由器", "终端消费者", "二手个人卖家", "品牌厂商官网")),
        new ProductSeed(
            "光模块/线缆",
            List.of("optical transceiver", "SFP module", "QSFP module", "fiber patch cable", "network cable"),
            List.of("optical transceiver", "SFP", "QSFP", "fiber cable", "network cable", "data center cabling"),
            List.of("partner_locator", "company_directory", "exhibition", "tender"),
            List.of("IT分销商", "网络工程承包商", "数据中心承包商", "B2B批发商"),
            List.of("数据中心建设项目", "机房建设项目", "园区网络升级", "运营商/ISP扩容"),
            List.of("二手个人卖家", "品牌宣传页", "维修教程", "论坛帖子")),
        new ProductSeed(
            "网络安全设备",
            List.of("network security appliance", "firewall appliance", "UTM firewall", "secure gateway"),
            List.of("network security", "firewall appliance", "security gateway", "SOC project", "secure network"),
            List.of("partner_locator", "company_directory", "exhibition", "tender"),
            List.of("系统集成商", "网络工程承包商", "MSP托管服务商", "增值经销商"),
            List.of("数据中心建设项目", "园区网络升级", "政府信息化采购", "安全整改项目"),
            List.of("培训课程", "品牌厂商官网", "个人用户", "新闻资讯")),
        new ProductSeed(
            "服务器/存储",
            List.of("server storage", "enterprise server", "SAN storage", "NAS storage"),
            List.of("server storage", "enterprise server", "data center hardware", "storage system", "IT infrastructure"),
            List.of("partner_locator", "company_directory", "tender", "exhibition"),
            List.of("系统集成商", "数据中心承包商", "IT分销商", "政府/学校/医院信息化部门"),
            List.of("数据中心建设项目", "机房建设项目", "政府信息化采购", "学校/医院网络改造"),
            List.of("个人电脑", "家用NAS", "招聘信息", "品牌厂商官网")),
        new ProductSeed(
            "电脑/笔记本",
            List.of("business laptop", "desktop computer", "enterprise PC", "workstation"),
            List.of("business laptop", "enterprise PC", "desktop computer", "workstation", "endpoint procurement"),
            List.of("marketplace", "company_directory", "tender", "partner_locator"),
            List.of("IT分销商", "经销商", "政府/学校/医院信息化部门", "采购经理"),
            List.of("办公终端批量采购", "政府信息化采购", "学校/医院网络改造", "分支机构IT更新"),
            List.of("个人用户", "二手个人卖家", "游戏玩家", "招聘信息")),
        new ProductSeed(
            "手机/移动终端",
            List.of("smartphone", "mobile device", "tablet", "enterprise mobile device"),
            List.of("smartphone", "mobile device", "tablet", "enterprise mobility", "bulk device purchase"),
            List.of("marketplace", "company_directory", "tender", "exhibition"),
            List.of("IT分销商", "经销商", "采购经理", "政府/学校/医院信息化部门"),
            List.of("移动终端批量采购", "政府信息化采购", "分支机构IT更新", "区域分销拓展"),
            List.of("个人用户", "二手个人卖家", "维修教程", "招聘信息")),
        new ProductSeed(
            "视频会议设备",
            List.of("video conferencing equipment", "meeting room camera", "conference speakerphone", "video bar"),
            List.of("video conferencing", "meeting room upgrade", "collaboration room", "enterprise AV", "hybrid meeting"),
            List.of("company_directory", "partner_locator", "marketplace", "tender"),
            List.of("系统集成商", "企业IT服务商", "弱电工程商", "采购经理"),
            List.of("视频会议系统升级", "办公终端批量采购", "分支机构IT更新", "政府信息化采购"),
            List.of("个人用户", "维修教程", "新闻资讯", "品牌宣传页")),
        new ProductSeed(
            "无线AP/WiFi设备",
            List.of("wireless access point", "WiFi equipment", "enterprise WLAN", "campus WiFi"),
            List.of("wireless access point", "enterprise WLAN", "campus WiFi", "network upgrade", "hotel WiFi"),
            List.of("partner_locator", "company_directory", "exhibition", "tender"),
            List.of("系统集成商", "弱电工程商", "网络工程承包商", "MSP托管服务商"),
            List.of("园区网络升级", "酒店/门店无线覆盖", "学校/医院网络改造", "分支机构IT更新"),
            List.of("家用路由器", "个人用户", "培训课程", "品牌厂商官网")),
        new ProductSeed(
            "ICT基础设施",
            List.of("ICT infrastructure", "network infrastructure", "enterprise ICT equipment"),
            List.of("ICT infrastructure", "network infrastructure", "enterprise network", "data center infrastructure", "telecom infrastructure"),
            List.of("partner_locator", "exhibition", "company_directory", "tender"),
            List.of("系统集成商", "通信工程承包商", "ICT项目总包商", "政企采购负责人"),
            List.of("通信基础设施建设", "数据中心建设项目", "机房弱电工程", "政企终端集采"),
            List.of("终端消费者", "品牌厂商官网", "新闻资讯", "招聘信息")),
        new ProductSeed(
            "企业终端设备",
            List.of("enterprise endpoint devices", "business laptops", "enterprise smartphones"),
            List.of("enterprise endpoint", "business laptop", "enterprise smartphone", "endpoint procurement", "bulk device purchase"),
            List.of("marketplace", "company_directory", "tender", "partner_locator"),
            List.of("IT分销商", "手机/电脑批发商", "政企采购负责人"),
            List.of("办公终端批量采购", "移动终端批量采购", "政企终端集采"),
            List.of("零售电商", "个人评测", "游戏电脑装机", "二手个人卖家")),
        new ProductSeed(
            "消费电子批发",
            List.of("consumer electronics wholesale", "mobile phone wholesaler", "computer wholesaler"),
            List.of("consumer electronics wholesale", "mobile phone wholesale", "computer wholesale", "channel replenishment", "bulk distributor"),
            List.of("marketplace", "company_directory", "exhibition", "partner_locator"),
            List.of("手机/电脑批发商", "B2B批发商", "企业设备经销商"),
            List.of("经销渠道补货", "区域分销拓展", "批量终端换新"),
            List.of("零售电商", "个人评测", "个人维修店", "游戏电脑装机")),
        new ProductSeed(
            "机房/弱电工程设备",
            List.of("server room low voltage equipment", "structured cabling equipment", "data center infrastructure equipment"),
            List.of("server room equipment", "low voltage engineering", "structured cabling", "data center infrastructure", "network cabling"),
            List.of("company_directory", "association", "exhibition", "tender"),
            List.of("机房工程商", "弱电工程商", "结构化布线承包商"),
            List.of("机房弱电工程", "机房建设项目", "楼宇弱电智能化"),
            List.of("个人用户", "维修教程", "用户手册", "品牌宣传页")),
        new ProductSeed(
            "实验室仪器",
            List.of("laboratory equipment", "scientific instruments", "lab supplier"),
            List.of("laboratory equipment", "scientific instruments", "lab supplies", "research procurement"),
            List.of("association", "company_directory", "exhibition", "tender"),
            List.of("实验室供应商", "科研机构采购", "经销商"),
            List.of("政府采购", "科研设备更新", "实验室建设项目"),
            List.of("培训课程", "论文", "学生", "招聘信息")),
        new ProductSeed(
            "工业阀门",
            List.of("industrial valves", "valve distributor", "process equipment supplier"),
            List.of("industrial valves", "process equipment", "plant maintenance", "EPC procurement"),
            List.of("company_directory", "association", "exhibition", "tender"),
            List.of("EPC工程商", "项目承包商", "经销商"),
            List.of("工厂扩建", "设备维护", "公开采购"),
            List.of("家用", "培训课程", "招聘信息", "新闻资讯")),
        new ProductSeed(
            "安防设备",
            List.of("security equipment", "surveillance", "access control"),
            List.of("security equipment", "surveillance system", "access control", "security project"),
            List.of("partner_locator", "exhibition", "company_directory", "tender"),
            List.of("系统集成商", "弱电工程商", "项目承包商"),
            List.of("安防项目", "园区升级", "政府采购"),
            List.of("家用摄像头", "个人用户", "培训课程", "招聘信息")),
        new ProductSeed(
            "Office插件",
            List.of("office add-in", "office plugin", "microsoft 365 add-in"),
            List.of("office add-in", "microsoft 365 add-in", "productivity plugin", "excel add-in"),
            List.of("marketplace", "developer_community", "company_directory"),
            List.of("IT管理员", "运营负责人", "软件采购"),
            List.of("办公自动化", "流程提效", "团队协作"),
            List.of("免费模板", "破解软件", "培训课程", "招聘信息")));
  }

  private ProductSeed productSeed(String labelZh) {
    return productSeeds().stream()
        .filter(seed -> seed.labelZh().equals(labelZh))
        .findFirst()
        .orElse(productSeeds().getFirst());
  }

  @SafeVarargs
  private final <T> List<T> merge(List<? extends T>... groups) {
    Set<T> values = new LinkedHashSet<>();
    for (List<? extends T> group : groups) {
      if (group != null) {
        group.stream().filter(item -> item != null).forEach(values::add);
      }
    }
    return List.copyOf(values);
  }

  private List<String> firstNonEmpty(List<String> preferred, List<String> fallback) {
    List<String> cleaned = cleanList(preferred);
    return cleaned.isEmpty() ? cleanList(fallback) : cleaned;
  }

  private List<String> cleanList(List<String> values) {
    if (values == null) {
      return List.of();
    }
    return values.stream()
        .map(this::clean)
        .filter(item -> !item.isBlank())
        .filter(item -> !looksCorruptedLabel(item))
        .distinct()
        .toList();
  }

  private String clean(String value) {
    return TextGuards.clean(value);
  }

  private boolean looksCorruptedLabel(String value) {
    return TextGuards.looksCorruptedLabel(value);
  }

  private String normalize(String value) {
    return clean(value).toLowerCase(Locale.ROOT);
  }

  private boolean containsAny(String text, String... needles) {
    String normalized = normalize(text);
    for (String needle : needles) {
      if (!needle.isBlank() && normalized.contains(normalize(needle))) {
        return true;
      }
    }
    return false;
  }

  private record DefaultTerm(String type, String labelZh, List<String> aliasesEn, List<String> normalizedTerms) {}

  private record ProfessionalAlignment(List<String> aliasesEn, List<String> normalizedTerms, String status) {}

  private record ProductAlignment(
      List<String> aliasesEn,
      List<String> normalizedTerms,
      List<String> recommendedSourceTypes,
      List<String> defaultBuyerRoles,
      List<String> defaultProjectScenarios,
      List<String> defaultExcludedTerms,
      String status) {}

  private record ProductSeed(
      String labelZh,
      List<String> aliasesEn,
      List<String> normalizedTerms,
      List<String> recommendedSourceTypes,
      List<String> defaultBuyerRoles,
      List<String> defaultProjectScenarios,
      List<String> defaultExcludedTerms) {
    ProductAlignment toAlignment() {
      return new ProductAlignment(
          aliasesEn,
          normalizedTerms,
          recommendedSourceTypes,
          defaultBuyerRoles,
          defaultProjectScenarios,
          defaultExcludedTerms,
          "aligned");
    }
  }
}
