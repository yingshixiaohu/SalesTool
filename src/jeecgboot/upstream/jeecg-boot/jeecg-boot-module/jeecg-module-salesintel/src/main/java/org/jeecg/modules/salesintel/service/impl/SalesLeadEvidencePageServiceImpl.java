package org.jeecg.modules.salesintel.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.salesintel.entity.SalesLeadEvidencePage;
import org.jeecg.modules.salesintel.mapper.SalesLeadEvidencePageMapper;
import org.jeecg.modules.salesintel.service.ISalesLeadEvidencePageService;
import org.springframework.stereotype.Service;

@Service
public class SalesLeadEvidencePageServiceImpl
    extends ServiceImpl<SalesLeadEvidencePageMapper, SalesLeadEvidencePage>
    implements ISalesLeadEvidencePageService {}
