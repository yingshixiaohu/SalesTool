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
@Schema(description = "线索联系方式可信度验证")
@TableName("lead_contact_verifications")
public class SalesLeadContactVerification implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String sourceId;
    private String evidencePageId;

    @Excel(name = "联系方式", width = 32)
    private String contactValue;

    @Excel(name = "类型", width = 12)
    private String contactType;

    @Excel(name = "验证状态", width = 20)
    private String status;

    @Excel(name = "可信分", width = 10)
    private Integer score;

    @Excel(name = "风险标签", width = 40)
    private String riskLabels;

    @Excel(name = "解释", width = 70)
    private String explanation;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date verifiedAt;
}
