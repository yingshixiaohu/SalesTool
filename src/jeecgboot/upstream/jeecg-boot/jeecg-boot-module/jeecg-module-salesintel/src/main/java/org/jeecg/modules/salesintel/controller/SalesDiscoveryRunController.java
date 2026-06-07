package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesDiscoveryRun;
import org.jeecg.modules.salesintel.service.ISalesDiscoveryRunService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 自动获客运行")
@RestController
@RequestMapping("/salesintel/discoveryRun")
@PermissionData(pageComponent = "salesintel/lead/index")
public class SalesDiscoveryRunController
    extends AbstractSalesIntelCrudController<SalesDiscoveryRun, ISalesDiscoveryRunService> {
    private final ISalesDiscoveryRunService salesDiscoveryRunService;

    public SalesDiscoveryRunController(ISalesDiscoveryRunService salesDiscoveryRunService) {
        this.salesDiscoveryRunService = salesDiscoveryRunService;
    }

    @Override
    protected ISalesDiscoveryRunService service() {
        return salesDiscoveryRunService;
    }

    @Override
    protected Class<SalesDiscoveryRun> entityClass() {
        return SalesDiscoveryRun.class;
    }

    @Override
    protected String exportName() {
        return "自动获客运行";
    }
}
