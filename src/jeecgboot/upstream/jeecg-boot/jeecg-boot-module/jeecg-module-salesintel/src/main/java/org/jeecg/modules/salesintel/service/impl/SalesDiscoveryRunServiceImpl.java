package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesDiscoveryRun;
import org.jeecg.modules.salesintel.mapper.SalesDiscoveryRunMapper;
import org.jeecg.modules.salesintel.service.ISalesDiscoveryRunService;
import org.springframework.stereotype.Service;

@Service
public class SalesDiscoveryRunServiceImpl
    extends ServiceImpl<SalesDiscoveryRunMapper, SalesDiscoveryRun>
    implements ISalesDiscoveryRunService {}
