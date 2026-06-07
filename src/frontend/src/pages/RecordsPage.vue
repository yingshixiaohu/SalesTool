<template>
  <section class="module records-grid">
    <a-card title="报价记录">
      <a-list :data-source="quoteRecords">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta :title="item.customerCompany">
              <template #description>
                <div class="record-meta">
                  <span>{{ item.currency }} · 汇率 {{ item.exchangeRate }} · {{ item.exchangeRateSource }} · {{ formatDate(item.exchangeRateFetchedAt) }}</span>
                  <small v-if="item.ruleSnapshot">规则快照：{{ compactSnapshot(item.ruleSnapshot) }}</small>
                  <small v-if="item.costSnapshot">成本快照：{{ compactSnapshot(item.costSnapshot) }}</small>
                </div>
              </template>
            </a-list-item-meta>
            <a-tag :color="item.manualConfirmed ? 'green' : 'orange'">{{ item.manualConfirmed ? "已确认" : "待确认" }}</a-tag>
          </a-list-item>
        </template>
      </a-list>
    </a-card>

    <a-card title="线索跟进队列">
      <a-list :data-source="followUps">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta :title="item.companyName" :description="item.content" />
            <a-space>
              <a-tag color="blue">{{ item.channel }}</a-tag>
              <a-tag>{{ item.status }}</a-tag>
              <a-tag v-if="item.nextFollowUpAt" color="orange">下次 {{ formatDate(item.nextFollowUpAt) }}</a-tag>
            </a-space>
          </a-list-item>
        </template>
      </a-list>
    </a-card>

    <a-card title="触达记录">
      <a-list :data-source="outreachRecords">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta :title="item.contact" :description="item.draftContent" />
          </a-list-item>
        </template>
      </a-list>
    </a-card>

    <a-card title="审计日志">
      <a-list :data-source="auditLogs">
        <template #renderItem="{ item }">
          <a-list-item>
            <a-list-item-meta :title="item.action" :description="`${item.target} · ${item.detail}`" />
            <a-tag>{{ item.createdAt }}</a-tag>
          </a-list-item>
        </template>
      </a-list>
    </a-card>
  </section>
</template>

<script setup lang="ts">
import type { AuditLog, LeadFollowUp, OutreachRecord, QuoteRecord } from "../api";
import { formatDate } from "../utils/format";

defineProps<{
  quoteRecords: QuoteRecord[];
  followUps: LeadFollowUp[];
  outreachRecords: OutreachRecord[];
  auditLogs: AuditLog[];
}>();

function compactSnapshot(value: string) {
  return value.length > 140 ? `${value.slice(0, 140)}...` : value;
}
</script>
