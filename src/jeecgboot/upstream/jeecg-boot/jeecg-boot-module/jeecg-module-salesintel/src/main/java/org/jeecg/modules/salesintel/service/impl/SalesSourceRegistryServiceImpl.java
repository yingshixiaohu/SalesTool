package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesSourceRegistry;
import org.jeecg.modules.salesintel.mapper.SalesSourceRegistryMapper;
import org.jeecg.modules.salesintel.service.ISalesSourceRegistryService;
import org.springframework.stereotype.Service;

@Service
public class SalesSourceRegistryServiceImpl
    extends ServiceImpl<SalesSourceRegistryMapper, SalesSourceRegistry>
    implements ISalesSourceRegistryService {}
