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
@Schema(description = "获客源计划诊断")
@TableName("source_plan_items")
public class SalesSourcePlanItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String runId;
    private String sourceId;

    @Excel(name = "源名称", width = 30)
    private String name;

    @Excel(name = "源类型", width = 18)
    private String sourceType;

    @Excel(name = "源URL", width = 48)
    private String url;

    @Excel(name = "状态", width = 14)
    private String status;

    @Excel(name = "选择原因", width = 50)
    private String reason;

    @Excel(name = "数据模式", width = 22)
    private String dataMode;

    @Excel(name = "模式说明", width = 60)
    private String dataModeNote;

    @Excel(name = "证据页数", width = 12)
    private Integer evidencePages;

    private String lastFetchStatus;
    private String lastFetchError;

    @Excel(name = "诊断说明", width = 70)
    private String diagnosticNote;

    @Excel(name = "下一步动作", width = 70)
    private String nextAction;
}
