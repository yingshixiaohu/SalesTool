package org.jeecg.modules.salesintel.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.jeecg.common.aspect.annotation.PermissionData;
import org.jeecg.modules.salesintel.entity.SalesExportedFile;
import org.jeecg.modules.salesintel.service.ISalesExportedFileService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "SalesIntel 导出文件")
@RestController
@RequestMapping("/salesintel/exportedFile")
@PermissionData(pageComponent = "salesintel/records/index")
public class SalesExportedFileController
    extends AbstractSalesIntelCrudController<SalesExportedFile, ISalesExportedFileService> {
    private final ISalesExportedFileService salesExportedFileService;

    public SalesExportedFileController(ISalesExportedFileService salesExportedFileService) {
        this.salesExportedFileService = salesExportedFileService;
    }

    @Override
    protected ISalesExportedFileService service() {
        return salesExportedFileService;
    }

    @Override
    protected Class<SalesExportedFile> entityClass() {
        return SalesExportedFile.class;
    }

    @Override
    protected String exportName() {
        return "导出文件";
    }
}
