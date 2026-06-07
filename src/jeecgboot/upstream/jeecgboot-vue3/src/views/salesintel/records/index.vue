<template>
  <div class="salesintel-page">
    <a-tabs>
      <a-tab-pane key="quotes" tab="报价记录">
        <SalesIntelTable title="报价记录" :list-url="salesIntelApis.quoteRecord.list" :columns="quoteRecordColumns" />
      </a-tab-pane>
      <a-tab-pane key="files" tab="导出文件">
        <SalesIntelTable title="导出文件" :list-url="salesIntelApis.exportedFile.list" :columns="exportedFileColumns" />
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup lang="ts">
  import SalesIntelTable from '../components/SalesIntelTable.vue';
  import { salesIntelApis } from '../api';
  import { exportedFileColumns, quoteRecordColumns } from '../columns';

  defineOptions({ name: 'SalesIntelRecords' });
</script>
