package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesSourceFetchJob;
import org.jeecg.modules.salesintel.mapper.SalesSourceFetchJobMapper;
import org.jeecg.modules.salesintel.service.ISalesSourceFetchJobService;
import org.springframework.stereotype.Service;

@Service
public class SalesSourceFetchJobServiceImpl
    extends ServiceImpl<SalesSourceFetchJobMapper, SalesSourceFetchJob>
    implements ISalesSourceFetchJobService {}
