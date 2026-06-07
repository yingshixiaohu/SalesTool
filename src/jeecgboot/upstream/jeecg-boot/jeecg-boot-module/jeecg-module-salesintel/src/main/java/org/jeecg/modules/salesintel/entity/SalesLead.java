package org.jeecg.modules.salesintel.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecgframework.poi.excel.annotation.Excel;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Schema(description = "自动获客线索")
@TableName("leads")
public class SalesLead implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String runId;
    private String tenantId;
    private String ownerUserId;

    @Excel(name = "公司名称", width = 32)
    private String companyName;

    @Excel(name = "国家/地区", width = 18)
    private String region;

    @Excel(name = "网站/证据URL", width = 48)
    private String website;

    @Excel(name = "线索类型", width = 16)
    private String route;

    @Excel(name = "评分", width = 10)
    private Integer score;

    @Excel(name = "摘要", width = 60)
    private String summary;

    @Excel(name = "联系方式", width = 42)
    private String contacts;

    @Excel(name = "证据链", width = 80)
    private String evidence;

    @Excel(name = "已转询盘", width = 12)
    private Boolean converted;
}
