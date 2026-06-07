package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesQuoteRecord;
import org.jeecg.modules.salesintel.service.ISalesQuoteRecordService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 报价记录")
@RestController
@RequestMapping("/salesintel/quoteRecord")
@PermissionData(pageComponent = "salesintel/records/index")
public class SalesQuoteRecordController
    extends AbstractSalesIntelCrudController<SalesQuoteRecord, ISalesQuoteRecordService> {
    private final ISalesQuoteRecordService salesQuoteRecordService;

    public SalesQuoteRecordController(ISalesQuoteRecordService salesQuoteRecordService) {
        this.salesQuoteRecordService = salesQuoteRecordService;
    }

    @Override
    protected ISalesQuoteRecordService service() {
        return salesQuoteRecordService;
    }

    @Override
    protected Class<SalesQuoteRecord> entityClass() {
        return SalesQuoteRecord.class;
    }

    @Override
    protected String exportName() {
        return "报价记录";
    }
}
