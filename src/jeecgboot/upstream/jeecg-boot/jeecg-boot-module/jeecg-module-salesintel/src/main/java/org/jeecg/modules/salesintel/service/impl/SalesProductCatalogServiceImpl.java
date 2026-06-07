package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesProductCatalog;
import org.jeecg.modules.salesintel.mapper.SalesProductCatalogMapper;
import org.jeecg.modules.salesintel.service.ISalesProductCatalogService;
import org.springframework.stereotype.Service;

@Service
public class SalesProductCatalogServiceImpl
    extends ServiceImpl<SalesProductCatalogMapper, SalesProductCatalog>
    implements ISalesProductCatalogService {}
