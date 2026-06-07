package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesInquiry;
import org.jeecg.modules.salesintel.service.ISalesInquiryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 询盘")
@RestController
@RequestMapping("/salesintel/inquiry")
@PermissionData(pageComponent = "salesintel/quote/index")
public class SalesInquiryController
    extends AbstractSalesIntelCrudController<SalesInquiry, ISalesInquiryService> {
    private final ISalesInquiryService salesInquiryService;

    public SalesInquiryController(ISalesInquiryService salesInquiryService) {
        this.salesInquiryService = salesInquiryService;
    }

    @Override
    protected ISalesInquiryService service() {
        return salesInquiryService;
    }

    @Override
    protected Class<SalesInquiry> entityClass() {
        return SalesInquiry.class;
    }

    @Override
    protected String exportName() {
        return "销售询盘";
    }
}
