package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesSourceRegistry;
import org.jeecg.modules.salesintel.service.ISalesSourceRegistryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 获客源目录")
@RestController
@RequestMapping("/salesintel/sourceRegistry")
@PermissionData(pageComponent = "salesintel/library/index")
public class SalesSourceRegistryController
    extends AbstractSalesIntelCrudController<SalesSourceRegistry, ISalesSourceRegistryService> {
    private final ISalesSourceRegistryService salesSourceRegistryService;

    public SalesSourceRegistryController(ISalesSourceRegistryService salesSourceRegistryService) {
        this.salesSourceRegistryService = salesSourceRegistryService;
    }

    @Override
    protected ISalesSourceRegistryService service() {
        return salesSourceRegistryService;
    }

    @Override
    protected Class<SalesSourceRegistry> entityClass() {
        return SalesSourceRegistry.class;
    }

    @Override
    protected String exportName() {
        return "获客源目录";
    }
}
