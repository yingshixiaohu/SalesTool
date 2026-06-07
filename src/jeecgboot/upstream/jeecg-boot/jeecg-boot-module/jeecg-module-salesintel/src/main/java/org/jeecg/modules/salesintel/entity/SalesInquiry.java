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
@Schema(description = "销售询盘")
@TableName("inquiries")
public class SalesInquiry implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String ownerUserId;

    @Excel(name = "客户公司", width = 32)
    private String customerCompany;

    @Excel(name = "国家/地区", width = 18)
    private String country;

    @Excel(name = "来源", width = 18)
    private String source;

    @Excel(name = "状态", width = 18)
    private String status;

    @Excel(name = "是否紧急", width = 12)
    private Boolean urgent;

    @Excel(name = "原始询盘", width = 60)
    private String rawText;

    @Excel(name = "来源上下文", width = 60)
    private String sourceContext;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdAt;
}
