package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesInquiry;
import org.jeecg.modules.salesintel.mapper.SalesInquiryMapper;
import org.jeecg.modules.salesintel.service.ISalesInquiryService;
import org.springframework.stereotype.Service;

@Service
public class SalesInquiryServiceImpl
    extends ServiceImpl<SalesInquiryMapper, SalesInquiry>
    implements ISalesInquiryService {}
