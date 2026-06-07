<template>
  <section class="module ai-layout">
    <a-card title="AI Skill">
      <a-list :data-source="skills">
        <template #renderItem="{ item }">
          <a-list-item>
            <template #actions>
              <a-button size="small" @click="$emit('runSkill', item.code)">运行</a-button>
            </template>
            <a-list-item-meta :title="item.name" :description="item.description" />
            <a-tag :color="item.status === 'ready' ? 'green' : 'orange'">{{ item.status }}</a-tag>
          </a-list-item>
        </template>
      </a-list>
    </a-card>

    <a-card title="AI 输出与调用留痕">
      <a-button type="primary" @click="$emit('generateSalesReport')">生成销售报表</a-button>
      <a-alert
        v-if="salesReport"
        class="mt-16"
        type="success"
        show-icon
        :message="salesReport.title"
        :description="salesReport.summary"
      />
      <a-list :data-source="aiInvocations" class="mt-16">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta
              :title="`${item.skillCode} · ${item.model}`"
              :description="`${item.outputSnapshot}${item.errorMessage ? ' · 错误：' + item.errorMessage : ''}`"
            />
            <a-tag :color="item.executionMode === 'LIVE_AI_PROVIDER' ? 'green' : 'orange'">{{ item.executionMode }}</a-tag>
            <a-tag>{{ item.latencyMs }} ms</a-tag>
            <a-tag>{{ item.tokenUsage }} tokens</a-tag>
          </a-list-item>
        </template>
      </a-list>
    </a-card>
  </section>
</template>

<script setup lang="ts">
import type { AiInvocation, AiSkill, SalesReport } from "../api";

defineProps<{
  skills: AiSkill[];
  aiInvocations: AiInvocation[];
  salesReport: SalesReport | null;
}>();

defineEmits<{
  runSkill: [skillCode: string];
  generateSalesReport: [];
}>();
</script>
