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
@Schema(description = "自动获客运行")
@TableName("discovery_runs")
public class SalesDiscoveryRun implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String ownerUserId;

    @Excel(name = "产品画像", width = 42)
    private String productDescription;

    @Excel(name = "国家/地区", width = 18)
    private String region;

    @Excel(name = "买家角色", width = 34)
    private String buyerRoles;

    @Excel(name = "项目场景", width = 34)
    private String scenarios;

    @Excel(name = "状态", width = 14)
    private String status;

    @Excel(name = "候选公司", width = 12)
    private Integer seedCompanies;

    @Excel(name = "高分线索", width = 12)
    private Integer highScoreLeads;

    @Excel(name = "有联系方式", width = 12)
    private Integer reachableLeads;

    @Excel(name = "可转报价", width = 12)
    private Integer convertibleLeads;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createdAt;
}
