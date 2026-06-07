package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesQuoteRecord;
import org.jeecg.modules.salesintel.mapper.SalesQuoteRecordMapper;
import org.jeecg.modules.salesintel.service.ISalesQuoteRecordService;
import org.springframework.stereotype.Service;

@Service
public class SalesQuoteRecordServiceImpl
    extends ServiceImpl<SalesQuoteRecordMapper, SalesQuoteRecord>
    implements ISalesQuoteRecordService {}
