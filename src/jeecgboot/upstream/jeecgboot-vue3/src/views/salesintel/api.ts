import { defHttp } from '/@/utils/http/axios';

export const salesIntelApis = {
  productCatalog: {
    list: '/salesintel/productCatalog/list',
    exportXls: '/salesintel/productCatalog/exportXls',
    importExcel: '/salesintel/productCatalog/importExcel',
  },
  sourceRegistry: {
    list: '/salesintel/sourceRegistry/list',
    exportXls: '/salesintel/sourceRegistry/exportXls',
    importExcel: '/salesintel/sourceRegistry/importExcel',
  },
  leadEvidence: {
    list: '/salesintel/leadEvidence/list',
    exportXls: '/salesintel/leadEvidence/exportXls',
  },
  discoveryRun: {
    list: '/salesintel/discoveryRun/list',
    exportXls: '/salesintel/discoveryRun/exportXls',
  },
  lead: {
    list: '/salesintel/lead/list',
    exportXls: '/salesintel/lead/exportXls',
  },
  sourcePlan: {
    list: '/salesintel/sourcePlan/list',
    exportXls: '/salesintel/sourcePlan/exportXls',
  },
  sourceFetchJob: {
    list: '/salesintel/sourceFetchJob/list',
    exportXls: '/salesintel/sourceFetchJob/exportXls',
  },
  contactVerification: {
    list: '/salesintel/contactVerification/list',
    exportXls: '/salesintel/contactVerification/exportXls',
  },
  inquiry: {
    list: '/salesintel/inquiry/list',
    exportXls: '/salesintel/inquiry/exportXls',
  },
  quoteRecord: {
    list: '/salesintel/quoteRecord/list',
    exportXls: '/salesintel/quoteRecord/exportXls',
  },
  exportedFile: {
    list: '/salesintel/exportedFile/list',
    exportXls: '/salesintel/exportedFile/exportXls',
  },
};

export const getSalesIntelList = (url: string, params) => defHttp.get({ url, params });
