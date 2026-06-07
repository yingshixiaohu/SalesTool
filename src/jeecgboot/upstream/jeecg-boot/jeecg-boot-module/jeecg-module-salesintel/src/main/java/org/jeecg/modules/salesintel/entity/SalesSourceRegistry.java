package org.jeecg.modules.salesintel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.Date;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "销售获客源目录")
@TableName("source_registry")
public class SalesSourceRegistry implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "ID")
    private String id;

    @Excel(name = "租户ID", width = 18)
    private String tenantId;

    @Excel(name = "源名称", width = 32)
    private String name;

    @Excel(name = "源类型", width = 18)
    private String sourceType;

    @Excel(name = "URL", width = 48)
    private String url;

    @Excel(name = "覆盖国家", width = 42)
    private String countries;

    @Excel(name = "产品标签", width = 42)
    private String productTags;

    @Excel(name = "买家角色", width = 42)
    private String buyerRoles;

    @Excel(name = "项目场景", width = 42)
    private String scenarios;

    @Excel(name = "状态", width = 12)
    private String status;

    @Excel(name = "健康状态", width = 14)
    private String healthStatus;

    @Excel(name = "刷新策略", width = 26)
    private String refreshPolicy;

    @Excel(name = "刷新时区", width = 20)
    private String refreshTimezone;

    @Excel(name = "刷新周期", width = 14)
    private String refreshCycle;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastRefreshedAt;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextRefreshAt;

    private String lastFetchStatus;
    private String lastFetchError;
    private String lastFetchJobId;
    private Integer lastFetchEvidenceCount;
    private String countryFocus;
    private String productCategory;
    private String buyerRoleFocus;
    private String projectScenario;
    private String discoveryQuery;
    private Integer discoveryConfidence;
    private String discoveryReason;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date discoveredAt;

    private String reviewedByUserId;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewedAt;

    private Integer qualityScore;
    private Boolean isCandidate;
}
