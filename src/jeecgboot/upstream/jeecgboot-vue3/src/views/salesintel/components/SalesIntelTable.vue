<template>
  <BasicTable @register="registerTable">
    <template #tableTitle>
      <a-alert
        class="salesintel-table-alert"
        type="info"
        show-icon
        message="JeecgBoot 迁移骨架"
        description="当前页面已接入 JeecgBoot 表格与 API，复杂业务动作仍以当前 MVP 为准。"
      />
    </template>
  </BasicTable>
</template>

<script lang="ts" setup>
  import { BasicColumn, BasicTable } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { getSalesIntelList } from '../api';

  const props = defineProps<{
    title: string;
    listUrl: string;
    columns: BasicColumn[];
  }>();

  const { tableContext } = useListPage({
    designScope: 'salesintel-table',
    tableProps: {
      title: props.title,
      api: (params) => getSalesIntelList(props.listUrl, params),
      columns: props.columns,
      showIndexColumn: true,
      canResize: true,
      useSearchForm: true,
      formConfig: {
        labelWidth: 90,
        schemas: [],
      },
    },
  });

  const [registerTable] = tableContext;
</script>

<style scoped>
  .salesintel-table-alert {
    max-width: 760px;
  }
</style>
