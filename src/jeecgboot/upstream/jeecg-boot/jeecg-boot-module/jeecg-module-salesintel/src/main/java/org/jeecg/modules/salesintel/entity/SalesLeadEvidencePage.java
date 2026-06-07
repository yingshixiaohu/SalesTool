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
@Schema(description = "获客证据页")
@TableName("lead_evidence_pages")
public class SalesLeadEvidencePage implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    @Excel(name = "租户ID", width = 18)
    private String tenantId;

    private String leadId;
    private String sourceId;

    @Excel(name = "证据URL", width = 48)
    private String url;

    @Excel(name = "页面标题", width = 32)
    private String pageTitle;

    @Excel(name = "页面摘录", width = 60)
    private String excerpt;

    @Excel(name = "联系方式来源", width = 28)
    private String contactSource;

    @Excel(name = "数据模式", width = 24)
    private String dataMode;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date fetchedAt;
}
