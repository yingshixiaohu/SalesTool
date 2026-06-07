package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesSourcePlanItem;
import org.jeecg.modules.salesintel.service.ISalesSourcePlanItemService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 源计划诊断")
@RestController
@RequestMapping("/salesintel/sourcePlan")
@PermissionData(pageComponent = "salesintel/lead/index")
public class SalesSourcePlanItemController
    extends AbstractSalesIntelCrudController<SalesSourcePlanItem, ISalesSourcePlanItemService> {
    private final ISalesSourcePlanItemService salesSourcePlanItemService;

    public SalesSourcePlanItemController(ISalesSourcePlanItemService salesSourcePlanItemService) {
        this.salesSourcePlanItemService = salesSourcePlanItemService;
    }

    @Override
    protected ISalesSourcePlanItemService service() {
        return salesSourcePlanItemService;
    }

    @Override
    protected Class<SalesSourcePlanItem> entityClass() {
        return SalesSourcePlanItem.class;
    }

    @Override
    protected String exportName() {
        return "源计划诊断";
    }
}
