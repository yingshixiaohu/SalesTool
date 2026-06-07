package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesLeadContactVerification;
import org.jeecg.modules.salesintel.mapper.SalesLeadContactVerificationMapper;
import org.jeecg.modules.salesintel.service.ISalesLeadContactVerificationService;
import org.springframework.stereotype.Service;

@Service
public class SalesLeadContactVerificationServiceImpl
    extends ServiceImpl<SalesLeadContactVerificationMapper, SalesLeadContactVerification>
    implements ISalesLeadContactVerificationService {}
