<template>
  <div :class="['metric-card', tone ? `tone-${tone}` : '']">
    <div class="metric-card-head">
      <span>{{ label }}</span>
      <component :is="iconComponent" class="metric-icon" />
    </div>
    <strong>{{ value }}</strong>
    <small>{{ hint }}</small>
  </div>
</template>

<script setup lang="ts">
import {
  ApiOutlined,
  AuditOutlined,
  ClockCircleOutlined,
  ContactsOutlined,
  DollarOutlined,
  FileTextOutlined,
  FilterOutlined,
  LineChartOutlined,
  RadarChartOutlined,
  SafetyCertificateOutlined,
  FileDoneOutlined,
  ThunderboltOutlined,
} from "@ant-design/icons-vue";
import { computed } from "vue";

const props = defineProps<{
  label: string;
  value: string;
  hint: string;
  icon?: string;
  tone?: string;
}>();

const iconMap = {
  amount: DollarOutlined,
  ai: ThunderboltOutlined,
  contact: ContactsOutlined,
  evidence: FileDoneOutlined,
  follow: ClockCircleOutlined,
  funnel: FilterOutlined,
  price: DollarOutlined,
  quote: FileTextOutlined,
  radar: RadarChartOutlined,
  record: AuditOutlined,
  shield: SafetyCertificateOutlined,
  source: ApiOutlined,
};

const iconComponent = computed(() => iconMap[props.icon as keyof typeof iconMap] ?? LineChartOutlined);
</script>
