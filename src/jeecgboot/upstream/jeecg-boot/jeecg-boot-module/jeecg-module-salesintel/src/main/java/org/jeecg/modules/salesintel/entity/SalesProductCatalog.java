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
@Schema(description = "销售产品库")
@TableName("product_catalog")
public class SalesProductCatalog implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "ID")
    private String id;

    @Excel(name = "租户ID", width = 18)
    @Schema(description = "租户ID")
    private String tenantId;

    @Excel(name = "归属用户ID", width = 18)
    @Schema(description = "归属用户ID")
    private String ownerUserId;

    @Excel(name = "型号/SKU", width = 24)
    @Schema(description = "型号/SKU")
    private String sku;

    @Excel(name = "产品名称", width = 32)
    @Schema(description = "产品名称")
    private String name;

    @Excel(name = "品牌", width = 18)
    @Schema(description = "品牌")
    private String brand;

    @Excel(name = "品类", width = 18)
    @Schema(description = "品类")
    private String category;

    @Excel(name = "成本USD", width = 16)
    @Schema(description = "成本USD")
    private BigDecimal costUsd;

    @Excel(name = "币种", width = 10)
    @Schema(description = "币种")
    private String currency;

    @Excel(name = "更新时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updatedAt;
}
