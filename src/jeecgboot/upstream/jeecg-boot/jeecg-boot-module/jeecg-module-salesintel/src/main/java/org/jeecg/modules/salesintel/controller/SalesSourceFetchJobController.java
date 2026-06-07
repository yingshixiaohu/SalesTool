package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesSourceFetchJob;
import org.jeecg.modules.salesintel.service.ISalesSourceFetchJobService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 源抓取任务")
@RestController
@RequestMapping("/salesintel/sourceFetchJob")
@PermissionData(pageComponent = "salesintel/library/index")
public class SalesSourceFetchJobController
    extends AbstractSalesIntelCrudController<SalesSourceFetchJob, ISalesSourceFetchJobService> {
    private final ISalesSourceFetchJobService salesSourceFetchJobService;

    public SalesSourceFetchJobController(ISalesSourceFetchJobService salesSourceFetchJobService) {
        this.salesSourceFetchJobService = salesSourceFetchJobService;
    }

    @Override
    protected ISalesSourceFetchJobService service() {
        return salesSourceFetchJobService;
    }

    @Override
    protected Class<SalesSourceFetchJob> entityClass() {
        return SalesSourceFetchJob.class;
    }

    @Override
    protected String exportName() {
        return "源抓取任务";
    }
}
