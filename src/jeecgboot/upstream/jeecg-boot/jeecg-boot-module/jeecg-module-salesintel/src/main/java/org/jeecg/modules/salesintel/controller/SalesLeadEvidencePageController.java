package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesLeadEvidencePage;
import org.jeecg.modules.salesintel.service.ISalesLeadEvidencePageService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 线索证据页")
@RestController
@RequestMapping("/salesintel/leadEvidence")
@PermissionData(pageComponent = "salesintel/lead/index")
public class SalesLeadEvidencePageController
    extends AbstractSalesIntelCrudController<SalesLeadEvidencePage, ISalesLeadEvidencePageService> {
    private final ISalesLeadEvidencePageService salesLeadEvidencePageService;

    public SalesLeadEvidencePageController(ISalesLeadEvidencePageService salesLeadEvidencePageService) {
        this.salesLeadEvidencePageService = salesLeadEvidencePageService;
    }

    @Override
    protected ISalesLeadEvidencePageService service() {
        return salesLeadEvidencePageService;
    }

    @Override
    protected Class<SalesLeadEvidencePage> entityClass() {
        return SalesLeadEvidencePage.class;
    }

    @Override
    protected String exportName() {
        return "线索证据页";
    }
}
