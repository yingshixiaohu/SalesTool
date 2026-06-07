package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesLead;
import org.jeecg.modules.salesintel.service.ISalesLeadService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 获客线索")
@RestController
@RequestMapping("/salesintel/lead")
@PermissionData(pageComponent = "salesintel/lead/index")
public class SalesLeadController
    extends AbstractSalesIntelCrudController<SalesLead, ISalesLeadService> {
    private final ISalesLeadService salesLeadService;

    public SalesLeadController(ISalesLeadService salesLeadService) {
        this.salesLeadService = salesLeadService;
    }

    @Override
    protected ISalesLeadService service() {
        return salesLeadService;
    }

    @Override
    protected Class<SalesLead> entityClass() {
        return SalesLead.class;
    }

    @Override
    protected String exportName() {
        return "获客线索";
    }
}
