<template>
  <div class="salesintel-page">
    <a-tabs v-model:activeKey="activeKey">
      <a-tab-pane key="products" tab="产品库">
        <SalesIntelTable title="产品库" :list-url="salesIntelApis.productCatalog.list" :columns="productColumns" />
      </a-tab-pane>
      <a-tab-pane key="sources" tab="获客源目录">
        <SalesIntelTable title="获客源目录" :list-url="salesIntelApis.sourceRegistry.list" :columns="sourceColumns" />
      </a-tab-pane>
      <a-tab-pane key="jobs" tab="源抓取任务">
        <SalesIntelTable title="源抓取任务" :list-url="salesIntelApis.sourceFetchJob.list" :columns="sourceFetchJobColumns" />
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script setup lang="ts">
  import { ref } from 'vue';
  import SalesIntelTable from '../components/SalesIntelTable.vue';
  import { salesIntelApis } from '../api';
  import { productColumns, sourceColumns, sourceFetchJobColumns } from '../columns';

  defineOptions({ name: 'SalesIntelLibrary' });

  const activeKey = ref('products');
</script>
