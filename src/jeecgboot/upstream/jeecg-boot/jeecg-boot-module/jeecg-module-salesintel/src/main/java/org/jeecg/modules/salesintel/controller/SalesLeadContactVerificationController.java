package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesLeadContactVerification;
import org.jeecg.modules.salesintel.service.ISalesLeadContactVerificationService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 联系方式验证")
@RestController
@RequestMapping("/salesintel/contactVerification")
@PermissionData(pageComponent = "salesintel/lead/index")
public class SalesLeadContactVerificationController
    extends AbstractSalesIntelCrudController<SalesLeadContactVerification, ISalesLeadContactVerificationService> {
    private final ISalesLeadContactVerificationService salesLeadContactVerificationService;

    public SalesLeadContactVerificationController(ISalesLeadContactVerificationService salesLeadContactVerificationService) {
        this.salesLeadContactVerificationService = salesLeadContactVerificationService;
    }

    @Override
    protected ISalesLeadContactVerificationService service() {
        return salesLeadContactVerificationService;
    }

    @Override
    protected Class<SalesLeadContactVerification> entityClass() {
        return SalesLeadContactVerification.class;
    }

    @Override
    protected String exportName() {
        return "联系方式验证";
    }
}
