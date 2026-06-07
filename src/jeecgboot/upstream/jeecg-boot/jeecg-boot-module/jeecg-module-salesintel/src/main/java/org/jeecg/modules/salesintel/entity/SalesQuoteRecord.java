package org.jeecg.modules.salesintel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "报价记录")
@TableName("quote_records")
public class SalesQuoteRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String ownerUserId;
    private String inquiryId;

    @Excel(name = "客户公司", width = 32)
    private String customerCompany;

    @Excel(name = "币种", width = 10)
    private String currency;

    @Excel(name = "汇率", width = 14)
    private BigDecimal exchangeRate;

    @Excel(name = "汇率来源", width = 26)
    private String exchangeRateSource;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date exchangeRateFetchedAt;

    @Excel(name = "模板", width = 18)
    private String template;

    @Excel(name = "报价文本", width = 60)
    private String quoteText;

    @Excel(name = "AI建议", width = 60)
    private String aiSuggestion;

    @Excel(name = "人工确认", width = 12)
    private Boolean manualConfirmed;

    private String fileId;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdAt;
}
