<template>
  <div class="salesintel-page">
    <a-card class="mb-3" title="自动获客">
      <p>
        当前 JeecgBoot 页先承载线索证据页列表。自动发现、刷新、晋升、转询盘等复杂动作仍由当前 MVP API 逐步迁移。
      </p>
    </a-card>
    <a-tabs>
      <a-tab-pane key="runs" tab="获客运行">
        <SalesIntelTable title="自动获客运行" :list-url="salesIntelApis.discoveryRun.list" :columns="discoveryRunColumns" />
      </a-tab-pane>
      <a-tab-pane key="leads" tab="线索">
        <SalesIntelTable title="获客线索" :list-url="salesIntelApis.lead.list" :columns="leadColumns" />
      </a-tab-pane>
      <a-tab-pane key="sourcePlan" tab="源计划诊断">
        <SalesIntelTable title="源计划诊断" :list-url="salesIntelApis.sourcePlan.list" :columns="sourcePlanColumns" />
      </a-tab-pane>
      <a-tab-pane key="evidence" tab="证据页">
        <SalesIntelTable title="线索证据页" :list-url="salesIntelApis.leadEvidence.list" :columns="evidenceColumns" />
      </a-tab-pane>
      <a-tab-pane key="contacts" tab="联系方式验证">
        <SalesIntelTable title="联系方式验证" :list-url="salesIntelApis.contactVerification.list" :columns="contactVerificationColumns" />
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup lang="ts">
  import SalesIntelTable from '../components/SalesIntelTable.vue';
  import { salesIntelApis } from '../api';
  import {
    contactVerificationColumns,
    discoveryRunColumns,
    evidenceColumns,
    leadColumns,
    sourcePlanColumns,
  } from '../columns';

  defineOptions({ name: 'SalesIntelLead' });
</script>
