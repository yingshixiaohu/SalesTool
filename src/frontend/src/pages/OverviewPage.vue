<template>
  <section class="module">
    <div class="metric-grid">
      <MetricCard
        v-for="card in metricCards"
        :key="card.key"
        :label="card.label"
        :value="card.value"
        :hint="card.hint"
        :icon="card.icon"
        :tone="card.tone"
      />
    </div>

    <div class="overview-grid">
      <a-card title="今日行动">
        <a-list :data-source="actionItems">
          <template #renderItem="{ item }">
            <a-list-item>
              <a-list-item-meta :title="item.title" :description="item.description" />
              <a-button size="small" type="link" @click="emit('navigate', item.targetModule)">处理</a-button>
              <a-tag :color="item.priority === 'high' ? 'orange' : 'blue'">{{ item.priority === "high" ? "优先" : "建议" }}</a-tag>
            </a-list-item>
          </template>
        </a-list>
      </a-card>

      <a-card title="风险提醒">
        <div class="risk-list">
          <article v-for="item in riskItems" :key="item.title" :class="['risk-card', item.severity]">
            <strong>{{ item.title }}</strong>
            <span>{{ item.value }}</span>
            <small>{{ item.action }}</small>
          </article>
        </div>
      </a-card>

      <a-card title="系统健康">
        <a-list :data-source="dashboard?.healthItems ?? []">
          <template #renderItem="{ item }">
            <a-list-item>
              <a-list-item-meta :title="item" description="数据库、源目录、AI 设置和数据隔离状态" />
              <a-tag color="green">OK</a-tag>
            </a-list-item>
          </template>
        </a-list>
      </a-card>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from "vue";
import type { DashboardActionItem, DashboardMetricCard, DashboardRiskItem, DashboardSummary } from "../api";
import MetricCard from "../components/MetricCard.vue";
import { formatMoney } from "../utils/format";

const props = defineProps<{ dashboard: DashboardSummary | null }>();
const emit = defineEmits<{ navigate: [module: string] }>();

const metricCards = computed<DashboardMetricCard[]>(() => {
  if (props.dashboard?.metricCards?.length) {
    return props.dashboard.metricCards;
  }
  return [
    {
      key: "highScoreLeads",
      label: "高分线索",
      value: String(props.dashboard?.highScoreLeads ?? 0),
      hint: "score >= 80",
      icon: "radar",
      tone: "green",
    },
    {
      key: "pendingQuotes",
      label: "待报价",
      value: String(props.dashboard?.pendingQuotes ?? 0),
      hint: "new / pending_quote",
      icon: "quote",
      tone: "blue",
    },
    {
      key: "followUps",
      label: "报价留痕",
      value: String(props.dashboard?.followUps ?? 0),
      hint: "已保存 quote records",
      icon: "record",
      tone: "blue",
    },
    {
      key: "weeklyQuoteAmount",
      label: "本周报价额",
      value: formatMoney(props.dashboard?.weeklyQuoteAmount),
      hint: "来自记录统计",
      icon: "amount",
      tone: "green",
    },
  ];
});

const actionItems = computed<DashboardActionItem[]>(() => {
  if (props.dashboard?.actionItems?.length) {
    return props.dashboard.actionItems;
  }
  return (props.dashboard?.priorityItems ?? []).map((title, index) => ({
    title,
    description: "来自后端 dashboard summary",
    targetModule: index === 0 ? "lead" : "quote",
    priority: index === 0 ? "high" : "normal",
    icon: "quote",
  }));
});

const riskItems = computed<DashboardRiskItem[]>(() => {
  if (props.dashboard?.riskItems?.length) {
    return props.dashboard.riskItems;
  }
  return [
    {
      title: "价格风险",
      value: "待补价 SKU 需人工确认",
      severity: "ok",
      action: "导出报价单前会自动拦截未确认成本。",
    },
  ];
});
</script>
