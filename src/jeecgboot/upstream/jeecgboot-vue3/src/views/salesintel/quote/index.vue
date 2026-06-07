<template>
  <div class="salesintel-page">
    <a-card class="mb-3" title="报价工作台">
      <p>
        当前 JeecgBoot 页先接入询盘队列。自动报价、Excel 报价单和汇率快照会按 MVP 逻辑继续迁移。
      </p>
    </a-card>
    <SalesIntelTable title="询盘队列" :list-url="salesIntelApis.inquiry.list" :columns="inquiryColumns" />
  </div>
</template>

<script setup lang="ts">
  import SalesIntelTable from '../components/SalesIntelTable.vue';
  import { salesIntelApis } from '../api';
  import { inquiryColumns } from '../columns';

  defineOptions({ name: 'SalesIntelQuote' });
</script>
