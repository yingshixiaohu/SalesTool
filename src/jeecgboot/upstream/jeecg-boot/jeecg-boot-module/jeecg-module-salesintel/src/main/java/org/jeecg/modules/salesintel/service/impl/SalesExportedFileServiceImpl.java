package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesExportedFile;
import org.jeecg.modules.salesintel.mapper.SalesExportedFileMapper;
import org.jeecg.modules.salesintel.service.ISalesExportedFileService;
import org.springframework.stereotype.Service;

@Service
public class SalesExportedFileServiceImpl
    extends ServiceImpl<SalesExportedFileMapper, SalesExportedFile>
    implements ISalesExportedFileService {}
