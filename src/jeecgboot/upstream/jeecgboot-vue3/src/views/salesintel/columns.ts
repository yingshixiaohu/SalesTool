import { BasicColumn, FormSchema } from '/@/components/Table';

export const commonSearchSchemas: FormSchema[] = [
  {
    label: '关键词',
    field: 'keyword',
    component: 'Input',
    colProps: { span: 6 },
  },
];

export const productColumns: BasicColumn[] = [
  { title: '型号/SKU', dataIndex: 'sku', width: 180 },
  { title: '产品名称', dataIndex: 'name', width: 220 },
  { title: '品牌', dataIndex: 'brand', width: 120 },
  { title: '品类', dataIndex: 'category', width: 140 },
  { title: '成本USD', dataIndex: 'costUsd', width: 120 },
  { title: '币种', dataIndex: 'currency', width: 80 },
  { title: '更新时间', dataIndex: 'updatedAt', width: 180 },
];

export const sourceColumns: BasicColumn[] = [
  { title: '源名称', dataIndex: 'name', width: 240 },
  { title: '源类型', dataIndex: 'sourceType', width: 140 },
  { title: '覆盖国家', dataIndex: 'countries', width: 260 },
  { title: '产品标签', dataIndex: 'productTags', width: 260 },
  { title: '健康状态', dataIndex: 'healthStatus', width: 120 },
  { title: '最近抓取', dataIndex: 'lastFetchStatus', width: 120 },
  { title: '证据页数', dataIndex: 'lastFetchEvidenceCount', width: 100 },
  { title: '下次刷新', dataIndex: 'nextRefreshAt', width: 180 },
];

export const evidenceColumns: BasicColumn[] = [
  { title: '页面标题', dataIndex: 'pageTitle', width: 260 },
  { title: '证据URL', dataIndex: 'url', width: 320 },
  { title: '联系方式来源', dataIndex: 'contactSource', width: 180 },
  { title: '数据模式', dataIndex: 'dataMode', width: 160 },
  { title: '抓取时间', dataIndex: 'fetchedAt', width: 180 },
];

export const discoveryRunColumns: BasicColumn[] = [
  { title: '产品画像', dataIndex: 'productDescription', width: 320 },
  { title: '国家/地区', dataIndex: 'region', width: 140 },
  { title: '买家角色', dataIndex: 'buyerRoles', width: 260 },
  { title: '项目场景', dataIndex: 'scenarios', width: 260 },
  { title: '状态', dataIndex: 'status', width: 100 },
  { title: '候选公司', dataIndex: 'seedCompanies', width: 100 },
  { title: '高分线索', dataIndex: 'highScoreLeads', width: 100 },
  { title: '有联系方式', dataIndex: 'reachableLeads', width: 110 },
  { title: '创建时间', dataIndex: 'createdAt', width: 180 },
];

export const leadColumns: BasicColumn[] = [
  { title: '公司名称', dataIndex: 'companyName', width: 260 },
  { title: '国家/地区', dataIndex: 'region', width: 120 },
  { title: '评分', dataIndex: 'score', width: 80 },
  { title: '线索类型', dataIndex: 'route', width: 120 },
  { title: '网站/证据URL', dataIndex: 'website', width: 320 },
  { title: '联系方式', dataIndex: 'contacts', width: 240 },
  { title: '摘要', dataIndex: 'summary', width: 420 },
];

export const sourcePlanColumns: BasicColumn[] = [
  { title: '源名称', dataIndex: 'name', width: 240 },
  { title: '源类型', dataIndex: 'sourceType', width: 140 },
  { title: '数据模式', dataIndex: 'dataMode', width: 180 },
  { title: '证据页数', dataIndex: 'evidencePages', width: 100 },
  { title: '抓取状态', dataIndex: 'lastFetchStatus', width: 120 },
  { title: '诊断说明', dataIndex: 'diagnosticNote', width: 420 },
  { title: '下一步动作', dataIndex: 'nextAction', width: 420 },
  { title: '源URL', dataIndex: 'url', width: 320 },
];

export const sourceFetchJobColumns: BasicColumn[] = [
  { title: '源ID', dataIndex: 'sourceId', width: 180 },
  { title: '状态', dataIndex: 'status', width: 120 },
  { title: '触发类型', dataIndex: 'triggerType', width: 120 },
  { title: '重试次数', dataIndex: 'retryCount', width: 100 },
  { title: '错误信息', dataIndex: 'errorMessage', width: 420 },
  { title: '开始时间', dataIndex: 'startedAt', width: 180 },
  { title: '结束时间', dataIndex: 'finishedAt', width: 180 },
];

export const contactVerificationColumns: BasicColumn[] = [
  { title: '联系方式', dataIndex: 'contactValue', width: 240 },
  { title: '类型', dataIndex: 'contactType', width: 100 },
  { title: '验证状态', dataIndex: 'status', width: 180 },
  { title: '可信分', dataIndex: 'score', width: 90 },
  { title: '风险标签', dataIndex: 'riskLabels', width: 260 },
  { title: '解释', dataIndex: 'explanation', width: 460 },
  { title: '验证时间', dataIndex: 'verifiedAt', width: 180 },
];

export const inquiryColumns: BasicColumn[] = [
  { title: '客户公司', dataIndex: 'customerCompany', width: 220 },
  { title: '国家/地区', dataIndex: 'country', width: 120 },
  { title: '来源', dataIndex: 'source', width: 120 },
  { title: '状态', dataIndex: 'status', width: 120 },
  { title: '是否紧急', dataIndex: 'urgent', width: 100 },
  { title: '创建时间', dataIndex: 'createdAt', width: 180 },
];

export const quoteRecordColumns: BasicColumn[] = [
  { title: '客户公司', dataIndex: 'customerCompany', width: 220 },
  { title: '币种', dataIndex: 'currency', width: 80 },
  { title: '汇率', dataIndex: 'exchangeRate', width: 120 },
  { title: '汇率来源', dataIndex: 'exchangeRateSource', width: 220 },
  { title: '人工确认', dataIndex: 'manualConfirmed', width: 100 },
  { title: '创建时间', dataIndex: 'createdAt', width: 180 },
];

export const exportedFileColumns: BasicColumn[] = [
  { title: '文件名', dataIndex: 'fileName', width: 280 },
  { title: '内容类型', dataIndex: 'contentType', width: 220 },
  { title: '存储后端', dataIndex: 'storageBackend', width: 140 },
  { title: '存储路径', dataIndex: 'storagePath', width: 420 },
  { title: '创建时间', dataIndex: 'createdAt', width: 180 },
];
