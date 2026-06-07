package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesLead;
import org.jeecg.modules.salesintel.mapper.SalesLeadMapper;
import org.jeecg.modules.salesintel.service.ISalesLeadService;
import org.springframework.stereotype.Service;

@Service
public class SalesLeadServiceImpl
    extends ServiceImpl<SalesLeadMapper, SalesLead>
    implements ISalesLeadService {}
