package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesSourcePlanItem;
import org.jeecg.modules.salesintel.mapper.SalesSourcePlanItemMapper;
import org.jeecg.modules.salesintel.service.ISalesSourcePlanItemService;
import org.springframework.stereotype.Service;

@Service
public class SalesSourcePlanItemServiceImpl
    extends ServiceImpl<SalesSourcePlanItemMapper, SalesSourcePlanItem>
    implements ISalesSourcePlanItemService {}
