package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesProductCatalog;
import org.jeecg.modules.salesintel.service.ISalesProductCatalogService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 产品库")
@RestController
@RequestMapping("/salesintel/productCatalog")
@PermissionData(pageComponent = "salesintel/library/index")
public class SalesProductCatalogController
    extends AbstractSalesIntelCrudController<SalesProductCatalog, ISalesProductCatalogService> {
    private final ISalesProductCatalogService salesProductCatalogService;

    public SalesProductCatalogController(ISalesProductCatalogService salesProductCatalogService) {
        this.salesProductCatalogService = salesProductCatalogService;
    }

    @Override
    protected ISalesProductCatalogService service() {
        return salesProductCatalogService;
    }

    @Override
    protected Class<SalesProductCatalog> entityClass() {
        return SalesProductCatalog.class;
    }

    @Override
    protected String exportName() {
        return "销售产品库";
    }
}
