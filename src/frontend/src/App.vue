<template>
  <a-config-provider :theme="{ token: { colorPrimary: '#176c8f', borderRadius: 10, fontFamily: 'Aptos, Segoe UI, Microsoft YaHei, sans-serif' } }">
    <div v-if="!isAuthenticated" class="login-page">
      <section class="login-panel">
        <div class="brand-line">
          <div class="brand-mark">SI</div>
          <div>
            <strong>Sales Intel Suite</strong>
            <span>Lead to quote workspace</span>
          </div>
        </div>
        <h1>登录销售智能工作台</h1>
        <p>用于验证“自动获客 -> 询盘 -> AI 辅助报价 -> Excel 导出 -> 记录留痕”的真实闭环。</p>
        <a-form layout="vertical">
          <a-form-item label="账号">
            <a-input v-model:value="loginForm.username" data-testid="login-username" @pressEnter="handleLogin" />
          </a-form-item>
          <a-form-item label="密码">
            <a-input-password v-model:value="loginForm.password" data-testid="login-password" @pressEnter="handleLogin" />
          </a-form-item>
          <a-button type="primary" block :loading="loading" data-testid="login-submit" @click="handleLogin">登录</a-button>
        </a-form>
        <div class="login-hint">演示账号：sales@example.com / password</div>
      </section>
    </div>

    <a-layout v-else class="app-shell">
      <a-layout-sider width="248" class="side-rail">
        <div class="brand-line rail-brand">
          <div class="brand-mark">SI</div>
          <div>
            <strong>Sales Intel Suite</strong>
            <span>{{ currentUser?.name }} · {{ currentUser?.roles.join(", ") }}</span>
          </div>
        </div>

        <a-menu :selectedKeys="selectedKeys" mode="inline" class="main-menu" @click="handleMenuClick">
          <a-menu-item v-for="item in navItems" :key="item.key">
            <template #icon><component :is="item.icon" /></template>
            {{ item.label }}
          </a-menu-item>
        </a-menu>

        <div class="rail-note">
          <strong>运行口径</strong>
          <span>报价、产品库、记录和审计已落库；自动获客使用公开证据页模式，AI 会按设置区分真实 Provider 与本地规则。</span>
        </div>
      </a-layout-sider>

      <a-layout>
        <a-layout-header class="topbar">
          <div>
            <h1>{{ moduleCopy[activeModule].title }}</h1>
            <p>{{ moduleCopy[activeModule].desc }}</p>
          </div>
          <div class="top-actions">
            <a-button @click="loadWorkspace">
              <template #icon><ReloadOutlined /></template>
              刷新
            </a-button>
            <a-button @click="settingsOpen = true">
              <template #icon><SettingOutlined /></template>
              设置
            </a-button>
            <a-dropdown>
              <a-button>
                <template #icon><UserOutlined /></template>
                {{ currentUser?.name }}
              </a-button>
              <template #overlay>
                <a-menu>
                  <a-menu-item key="users" @click="activeModule = 'users'">用户管理</a-menu-item>
                  <a-menu-item key="logout" @click="logout">退出登录</a-menu-item>
                </a-menu>
              </template>
            </a-dropdown>
            <a-button type="primary" @click="inquiryOpen = true">
              <template #icon><PlusOutlined /></template>
              新建询盘
            </a-button>
          </div>
        </a-layout-header>

        <a-layout-content :class="['content', activeModule === 'lead' ? 'content-lead' : '']">
          <OverviewPage v-if="activeModule === 'overview'" :dashboard="dashboard" @navigate="navigateModule" />

          <section v-if="activeModule === 'lead'" class="module lead-layout">
            <a-card title="自动获客条件" class="filter-card">
              <a-alert
                show-icon
                type="info"
                class="mb-16"
                message="正确流程：先准备源，再自动获客"
                description="销售只需要选择国家、产品、买家角色和项目场景。系统会自动生成候选源、验证源、沉淀证据页；没有真实证据时不会生成假客户。"
              />
              <a-form layout="vertical">
                <a-form-item label="所属行业">
                  <a-select
                    v-model:value="selectedIndustryTerms"
                    mode="tags"
                    :options="industryTermOptions"
                    option-filter-prop="label"
                    placeholder="选择或输入中文行业，例如：信息通信行业、企业IT/系统集成、高科技产品分销"
                    @change="syncLeadProductDescription"
                  />
                  <div class="select-hint">行业会参与源发现策略，例如优先找协会目录、展会目录、伙伴定位器或公开采购源。</div>
                </a-form-item>
                <a-form-item label="商品类型/产品画像">
                  <a-select
                    v-model:value="selectedProductTerms"
                    mode="tags"
                    :options="productTermOptions"
                    option-filter-prop="label"
                    placeholder="选择或输入中文产品，例如：交换机/路由器、电脑/笔记本、手机/移动终端"
                    @change="syncLeadProductDescription"
                  />
                  <a-textarea
                    v-model:value="leadProfile.productDescription"
                    :rows="3"
                    class="mt-12"
                    placeholder="补充更细的产品画像，例如品牌、型号、应用场景。留空时会使用上面的产品/行业词。"
                  />
                </a-form-item>
                <a-form-item label="目标国家/地区">
                  <a-select
                    v-model:value="leadRegionTags"
                    show-search
                    option-filter-prop="label"
                    option-label-prop="children"
                    mode="tags"
                    :max-tag-count="1"
                    placeholder="选择或输入中文/英文国家地区"
                    @change="normalizeSingleLeadRegion"
                  >
                    <a-select-option v-for="item in countryOptions" :key="item.value" :value="item.value" :label="item.label">
                      {{ countryOptionLabel(item) }}
                    </a-select-option>
                  </a-select>
                  <div class="select-hint">已内置 {{ countryOptions.length }} 个国家/地区与区域分组，页面显示中文；保存时会自动对齐为标准英文值用于后台匹配。</div>
                </a-form-item>
                <a-form-item label="买家角色">
                  <a-select
                    v-model:value="leadProfile.buyerRoles"
                    mode="tags"
                    :options="buyerRoleOptions"
                    option-filter-prop="label"
                    placeholder="选择或输入中文角色，例如：系统集成商"
                  />
                </a-form-item>
                <a-form-item label="项目场景">
                  <a-select
                    v-model:value="leadProfile.scenarios"
                    mode="tags"
                    :options="projectScenarioOptions"
                    option-filter-prop="label"
                    placeholder="选择或输入中文场景，例如：数据中心建设项目"
                  />
                </a-form-item>
                <a-form-item label="排除词">
                  <a-select
                    v-model:value="leadProfile.excludedTerms"
                    mode="tags"
                    :options="excludedTermOptions"
                    option-filter-prop="label"
                    placeholder="选择或输入要排除的中文词"
                  />
                </a-form-item>
                <div class="dictionary-note">
                  新输入的产品/行业、买家角色、项目场景和排除词会在保存画像或开始任务后加入个人词典，并先对齐为英文专业术语；无法可靠对齐的词会标记为待复核。
                </div>
                <a-button block class="mt-12" :loading="loading" @click="prepareSourcesFromLeadProfile">
                  1. 按画像自动准备候选源
                </a-button>
                <a-button type="primary" block class="mt-12" :loading="loading" @click="runDiscovery">
                  2. 从已验证证据源自动获客
                </a-button>
                <a-button block class="mt-12" @click="saveProfile">保存画像</a-button>
              </a-form>
            </a-card>

            <div class="lead-main">
              <a-card title="产品/行业词典与源策略" class="mb-16">
                <template #extra>
                  <a-button size="small" @click="reloadProductDictionaries">刷新词典</a-button>
                </template>
                <a-empty v-if="(productDictionaries?.productTerms ?? []).length === 0" description="暂无产品词典，请先保存一个产品画像。" />
                <div v-else class="product-term-grid">
                  <article v-for="term in visibleProductTerms" :key="term.id" class="product-term-card">
                    <div class="source-plan-head">
                      <div>
                        <strong>{{ term.labelZh }}</strong>
                        <span>{{ term.aliasesEn.join(" / ") || "待生成英文专业词" }}</span>
                      </div>
                      <a-tag :color="term.alignmentStatus === 'aligned' ? 'green' : 'orange'">
                        {{ term.alignmentStatus === "aligned" ? "已对齐" : "待复核" }}
                      </a-tag>
                    </div>
                    <div class="source-meta">
                      <span>推荐源：{{ term.recommendedSourceTypes.join("、") || "待补充" }}</span>
                      <span>候选源 {{ term.candidateSourceCount }} · 正式源 {{ term.formalSourceCount }} · 有效线索 {{ term.acceptedLeadCount }}</span>
                      <small>默认买家：{{ term.defaultBuyerRoles.join("、") || "待补充" }}；默认场景：{{ term.defaultProjectScenarios.join("、") || "待补充" }}</small>
                    </div>
                  </article>
                </div>
              </a-card>

              <a-alert
                v-if="discovery?.dataMode"
                show-icon
                :type="discoveryAlertType(discovery.dataMode)"
                :message="discoveryAlertMessage(discovery.dataMode)"
                :description="discovery.dataModeNote"
                class="mb-16"
              />

              <a-card v-if="discovery?.sourceReadiness" title="源准备状态" class="source-readiness-card mb-16">
                <div class="source-readiness-head">
                  <div>
                    <strong>{{ sourceReadinessStageLabel(discovery.sourceReadiness.stage) }}</strong>
                    <p>{{ discovery.sourceReadiness.blockerZh }}</p>
                  </div>
                  <a-tag :color="sourceReadinessColor(discovery.sourceReadiness.stage)">
                    {{ discovery.sourceReadiness.stage }}
                  </a-tag>
                </div>
                <div class="readiness-metrics">
                  <div>
                    <span>已选源</span>
                    <strong>{{ discovery.sourceReadiness.selectedSources }}</strong>
                  </div>
                  <div>
                    <span>正式源</span>
                    <strong>{{ discovery.sourceReadiness.formalSources }}</strong>
                  </div>
                  <div>
                    <span>候选源</span>
                    <strong>{{ discovery.sourceReadiness.candidateSources }}</strong>
                  </div>
                  <div>
                    <span>有证据源</span>
                    <strong>{{ discovery.sourceReadiness.sourcesWithEvidence }}</strong>
                  </div>
                  <div>
                    <span>搜索计划</span>
                    <strong>{{ discovery.sourceReadiness.searchPlanSources }}</strong>
                  </div>
                  <div>
                    <span>占位源</span>
                    <strong>{{ discovery.sourceReadiness.placeholderSources }}</strong>
                  </div>
                </div>
                <a-alert
                  show-icon
                  :type="discovery.sourceReadiness.stage === 'READY_WITH_LEADS' ? 'success' : 'warning'"
                  :message="discovery.sourceReadiness.nextActionZh"
                  class="mt-12"
                />
              </a-card>

              <a-card v-if="showEvidenceGuide" class="evidence-guide mb-16">
                <div class="guide-head">
                  <div>
                    <strong>客户质量诊断：本轮暂无可返回客户</strong>
                    <p>
                      <template v-if="discovery?.filterReport?.evidencePages">
                        系统已抓到 {{ discovery.filterReport.evidencePages }} 页公开证据，其中 {{ discovery.filterReport.rejectedEvidencePages }} 页被质量门槛过滤。下面列出原因和下一步动作，处理后再重跑获客。
                      </template>
                      <template v-else>
                        当前画像还没有可复核的公司级/项目级证据页。系统不会用规则生成假客户，请先自动准备源、验证源并刷新证据页，再重新运行自动获客。
                      </template>
                    </p>
                  </div>
                  <a-space>
                    <a-button @click="openSourcePreparation">去自动准备源</a-button>
                    <a-button type="primary" :loading="loading" @click="refreshActionableSources">刷新可用源</a-button>
                  </a-space>
                </div>
                <div v-if="discovery?.filterReport?.reasons?.length" class="filter-report-grid">
                  <article v-for="reason in discovery.filterReport.reasons" :key="reason.code" class="filter-reason-card">
                    <div>
                      <strong>{{ reason.labelZh }}</strong>
                      <a-tag color="orange">{{ reason.count }}</a-tag>
                    </div>
                    <p>{{ reason.explanation }}</p>
                    <small>{{ reason.suggestedAction }}</small>
                  </article>
                </div>
                <a-collapse v-if="discovery?.filterReport?.samples?.length" class="mt-16">
                  <a-collapse-panel key="samples" header="查看被过滤的样例证据页">
                    <a-list :data-source="discovery.filterReport.samples" size="small">
                      <template #renderItem="{ item }">
                        <a-list-item>
                          <a-list-item-meta :title="item.pageTitle">
                            <template #description>
                              <div class="source-meta">
                                <a :href="item.url" target="_blank" rel="noreferrer">{{ item.url }}</a>
                                <span>{{ item.sourceName }} · {{ item.reasonLabelZh }} · 评分 {{ item.score }}</span>
                                <small>{{ item.suggestedAction }}</small>
                              </div>
                            </template>
                          </a-list-item-meta>
                        </a-list-item>
                      </template>
                    </a-list>
                  </a-collapse-panel>
                </a-collapse>
                <div class="guide-steps">
                  <div>
                    <span>1</span>
                    <strong>自动准备候选源</strong>
                    <small>系统按国家、产品、角色、场景生成候选源；普通销售不需要填 URL。</small>
                  </div>
                  <div>
                    <span>2</span>
                    <strong>验证并晋升源</strong>
                    <small>候选源必须能解析公司/项目证据，才能进入正式周期刷新。</small>
                  </div>
                  <div>
                    <span>3</span>
                    <strong>重跑获客</strong>
                    <small>有证据页后才会生成客户、联系方式和证据链。</small>
                  </div>
                </div>
              </a-card>

              <div class="metric-grid compact">
                <MetricCard label="候选公司" :value="String(discovery?.stats.seedCompanies ?? 0)" hint="源计划扫描" />
                <MetricCard label="高分线索" :value="String(discovery?.stats.highScoreLeads ?? 0)" hint="通过筛选" />
                <MetricCard label="有联系方式" :value="String(discovery?.stats.reachableLeads ?? 0)" hint="可触达" />
                <MetricCard label="可转报价" :value="String(discovery?.stats.convertibleLeads ?? 0)" hint="可转询盘" />
              </div>

              <a-card title="动态源计划" class="mb-16">
                <div class="source-plan-grid">
                  <article v-for="item in discovery?.sourcePlan ?? []" :key="item.sourceId || item.name" class="source-plan-card">
                    <div class="source-plan-head">
                      <div>
                        <strong>{{ item.name }}</strong>
                        <span>{{ sourceTypeLabel(item.sourceType) }} · {{ item.reason }}</span>
                      </div>
                      <a-space wrap>
                        <a-tag :color="sourceStatusColor(item.status)">{{ item.status }}</a-tag>
                        <a-tag :color="dataModeColor(item.dataMode)">{{ item.dataMode || 'UNKNOWN' }}</a-tag>
                        <a-tag v-if="item.evidencePages > 0" color="blue">证据 {{ item.evidencePages }}</a-tag>
                        <a-tag v-if="isPlaceholderPlan(item)" color="red">占位源</a-tag>
                      </a-space>
                    </div>
                    <a v-if="item.url" class="source-plan-url" :href="item.url" target="_blank" rel="noreferrer">{{ item.url }}</a>
                    <div class="source-plan-body">
                      <p><b>诊断：</b>{{ item.diagnosticNote || item.dataModeNote }}</p>
                      <p><b>下一步：</b>{{ item.nextAction || "打开源证据页人工抽查，必要时补专用连接器。" }}</p>
                      <small v-if="item.lastFetchStatus">
                        最近抓取：{{ item.lastFetchStatus }}
                        <template v-if="item.lastFetchError"> · {{ item.lastFetchError }}</template>
                      </small>
                    </div>
                  </article>
                </div>
              </a-card>

              <a-card title="线索队列">
                <template #extra>
                  <a-space>
                    <a-button size="small" :disabled="!discovery" @click="exportLeads">导出线索/过滤报告</a-button>
                  </a-space>
                </template>
                <a-empty
                  v-if="discovery && discovery.leads.length === 0"
                  description="暂无通过质量门槛的真实证据线索。系统不会用假数据填充。"
                />
                <a-list v-else :data-source="discovery?.leads ?? []">
                  <template #renderItem="{ item }">
                    <a-list-item>
                      <template #actions>
                        <a-button size="small" @click="selectLead(item)">查看</a-button>
                        <a-select size="small" :value="item.status" style="width: 110px" @change="(value: unknown) => updateLeadStatus(item.id, String(value))">
                          <a-select-option value="待审核">待审核</a-select-option>
                          <a-select-option value="有效">有效</a-select-option>
                          <a-select-option value="无效">无效</a-select-option>
                          <a-select-option value="待复核">待复核</a-select-option>
                          <a-select-option value="已联系">已联系</a-select-option>
                          <a-select-option value="待跟进">待跟进</a-select-option>
                          <a-select-option value="已转询盘">已转询盘</a-select-option>
                        </a-select>
                        <a-button size="small" type="primary" @click="convertLead(item.id)">转询盘</a-button>
                      </template>
                      <a-list-item-meta :title="item.companyName" :description="item.summary">
                        <template #avatar>
                          <div class="score-badge">{{ item.score }}</div>
                        </template>
                      </a-list-item-meta>
                      <a-tag color="green">{{ item.route }}</a-tag>
                      <a-tag>{{ countryLabel(item.region) }}</a-tag>
                      <a-tag color="blue">{{ item.status }}</a-tag>
                    </a-list-item>
                  </template>
                </a-list>
              </a-card>
            </div>

            <a-card title="线索详情" class="detail-card">
              <template v-if="selectedLead">
                <h2>{{ selectedLead.companyName }}</h2>
                <p>{{ selectedLead.summary }}</p>
                <a-divider />
                <h3>联系方式</h3>
                <a-tag v-for="contact in selectedLead.contacts" :key="contact">{{ contact }}</a-tag>
                <a-divider />
                <h3>证据链</h3>
                <a-timeline>
                  <a-timeline-item v-for="item in selectedLead.evidence" :key="item.label">
                    <strong>{{ item.label }}</strong>
                    <p>{{ item.text }}</p>
                  </a-timeline-item>
                </a-timeline>
                <a-divider />
                <h3>人工跟进</h3>
                <a-form layout="vertical" class="followup-form">
                  <a-form-item label="渠道">
                    <a-select v-model:value="leadFollowUpForm.channel">
                      <a-select-option value="WhatsApp">WhatsApp</a-select-option>
                      <a-select-option value="Email">Email</a-select-option>
                      <a-select-option value="Phone">Phone</a-select-option>
                      <a-select-option value="Platform">平台消息</a-select-option>
                    </a-select>
                  </a-form-item>
                  <a-form-item label="状态">
                    <a-select v-model:value="leadFollowUpForm.status">
                      <a-select-option value="未联系">未联系</a-select-option>
                      <a-select-option value="已联系">已联系</a-select-option>
                      <a-select-option value="已回复">已回复</a-select-option>
                      <a-select-option value="待跟进">待跟进</a-select-option>
                      <a-select-option value="询盘中">询盘中</a-select-option>
                      <a-select-option value="已报价">已报价</a-select-option>
                      <a-select-option value="失效">失效</a-select-option>
                    </a-select>
                  </a-form-item>
                  <a-form-item label="下次跟进时间">
                    <a-input v-model:value="leadFollowUpForm.nextFollowUpAt" placeholder="2026-06-10T09:30:00" />
                  </a-form-item>
                  <a-form-item label="跟进备注">
                    <a-textarea v-model:value="leadFollowUpForm.content" :rows="3" placeholder="记录已发消息、客户反馈、下一步动作，不自动发送任何消息。" />
                  </a-form-item>
                  <a-button block @click="saveLeadFollowUp">保存跟进记录</a-button>
                </a-form>
                <a-list :data-source="leadFollowUps" size="small" class="mt-12">
                  <template #renderItem="{ item }">
                    <a-list-item>
                      <a-list-item-meta :title="`${item.channel} · ${item.status}`" :description="item.content" />
                      <a-tag v-if="item.nextFollowUpAt" color="orange">{{ formatDate(item.nextFollowUpAt) }}</a-tag>
                    </a-list-item>
                  </template>
                </a-list>
                <a-space direction="vertical" style="width: 100%">
                  <a-button block type="primary" @click="saveOutreachDraft">生成并保存开发信草稿</a-button>
                  <a-button block @click="saveLeadFeedback('目标客户')">标记为目标客户</a-button>
                  <a-button block danger @click="saveLeadFeedback('不是目标客户')">标记为非目标客户</a-button>
                  <a-button block @click="saveLeadFeedback('联系方式无效')">联系方式无效</a-button>
                </a-space>
              </template>
              <a-empty v-else description="选择一条线索查看详情" />
            </a-card>
          </section>

          <section v-if="activeModule === 'quote'" class="module quote-layout">
            <div class="quote-main">
              <a-alert
                show-icon
                type="info"
                message="AI 辅助报价默认要求人工确认"
                description="系统会基于产品库成本、待询价状态、利润规则和汇率快照生成保守价、目标价、冲单价；正式发出前仍需人工复核。"
                class="mb-16"
              />

              <a-card title="询盘队列" class="mb-16">
                <a-list :data-source="inquiries">
                  <template #renderItem="{ item }">
                    <a-list-item>
                      <template #actions>
                        <a-button size="small" @click="matchProducts(item)">匹配产品</a-button>
                        <a-button size="small" type="primary" @click="selectInquiry(item)">AI 报价</a-button>
                      </template>
                      <a-list-item-meta :title="item.customerCompany" :description="item.rawText" />
                      <a-tag :color="item.urgent ? 'red' : 'blue'">{{ item.status }}</a-tag>
                    </a-list-item>
                  </template>
                </a-list>
              </a-card>

              <a-card title="报价明细">
                <a-table :columns="quoteColumns" :data-source="selectedInquiry?.items ?? []" row-key="sku" size="small" :pagination="false">
                  <template #bodyCell="{ column, record }">
                    <template v-if="column.key === 'costUsd' || column.key === 'suggestedPriceUsd'">
                      {{ record[column.key] ? formatMoney(record[column.key]) : "--" }}
                    </template>
                    <template v-if="column.key === 'status'">
                      <a-tag :color="record.status === 'matched' ? 'blue' : 'orange'">
                        {{ record.status === "matched" ? "已匹配" : "待询价" }}
                      </a-tag>
                    </template>
                    <template v-if="column.key === 'margin'">
                      {{ record.margin ? `${(record.margin * 100).toFixed(1)}%` : "--" }}
                    </template>
                  </template>
                </a-table>
              </a-card>
            </div>

            <aside class="quote-side">
              <a-card title="利润与汇率" class="mb-16">
                <div class="price-grid">
                  <div class="price-card">
                    <span>保守价</span>
                    <strong>{{ formatMoney(quoteSuggestion?.prices.conservative) }}</strong>
                    <small>利润更稳</small>
                  </div>
                  <div class="price-card accent">
                    <span>目标价</span>
                    <strong>{{ formatMoney(quoteSuggestion?.prices.target) }}</strong>
                    <small>默认建议</small>
                  </div>
                  <div class="price-card">
                    <span>冲单价</span>
                    <strong>{{ formatMoney(quoteSuggestion?.prices.deal) }}</strong>
                    <small>谨慎使用</small>
                  </div>
                </div>
                <a-descriptions :column="1" size="small" class="mt-12">
                  <a-descriptions-item label="币种">{{ quoteSuggestion?.currency ?? "USD" }}</a-descriptions-item>
                  <a-descriptions-item label="USD/CNY">
                    保存报价时写入实时快照；记录页可查看来源与抓取时间
                  </a-descriptions-item>
                  <a-descriptions-item label="目标毛利">{{ quoteRule ? `${(quoteRule.targetMargin * 100).toFixed(1)}%` : "--" }}</a-descriptions-item>
                  <a-descriptions-item label="冲单底线">{{ quoteRule ? `${(quoteRule.dealMargin * 100).toFixed(1)}%` : "--" }}</a-descriptions-item>
                  <a-descriptions-item label="人工确认">{{ quoteSuggestion?.manualConfirmationRequired ? "必须" : "可选" }}</a-descriptions-item>
                </a-descriptions>
                <a-alert
                  v-if="quoteSuggestion?.risks.length"
                  type="warning"
                  show-icon
                  :message="quoteSuggestion.risks.join('；')"
                  class="mt-12"
                />
              </a-card>

              <a-card title="报价文本与导出">
                <a-space direction="vertical" style="width: 100%">
                  <a-button type="primary" block :disabled="!selectedInquiry" @click="generateAiQuote">生成 AI 报价</a-button>
                  <a-button block :disabled="!selectedInquiry" @click="generateQuoteText(selectedInquiry!.id)">生成报价文本</a-button>
                  <a-button block :disabled="!selectedInquiry" @click="exportQuote">导出 Excel 报价单</a-button>
                  <a-button block :disabled="!selectedInquiry" @click="saveQuote">保存报价记录</a-button>
                </a-space>
                <a-textarea v-model:value="quoteText" :rows="8" class="mt-16" />
              </a-card>

              <a-card title="报价规则" class="mt-16">
                <a-form v-if="quoteRule" layout="vertical" class="quote-rule-form">
                  <a-form-item label="最低毛利率"><a-input-number v-model:value="quoteRule.minMargin" :step="0.01" style="width: 100%" /></a-form-item>
                  <a-form-item label="目标毛利率"><a-input-number v-model:value="quoteRule.targetMargin" :step="0.01" style="width: 100%" /></a-form-item>
                  <a-form-item label="冲单毛利率"><a-input-number v-model:value="quoteRule.dealMargin" :step="0.01" style="width: 100%" /></a-form-item>
                  <a-form-item label="汇率缓冲"><a-input-number v-model:value="quoteRule.exchangeRateBuffer" :step="0.005" style="width: 100%" /></a-form-item>
                  <a-form-item label="国家调整"><a-input-number v-model:value="quoteRule.countryAdjustment" :step="0.01" style="width: 100%" /></a-form-item>
                  <a-form-item label="客户类型"><a-input v-model:value="quoteRule.customerType" /></a-form-item>
                  <a-button block @click="saveQuoteRule">保存报价规则</a-button>
                </a-form>
              </a-card>

              <a-card title="待询价队列" class="mt-16">
                <a-list :data-source="pendingPricing" size="small">
                  <template #renderItem="{ item }">
                    <a-list-item>
                      <template #actions>
                        <a-button size="small" :disabled="item.status === 'resolved'" @click="openPendingPricing(item)">补价</a-button>
                      </template>
                      <a-list-item-meta :title="item.sku" :description="`数量 ${item.quantity} · ${item.status}`" />
                    </a-list-item>
                  </template>
                </a-list>
              </a-card>
            </aside>
          </section>

          <section v-if="activeModule === 'library'" class="module">
            <div class="two-col">
              <a-card title="产品库导入">
                <a-upload-dragger :before-upload="importCatalog" :show-upload-list="false" accept=".csv,.xlsx,.xls">
                  <p class="upload-title">拖拽或点击上传产品 Excel/CSV</p>
                  <p class="upload-desc">字段：sku,name,brand,category,costUsd,currency。导入后按当前用户隔离。</p>
                </a-upload-dragger>
                <a-alert
                  v-if="lastCatalogImport"
                  show-icon
                  type="success"
                  class="mt-16"
                  :message="`导入 ${lastCatalogImport.imported} 行：新增 ${lastCatalogImport.created}，更新 ${lastCatalogImport.updated}，未变化 ${lastCatalogImport.unchanged}，价格冲突 ${lastCatalogImport.conflicts}`"
                  description="价格变化会进入导入结果，报价前请人工复核成本变化。"
                />
                <a-table :columns="productColumns" :data-source="products" row-key="id" size="small" class="mt-16" />
              </a-card>

              <a-card title="源目录与候选源">
                <template #extra>
                  <a-button size="small" @click="sourceLibraryTab = 'discovery'">自动准备源</a-button>
                  <a-button size="small" @click="openCreateSource">高级源维护</a-button>
                </template>
                <a-tabs v-model:activeKey="sourceLibraryTab">
                  <a-tab-pane key="formal" tab="正式源">
                    <a-list :data-source="sources?.formal ?? []">
                      <template #renderItem="{ item }">
                        <a-list-item>
                          <template #actions>
                            <a-button size="small" :disabled="item.healthStatus === 'disabled'" @click="refreshSource(item.id)">刷新</a-button>
                            <a-button size="small" @click="openSourceEvidence(item)">证据</a-button>
                            <a-button size="small" @click="openEditSource(item)">编辑</a-button>
                            <a-button size="small" danger :disabled="item.healthStatus === 'disabled'" @click="disableSource(item)">禁用</a-button>
                          </template>
                          <a-list-item-meta :title="item.name">
                            <template #description>
                              <div class="source-meta">
                                <span>{{ item.sourceType }} · {{ item.countries.map(countryLabel).join("、") }} · {{ item.refreshPolicy }} · {{ item.refreshCycle }}</span>
                                <span>渠道：{{ item.channelLabelZh }} · 目标客户：{{ item.targetCustomerLabelsZh.join("、") || "待确认" }}</span>
                                <span>行业/产品：{{ item.industryLabelsZh.join("、") || "待确认" }}</span>
                                <span>验证：{{ sourceValidationSummary(item) }}</span>
                                <span>last: {{ item.lastFetchStatus }} · evidence {{ item.lastFetchEvidenceCount }} · next {{ formatDate(item.nextRefreshAt) }}</span>
                                <span v-if="item.discoveryQuery">query: {{ item.discoveryQuery }} · confidence {{ item.discoveryConfidence }}</span>
                                <span v-if="item.reviewedAt">reviewed: {{ item.reviewedByUserId }} · {{ formatDate(item.reviewedAt) }}</span>
                                <small v-if="item.lastFetchError">{{ item.lastFetchError }}</small>
                                <small>{{ item.dataModeNote }}</small>
                              </div>
                            </template>
                          </a-list-item-meta>
                          <a-tag :color="item.healthStatus === 'disabled' ? 'red' : 'green'">{{ item.healthStatus }}</a-tag>
                          <a-tag :color="validationStatusColor(item.validationStatus)">{{ item.validationStatus || "unvalidated" }}</a-tag>
                          <a-tag :color="item.dataMode === 'PLACEHOLDER_SOURCE' ? 'red' : 'orange'">{{ item.dataMode }}</a-tag>
                          <a-tag>{{ item.qualityScore }}</a-tag>
                        </a-list-item>
                      </template>
                    </a-list>
                  </a-tab-pane>
                  <a-tab-pane key="candidate" tab="候选源">
                    <a-list :data-source="sources?.candidates ?? []">
                      <template #renderItem="{ item }">
                        <a-list-item>
                          <template #actions>
                            <a-button size="small" @click="refreshSource(item.id)">试刷</a-button>
                            <a-button size="small" :loading="sourceValidatingId === item.id" @click="validateSource(item)">验证</a-button>
                            <a-button size="small" @click="openSourceEvidence(item)">证据</a-button>
                            <a-button
                              size="small"
                              type="primary"
                              :disabled="!canPromoteSource(item)"
                              :title="canPromoteSource(item) ? '已通过验证，可晋升正式源' : '候选源必须先验证通过，且至少解析到 1 条公司或项目证据'"
                              @click="promoteSource(item.id)"
                            >
                              晋升
                            </a-button>
                          </template>
                          <a-list-item-meta :title="item.name">
                            <template #description>
                              <div class="source-meta">
                                <span>{{ item.url }} · {{ item.countries.map(countryLabel).join("、") }} · {{ item.scenarios.join(", ") }}</span>
                                <span>渠道：{{ item.channelLabelZh }} · 目标客户：{{ item.targetCustomerLabelsZh.join("、") || "待确认" }}</span>
                                <span>行业/产品：{{ item.industryLabelsZh.join("、") || "待确认" }}</span>
                                <span>验证：{{ sourceValidationSummary(item) }}</span>
                                <span>last: {{ item.lastFetchStatus }} · evidence {{ item.lastFetchEvidenceCount }} · next {{ formatDate(item.nextRefreshAt) }}</span>
                                <span v-if="item.discoveryQuery">query: {{ item.discoveryQuery }} · confidence {{ item.discoveryConfidence }}</span>
                                <small v-if="item.discoveryReason">{{ item.discoveryReason }}</small>
                                <small v-if="item.lastFetchError">{{ item.lastFetchError }}</small>
                                <small>{{ item.dataModeNote }}</small>
                              </div>
                            </template>
                          </a-list-item-meta>
                          <a-tag color="orange">{{ item.healthStatus }}</a-tag>
                          <a-tag :color="validationStatusColor(item.validationStatus)">{{ item.validationStatus || "unvalidated" }}</a-tag>
                          <a-tag :color="item.dataMode === 'PLACEHOLDER_SOURCE' ? 'red' : 'orange'">{{ item.dataMode }}</a-tag>
                        </a-list-item>
                      </template>
                    </a-list>
                  </a-tab-pane>
                  <a-tab-pane key="discovery" tab="自动准备源">
                    <a-alert
                      show-icon
                      type="info"
                      class="mb-16"
                      message="销售不需要懂 URL，只要选择客户画像"
                      description="先选国家/地区、行业/产品、买家角色和项目场景；系统会自动生成源发现计划，并在配置合规搜索 API 后扩展真实候选 URL。候选源必须验证和晋升后才会进入正式获客。"
                    />
                    <a-card v-if="sourceSearchDiagnostics" size="small" class="mb-16" title="当前源发现能力">
                      <div class="source-meta">
                        <span>搜索模式：{{ sourceSearchDiagnostics.modeLabelZh }}（{{ sourceSearchDiagnostics.provider }}）</span>
                        <span>真实候选 URL 扩展：{{ sourceSearchDiagnostics.liveExpansionEnabled ? "已启用" : "未启用" }}</span>
                        <span>{{ sourceSearchDiagnostics.messageZh }}</span>
                        <small>下一步：{{ sourceSearchDiagnostics.nextActionZh }}</small>
                      </div>
                    </a-card>
                    <div class="source-workflow-strip mb-16">
                      <article>
                        <b>1. 选画像</b>
                        <span>国家/地区、产品/行业、买家角色、项目场景</span>
                      </article>
                      <article>
                        <b>2. 自动找源</b>
                        <span>展会目录、伙伴定位器、协会目录、采购公告、公司目录</span>
                      </article>
                      <article>
                        <b>3. 验证沉淀</b>
                        <span>能解析出公司/项目/联系方式后才晋升正式源</span>
                      </article>
                      <article>
                        <b>4. 重跑获客</b>
                        <span>只返回带证据链、可人工复核的客户</span>
                      </article>
                    </div>
                    <a-alert
                      v-if="latestSourceDiscoveryJob && latestSourceDiscoveryJob.searchProvider === 'disabled'"
                      show-icon
                      type="warning"
                      class="mb-16"
                      message="当前未配置合规搜索 API"
                      description="系统只能生成搜索计划，不能自动扩展真实候选 URL。要稳定获客，需要配置 Bing Search 或 Google Custom Search，或由实施人员导入具体公开目录/展会/采购公告源。"
                    />
                    <a-form layout="vertical">
                      <a-form-item label="国家/地区">
                        <a-select
                          v-model:value="sourceDiscoveryCountryTags"
                          show-search
                          option-filter-prop="label"
                          option-label-prop="children"
                          mode="tags"
                          :max-tag-count="1"
                          placeholder="选择或输入中文/英文国家地区"
                          @change="normalizeSingleSourceDiscoveryCountry"
                        >
                          <a-select-option v-for="item in countryOptions" :key="item.value" :value="item.value" :label="item.label">
                            {{ countryOptionLabel(item) }}
                          </a-select-option>
                        </a-select>
                      </a-form-item>
                      <a-form-item label="所属行业">
                        <a-select
                          v-model:value="sourceDiscoveryIndustryTerms"
                          mode="tags"
                          :options="industryTermOptions"
                          option-filter-prop="label"
                          placeholder="选择或输入中文行业，例如 信息通信行业、企业IT/系统集成"
                          @change="syncSourceDiscoveryProductProfile"
                        />
                      </a-form-item>
                      <a-form-item label="商品类型/产品画像（中文）">
                        <a-select
                          v-model:value="sourceDiscoveryProductTerms"
                          mode="tags"
                          :options="productTermOptions"
                          option-filter-prop="label"
                          placeholder="选择或输入中文产品，例如 交换机/路由器、电脑/笔记本、手机/移动终端"
                          @change="syncSourceDiscoveryProductProfile"
                        />
                        <a-input
                          v-model:value="sourceDiscoveryForm.productProfileZh"
                          class="mt-12"
                          placeholder="可补充更细画像，例如 网络设备和机房建设"
                        />
                      </a-form-item>
                      <a-form-item label="买家角色（中文，可多选/输入）">
                        <a-select v-model:value="sourceDiscoveryForm.buyerRolesZh" mode="tags" :options="buyerRoleOptions" option-filter-prop="label" />
                      </a-form-item>
                      <a-form-item label="项目场景（中文，可多选/输入）">
                        <a-select v-model:value="sourceDiscoveryForm.projectScenariosZh" mode="tags" :options="projectScenarioOptions" option-filter-prop="label" />
                      </a-form-item>
                      <a-form-item label="排除词（中文，可多选/输入）">
                        <a-select v-model:value="sourceDiscoveryForm.excludeTermsZh" mode="tags" :options="excludedTermOptions" option-filter-prop="label" />
                      </a-form-item>
                      <a-button type="primary" block :loading="loading" @click="runSourceDiscoveryJob">按画像自动准备候选源</a-button>
                    </a-form>
                    <a-divider />
                    <a-card size="small" class="mb-16" title="系统会自动寻找哪些源">
                      <div class="source-meta">
                        <span>展会/展商目录：适合找渠道商、系统集成商、解决方案商。</span>
                        <span>行业协会会员目录：适合找长期经营的本地公司和工程服务商。</span>
                        <span>公开采购/招投标公告：适合找有明确项目需求的采购方、EPC、实施单位。</span>
                        <span>厂商伙伴定位器：适合找品牌代理、经销商、集成商，但会排除厂商营销页。</span>
                        <span>公司目录/B2B目录：适合补充公司官网和公开联系方式，需通过质量验证。</span>
                      </div>
                    </a-card>
                    <a-list :data-source="sourceDiscoveryJobs" size="small">
                      <template #renderItem="{ item }">
                        <a-list-item>
                          <a-list-item-meta
                            :title="`${countryLabel(item.country)} · ${item.productProfileZh}`"
                            :description="`${item.status} · 候选源 ${item.candidateCount} · 扩展 URL ${item.expandedUrlCount ?? 0} · 过滤 ${item.filteredUrlCount ?? 0} · ${formatDate(item.createdAt)}。${item.message || ''}`"
                          />
                          <a-space wrap>
                            <a-tag color="blue">{{ item.discoveryQueries.length }} queries</a-tag>
                            <a-tag :color="item.searchProvider === 'disabled' ? 'orange' : 'green'">{{ item.searchProvider || "disabled" }}</a-tag>
                          </a-space>
                        </a-list-item>
                      </template>
                    </a-list>
                  </a-tab-pane>
                </a-tabs>
              </a-card>
            </div>
          </section>

          <RecordsPage
            v-if="activeModule === 'records'"
            :quote-records="quoteRecords"
            :follow-ups="allFollowUps"
            :outreach-records="outreachRecords"
            :audit-logs="auditLogs"
          />

          <AiPage
            v-if="activeModule === 'ai'"
            :skills="skills"
            :ai-invocations="aiInvocations"
            :sales-report="salesReport"
            @run-skill="runSkill"
            @generate-sales-report="generateSalesReport"
          />

          <UsersPage
            v-if="activeModule === 'users'"
            :users="users"
            :new-user="newUser"
            @update:new-user="Object.assign(newUser, $event)"
            @create-user="createUser"
            @disable-user="disableUser"
            @reset-password="resetPassword"
          />
        </a-layout-content>
      </a-layout>
    </a-layout>

    <a-drawer v-model:open="settingsOpen" width="520" title="基础设置与 AI 模型">
      <a-tabs>
        <a-tab-pane key="personal" tab="个人设置">
          <a-form v-if="personalSettings" layout="vertical">
            <a-form-item label="语言"><a-input v-model:value="personalSettings.language" /></a-form-item>
            <a-form-item label="时区"><a-input v-model:value="personalSettings.timezone" /></a-form-item>
            <a-form-item label="默认币种"><a-input v-model:value="personalSettings.currency" /></a-form-item>
            <a-form-item label="报价模板"><a-input v-model:value="personalSettings.quoteTemplate" /></a-form-item>
            <a-form-item label="默认跟进天数"><a-input-number v-model:value="personalSettings.followUpDays" style="width: 100%" /></a-form-item>
            <a-button type="primary" block @click="savePersonalSettings">保存个人设置</a-button>
          </a-form>
        </a-tab-pane>
        <a-tab-pane key="security" tab="账号安全">
          <a-alert
            v-if="currentUser?.forcePasswordChange"
            type="warning"
            show-icon
            message="当前账号必须修改密码后才能使用业务功能"
            class="mb-16"
          />
          <a-form layout="vertical">
            <a-form-item label="当前密码"><a-input-password v-model:value="passwordForm.oldPassword" /></a-form-item>
            <a-form-item label="新密码"><a-input-password v-model:value="passwordForm.newPassword" /></a-form-item>
            <a-button type="primary" block @click="changePassword">修改密码</a-button>
          </a-form>
        </a-tab-pane>
        <a-tab-pane key="ai" tab="AI 模型">
          <a-form v-if="aiSettings" layout="vertical">
            <a-form-item label="启用 AI"><a-switch v-model:checked="aiSettings.enabled" /></a-form-item>
            <a-form-item label="Provider"><a-input v-model:value="aiSettings.provider" /></a-form-item>
            <a-form-item label="Base URL"><a-input v-model:value="aiSettings.baseUrl" /></a-form-item>
            <a-form-item label="Model"><a-input v-model:value="aiSettings.model" /></a-form-item>
            <a-form-item label="API Key"><a-input-password v-model:value="aiSettings.apiKey" /></a-form-item>
            <a-form-item label="Timeout 秒"><a-input-number v-model:value="aiSettings.timeoutSeconds" style="width: 100%" /></a-form-item>
            <a-form-item label="Max Tokens"><a-input-number v-model:value="aiSettings.maxTokens" style="width: 100%" /></a-form-item>
            <a-form-item label="Temperature"><a-input-number v-model:value="aiSettings.temperature" :step="0.1" style="width: 100%" /></a-form-item>
            <a-form-item label="月预算 USD"><a-input-number v-model:value="aiSettings.monthlyBudget" style="width: 100%" /></a-form-item>
            <a-button type="primary" block @click="saveAiSettings">保存 AI 设置</a-button>
          </a-form>
        </a-tab-pane>
      </a-tabs>
    </a-drawer>

    <a-drawer
      v-model:open="sourceEditorOpen"
      width="560"
      :title="sourceEditingId ? '实施高级：编辑公开源' : '实施高级：维护公开源'"
    >
      <a-alert
        show-icon
        type="info"
        class="mb-16"
        message="普通销售不要从这里开始"
        description="这个入口给实施人员或管理员使用。普通销售只需要在“自动准备源”里选择画像；这里仅用于补充已经确认可公开访问的展会目录、协会会员目录、采购公告、伙伴定位器或公司目录 URL，不能把搜索结果页本身当正式源。"
      />
      <a-form layout="vertical">
        <a-form-item label="源名称">
          <a-input v-model:value="sourceForm.name" placeholder="例如 Kenya ICT Integrator Directory" />
        </a-form-item>
        <a-form-item label="源类型">
          <a-select v-model:value="sourceForm.sourceType">
            <a-select-option value="company_directory">公司目录</a-select-option>
            <a-select-option value="association">行业协会会员目录</a-select-option>
            <a-select-option value="exhibition">展会/展商目录</a-select-option>
            <a-select-option value="tender">公开采购/招投标公告</a-select-option>
            <a-select-option value="partner_locator">厂商伙伴定位器</a-select-option>
            <a-select-option value="country_catalog">国家/地区行业目录</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="公开 URL">
          <a-input v-model:value="sourceForm.url" placeholder="https://..." />
        </a-form-item>
        <a-form-item label="覆盖国家/地区">
          <a-select v-model:value="sourceForm.countries" mode="tags" show-search option-filter-prop="label" option-label-prop="children" placeholder="选择或输入国家/地区">
            <a-select-option v-for="item in countryOptions" :key="item.value" :value="item.value" :label="item.label">
              {{ countryOptionLabel(item) }}
            </a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="产品标签">
          <a-select v-model:value="sourceForm.productTags" mode="tags" placeholder="输入后回车，例如 network equipment、solar inverter" />
        </a-form-item>
        <a-form-item label="买家角色">
          <a-select v-model:value="sourceForm.buyerRoles" mode="tags" placeholder="输入后回车，例如 system integrator、project contractor" />
        </a-form-item>
        <a-form-item label="项目场景">
          <a-select v-model:value="sourceForm.scenarios" mode="tags" placeholder="输入后回车，例如 data center project、procurement" />
        </a-form-item>
        <div class="form-grid">
          <a-form-item label="刷新周期">
            <a-select v-model:value="sourceForm.refreshCycle">
              <a-select-option value="weekly">每周</a-select-option>
              <a-select-option value="biweekly">每两周</a-select-option>
              <a-select-option value="monthly">每月</a-select-option>
              <a-select-option value="quarterly">每季度</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="刷新时区">
            <a-input v-model:value="sourceForm.refreshTimezone" placeholder="UTC / Africa/Nairobi" />
          </a-form-item>
        </div>
        <a-form-item label="源质量初始分">
          <a-input-number v-model:value="sourceForm.qualityScore" :min="1" :max="100" style="width: 100%" />
        </a-form-item>
        <a-button type="primary" block :loading="sourceSaving" @click="saveSource">保存源配置</a-button>
      </a-form>
    </a-drawer>

    <a-drawer
      v-model:open="sourceDetailOpen"
      width="720"
      :title="selectedSource ? `源证据链 · ${selectedSource.name}` : '源证据链'"
    >
      <a-alert
        v-if="selectedSource"
        show-icon
        class="mb-16"
        :type="selectedSource.dataMode === 'LIVE_PUBLIC_SOURCE' ? 'success' : 'warning'"
        :message="selectedSource.dataMode"
        :description="selectedSource.dataModeNote"
      />
      <a-card v-if="selectedSource" title="这个源包含哪些信息" class="mb-16">
        <div class="source-meta">
          <span>渠道类型：{{ selectedSource.channelLabelZh }}</span>
          <span>目标客户分类：{{ selectedSource.targetCustomerLabelsZh.join("、") || "待确认" }}</span>
          <span>所属行业/产品：{{ selectedSource.industryLabelsZh.join("、") || "待确认" }}</span>
          <span>覆盖地区：{{ selectedSource.countries.map(countryLabel).join("、") }}</span>
          <span>验证状态：{{ sourceValidationSummary(selectedSource) }}</span>
          <span v-if="selectedSource.validationRecommendation">建议动作：{{ selectedSource.validationRecommendation }}</span>
          <small>{{ selectedSource.sourceDescriptionZh }}</small>
        </div>
      </a-card>
      <a-alert
        v-if="sourceHealth"
        show-icon
        class="mb-16"
        :type="sourceHealth.lastFetchStatus === 'failed' || sourceHealth.lastFetchStatus === 'rate_limited' ? 'warning' : 'info'"
        :message="`源健康：${sourceHealth.lastFetchStatus} · 证据页 ${sourceHealth.evidencePages}`"
        :description="`失败分类：${sourceHealth.failureCategory || '无'}。${sourceHealth.recommendation} 下次刷新：${formatDate(sourceHealth.nextRefreshAt)}`"
      />
      <a-tabs>
        <a-tab-pane key="evidence" tab="证据页">
          <a-empty v-if="sourceEvidencePages.length === 0" description="还没有证据页。请先刷新非占位源，或晋升候选源后再试刷。" />
          <a-list v-else :data-source="sourceEvidencePages" item-layout="vertical">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta :title="item.pageTitle">
                  <template #description>
                    <div class="source-meta">
                      <a :href="item.url" target="_blank" rel="noreferrer">{{ item.url }}</a>
                      <span>抓取时间：{{ formatDate(item.fetchedAt) }} · {{ item.dataMode }}</span>
                      <span>联系方式来源：{{ item.contactSource }}</span>
                      <span v-if="item.contactVerification">
                        验证：{{ item.contactVerification.status }} · {{ item.contactVerification.score }}分 ·
                        {{ item.contactVerification.riskLabels.join(", ") }}
                      </span>
                    </div>
                  </template>
                </a-list-item-meta>
                <p class="evidence-excerpt">{{ item.excerpt }}</p>
                <a-alert
                  v-if="item.contactVerification"
                  show-icon
                  type="info"
                  :message="item.contactVerification.explanation"
                  class="mt-8"
                />
              </a-list-item>
            </template>
          </a-list>
        </a-tab-pane>
        <a-tab-pane key="jobs" tab="抓取任务">
          <a-empty v-if="sourceFetchJobs.length === 0" description="还没有抓取任务记录。" />
          <a-list v-else :data-source="sourceFetchJobs">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta
                  :title="`${item.status} · ${item.triggerType}`"
                  :description="`任务 ${item.id} · 重试 ${item.retryCount} · ${formatDate(item.createdAt)}`"
                />
                <a-tag :color="item.status === 'fetched' ? 'green' : item.status === 'failed' ? 'red' : 'orange'">{{ item.status }}</a-tag>
                <a-tag v-if="item.failureCategory" color="purple">{{ item.failureCategory }}</a-tag>
                <small v-if="item.errorMessage" class="job-error">{{ item.errorMessage }}</small>
              </a-list-item>
            </template>
          </a-list>
        </a-tab-pane>
        <a-tab-pane key="parse" tab="解析配置">
          <a-alert
            show-icon
            type="info"
            class="mb-16"
            message="用声明式规则解析新源"
            description="只保存 CSS 选择器和正则，不执行动态爬虫脚本。预览通过后，刷新源时会优先使用这套规则。"
          />
          <a-form layout="vertical">
            <a-form-item label="规则名称">
              <a-input v-model:value="sourceParseForm.name" />
            </a-form-item>
            <a-form-item label="源类型">
              <a-input v-model:value="sourceParseForm.sourceType" />
            </a-form-item>
            <a-form-item label="列表项选择器">
              <a-input v-model:value="sourceParseForm.listItemSelector" placeholder=".company-card / article.member" />
            </a-form-item>
            <a-form-item label="公司名选择器">
              <a-input v-model:value="sourceParseForm.companyNameSelector" placeholder=".name / h2 / .company" />
            </a-form-item>
            <a-form-item label="官网/详情链接选择器">
              <a-input v-model:value="sourceParseForm.websiteSelector" placeholder="a.website / a.profile" />
            </a-form-item>
            <a-form-item label="摘要选择器">
              <a-input v-model:value="sourceParseForm.excerptSelector" placeholder=".summary / .description" />
            </a-form-item>
            <a-form-item label="联系方式正则">
              <a-input v-model:value="sourceParseForm.contactRegex" />
            </a-form-item>
            <a-form-item label="最少预期条数">
              <a-input-number v-model:value="sourceParseForm.minExpectedItems" :min="1" :max="50" style="width: 100%" />
            </a-form-item>
            <a-space>
              <a-button type="primary" @click="saveSourceParseProfile">保存解析规则</a-button>
              <a-button @click="previewSourceParse">运行解析预览</a-button>
            </a-space>
          </a-form>
          <a-divider />
          <a-list :data-source="sourceParseProfiles" size="small">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta
                  :title="`${item.name} · ${item.status}`"
                  :description="`${item.listItemSelector} -> ${item.companyNameSelector} · ${formatDate(item.updatedAt)}`"
                />
                <a-tag :color="item.status === 'enabled' ? 'green' : 'default'">{{ item.status }}</a-tag>
              </a-list-item>
            </template>
          </a-list>
          <a-alert
            v-if="sourceParsePreview"
            show-icon
            class="mt-16"
            :type="sourceParsePreview.status === 'parsed' ? 'success' : 'warning'"
            :message="`解析预览：${sourceParsePreview.status} · ${sourceParsePreview.extractedCount} 条`"
            :description="sourceParsePreview.message"
          />
          <a-list v-if="sourceParsePreview" :data-source="sourceParsePreview.evidencePages" item-layout="vertical" class="mt-12">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta :title="item.title">
                  <template #description>
                    <div class="source-meta">
                      <a :href="item.url" target="_blank" rel="noreferrer">{{ item.url }}</a>
                      <span>联系方式：{{ item.contactSource }}</span>
                    </div>
                  </template>
                </a-list-item-meta>
                <p class="evidence-excerpt">{{ item.excerpt }}</p>
              </a-list-item>
            </template>
          </a-list>
        </a-tab-pane>
      </a-tabs>
    </a-drawer>

    <a-drawer v-model:open="inquiryOpen" width="520" title="新建询盘">
      <a-form layout="vertical">
        <a-alert
          show-icon
          type="info"
          class="mb-16"
          message="支持两种询盘入口"
          description="客户发 Excel 时直接上传表格；客户只发 WhatsApp/邮件文字时，把原文粘到询盘原文。两种方式都会进入产品匹配、AI 报价、报价文本和 Excel 导出流程。"
        />
        <a-form-item label="客户公司"><a-input v-model:value="newInquiry.customerCompany" /></a-form-item>
        <a-form-item label="国家/地区">
          <a-select
            v-model:value="newInquiryCountryTags"
            show-search
            option-filter-prop="label"
            option-label-prop="children"
            mode="tags"
            :max-tag-count="1"
            placeholder="选择或输入中文/英文国家地区"
            @change="normalizeSingleInquiryCountry"
          >
            <a-select-option v-for="item in countryOptions" :key="item.value" :value="item.value" :label="item.label">
              {{ countryOptionLabel(item) }}
            </a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="来源"><a-input v-model:value="newInquiry.source" /></a-form-item>
        <a-form-item label="是否急单"><a-switch v-model:checked="newInquiry.urgent" /></a-form-item>
        <a-form-item label="客户 Excel 询盘">
          <a-upload-dragger :before-upload="importInquiryExcel" :show-upload-list="false" accept=".xlsx,.xls">
            <p class="upload-title">拖拽或点击上传客户询盘 Excel</p>
            <p class="upload-desc">支持列名：型号/SKU/Model/Part No 与 数量/Qty/Quantity。上传后自动创建询盘并进入报价。</p>
          </a-upload-dragger>
        </a-form-item>
        <a-form-item label="询盘原文"><a-textarea v-model:value="newInquiry.rawText" :rows="6" /></a-form-item>
        <a-button type="primary" block @click="createInquiry">创建并进入报价</a-button>
      </a-form>
    </a-drawer>

    <a-drawer v-model:open="pendingPricingOpen" width="420" title="补充待询价成本">
      <a-form layout="vertical">
        <a-alert
          v-if="selectedPendingPricing"
          show-icon
          type="warning"
          class="mb-16"
          :message="`型号 ${selectedPendingPricing.sku} 需要确认成本`"
          description="未确认成本不会静默进入正式报价；补价后可选择同步更新产品库。"
        />
        <a-form-item label="成本价"><a-input-number v-model:value="pendingPricingForm.costUsd" style="width: 100%" /></a-form-item>
        <a-form-item label="币种"><a-input v-model:value="pendingPricingForm.currency" /></a-form-item>
        <a-form-item label="供应商/来源"><a-input v-model:value="pendingPricingForm.supplier" /></a-form-item>
        <a-form-item label="有效期"><a-input v-model:value="pendingPricingForm.validUntil" placeholder="YYYY-MM-DD" /></a-form-item>
        <a-form-item label="备注"><a-textarea v-model:value="pendingPricingForm.note" :rows="3" /></a-form-item>
        <a-form-item><a-checkbox v-model:checked="pendingPricingForm.updateProductCatalog">同步更新产品库</a-checkbox></a-form-item>
        <a-button type="primary" block :disabled="!selectedPendingPricing" @click="resolvePendingPricing">保存补价</a-button>
      </a-form>
    </a-drawer>
  </a-config-provider>
</template>

<script setup lang="ts">
import { computed, defineAsyncComponent, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import {
  DashboardOutlined,
  DatabaseOutlined,
  FileTextOutlined,
  HistoryOutlined,
  PlusOutlined,
  ReloadOutlined,
  SearchOutlined,
  SettingOutlined,
  TeamOutlined,
  ThunderboltOutlined,
  UserOutlined,
} from "@ant-design/icons-vue";

import {
  api,
  type AiInvocation,
  type AiSettings,
  type AiSkill,
  type AuditLog,
  type CatalogImportResult,
  type DashboardSummary,
  type DiscoveryRun,
  type Inquiry,
  type Lead,
  type LeadFollowUp,
  type LeadProfileDictionaries,
  type LeadProfileTerm,
  type LeadEvidencePage,
  type OutreachRecord,
  type PendingPricingItem,
  type PersonalSettings,
  type Product,
  type ProductDictionaries,
  type ProductProfile,
  type ProductTerm,
  type QuoteRecord,
  type QuoteRule,
  type QuoteSuggestion,
  type SalesReport,
  type SourceDiscoveryJob,
  type SourceDiscoveryRequest,
  type SourceFetchJob,
  type SourceHealthSummary,
  type SourceItem,
  type SourceLibrary,
  type SourceParsePreview,
  type SourceParseProfile,
  type SourceParseProfileRequest,
  type SourcePlanItem,
  type SourceSearchDiagnostics,
  type SourceUpsertRequest,
  type User,
} from "./api";
import { formatDate, formatMoney } from "./utils/format";

const AiPage = defineAsyncComponent(() => import("./pages/AiPage.vue"));
const OverviewPage = defineAsyncComponent(() => import("./pages/OverviewPage.vue"));
const RecordsPage = defineAsyncComponent(() => import("./pages/RecordsPage.vue"));
const UsersPage = defineAsyncComponent(() => import("./pages/UsersPage.vue"));

type ModuleKey = "overview" | "lead" | "quote" | "library" | "records" | "ai" | "users";

const navItems = [
  { key: "overview", label: "销售总览", icon: DashboardOutlined },
  { key: "lead", label: "自动获客", icon: SearchOutlined },
  { key: "quote", label: "报价工作台", icon: FileTextOutlined },
  { key: "library", label: "产品库与源目录", icon: DatabaseOutlined },
  { key: "records", label: "记录与跟进", icon: HistoryOutlined },
  { key: "ai", label: "AI 助手", icon: ThunderboltOutlined },
  { key: "users", label: "用户与权限", icon: TeamOutlined },
] as const;

const activeModule = ref<ModuleKey>("overview");
const selectedKeys = computed(() => [activeModule.value]);
const loading = ref(false);
const authToken = ref(localStorage.getItem("sales_intel_token") ?? "");
const authenticated = ref(Boolean(authToken.value));
const currentUser = ref<User | null>(null);
const settingsOpen = ref(false);
const inquiryOpen = ref(false);
const sourceDetailOpen = ref(false);
const sourceEditorOpen = ref(false);
const pendingPricingOpen = ref(false);

const dashboard = ref<DashboardSummary | null>(null);
const users = ref<User[]>([]);
const personalSettings = ref<PersonalSettings | null>(null);
const aiSettings = ref<AiSettings | null>(null);
const skills = ref<AiSkill[]>([]);
const aiInvocations = ref<AiInvocation[]>([]);
const salesReport = ref<SalesReport | null>(null);
const discovery = ref<DiscoveryRun | null>(null);
const leadDictionaries = ref<LeadProfileDictionaries | null>(null);
const productDictionaries = ref<ProductDictionaries | null>(null);
const selectedLead = ref<Lead | null>(null);
const leadFollowUps = ref<LeadFollowUp[]>([]);
const allFollowUps = ref<LeadFollowUp[]>([]);
const inquiries = ref<Inquiry[]>([]);
const selectedInquiry = ref<Inquiry | null>(null);
const quoteSuggestion = ref<QuoteSuggestion | null>(null);
const quoteRule = ref<QuoteRule | null>(null);
const quoteText = ref("");
const products = ref<Product[]>([]);
const lastCatalogImport = ref<CatalogImportResult | null>(null);
const sources = ref<SourceLibrary | null>(null);
const selectedSource = ref<SourceItem | null>(null);
const selectedPendingPricing = ref<PendingPricingItem | null>(null);
const sourceDiscoveryJobs = ref<SourceDiscoveryJob[]>([]);
const sourceSearchDiagnostics = ref<SourceSearchDiagnostics | null>(null);
const sourceFetchJobs = ref<SourceFetchJob[]>([]);
const sourceEvidencePages = ref<LeadEvidencePage[]>([]);
const sourceHealth = ref<SourceHealthSummary | null>(null);
const sourceParseProfiles = ref<SourceParseProfile[]>([]);
const sourceParsePreview = ref<SourceParsePreview | null>(null);
const pendingPricing = ref<PendingPricingItem[]>([]);
const quoteRecords = ref<QuoteRecord[]>([]);
const outreachRecords = ref<OutreachRecord[]>([]);
const auditLogs = ref<AuditLog[]>([]);

const loginForm = reactive({ username: "sales@example.com", password: "password" });
const passwordForm = reactive({ oldPassword: "", newPassword: "" });
const leadFollowUpForm = reactive({
  channel: "WhatsApp",
  status: "已联系",
  content: "",
  nextFollowUpAt: "",
});

const leadProfile = reactive<ProductProfile>({
  name: "高科技产品出口获客画像",
  productDescription: "交换机/路由器、电脑/笔记本、手机/移动终端",
  region: "United Arab Emirates",
  buyerRoles: ["系统集成商", "网络工程承包商", "IT分销商", "企业设备经销商"],
  scenarios: ["数据中心建设项目", "办公终端批量采购", "移动终端批量采购", "园区网络升级"],
  excludedTerms: ["终端消费者", "家用路由器", "品牌厂商官网", "零售电商"],
});

const sourceEditingId = ref("");
const sourceSaving = ref(false);
const sourceValidatingId = ref("");
const sourceLibraryTab = ref("discovery");
const selectedIndustryTerms = ref<string[]>(["信息通信行业", "企业IT/系统集成", "高科技产品分销"]);
const selectedProductTerms = ref<string[]>(["交换机/路由器", "电脑/笔记本", "手机/移动终端"]);
const sourceDiscoveryIndustryTerms = ref<string[]>(["信息通信行业", "企业IT/系统集成", "高科技产品分销"]);
const sourceDiscoveryProductTerms = ref<string[]>(["交换机/路由器", "电脑/笔记本", "手机/移动终端"]);
const leadRegionTags = ref<string[]>([leadProfile.region]);
const sourceDiscoveryCountryTags = ref<string[]>(["Ethiopia"]);
const sourceForm = reactive<SourceUpsertRequest>({
  name: "",
  sourceType: "company_directory",
  url: "",
  countries: ["Global"],
  productTags: ["export product"],
  buyerRoles: ["buyer"],
  scenarios: ["procurement"],
  refreshCycle: "weekly",
  refreshTimezone: "UTC",
  qualityScore: 70,
});

const sourceDiscoveryForm = reactive<SourceDiscoveryRequest>({
  country: "Ethiopia",
  productProfileZh: "交换机/路由器、电脑/笔记本、手机/移动终端",
  buyerRolesZh: ["系统集成商", "网络工程承包商", "IT分销商", "企业设备经销商"],
  projectScenariosZh: ["数据中心建设项目", "办公终端批量采购", "移动终端批量采购", "园区网络升级"],
  excludeTermsZh: ["终端消费者", "家用路由器", "品牌厂商官网", "零售电商"],
});

const sourceParseForm = reactive<SourceParseProfileRequest>({
  name: "公司卡片解析规则",
  sourceType: "company_directory",
  listItemSelector: ".company-card",
  companyNameSelector: ".name",
  websiteSelector: "a.website",
  excerptSelector: ".summary",
  contactRegex: "[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}",
  paginationSelector: "",
  detailLinkSelector: "",
  minExpectedItems: 1,
});

const newInquiry = reactive({
  customerCompany: "Al Noor Digital Projects",
  country: "Saudi Arabia",
  source: "manual",
  urgent: true,
  rawText: "Need switches and firewall appliances for a project site. Please quote best price and lead time.",
});
const newInquiryCountryTags = ref<string[]>([newInquiry.country]);

const pendingPricingForm = reactive({
  costUsd: 0,
  currency: "USD",
  supplier: "",
  validUntil: "",
  note: "",
  updateProductCatalog: true,
});

const newUser = reactive({ name: "New Sales", username: "new.sales@example.com", roles: ["sales"] });

const moduleCopy: Record<ModuleKey, { title: string; desc: string }> = {
  overview: { title: "销售总览", desc: "用真实后端统计线索、询盘、报价记录和系统健康。" },
  lead: { title: "自动获客", desc: "根据产品画像、买家角色、项目场景和国家动态选择源，并生成带证据链的线索。" },
  quote: { title: "报价工作台", desc: "处理询盘、产品匹配、待询价、AI 报价、报价文本和 Excel 导出。" },
  library: { title: "产品库与源目录", desc: "导入个人产品库，维护正式源、候选源、健康状态和刷新周期。" },
  records: { title: "记录与跟进", desc: "查看报价记录、触达记录、AI 调用和审计日志。" },
  ai: { title: "AI 助手", desc: "运行报价建议、报表生成、线索解释、开发信和源诊断等 Skill。" },
  users: { title: "用户与权限", desc: "使用轻量 JeecgBoot 风格用户、角色、登录登出和权限隔离。" },
};

const quoteColumns = [
  { title: "型号", dataIndex: "sku", key: "sku" },
  { title: "数量", dataIndex: "quantity", key: "quantity" },
  { title: "成本 USD", dataIndex: "costUsd", key: "costUsd" },
  { title: "建议价", dataIndex: "suggestedPriceUsd", key: "suggestedPriceUsd" },
  { title: "利润", dataIndex: "margin", key: "margin" },
  { title: "状态", dataIndex: "status", key: "status" },
];

const productColumns = [
  { title: "SKU", dataIndex: "sku", key: "sku" },
  { title: "名称", dataIndex: "name", key: "name" },
  { title: "品牌", dataIndex: "brand", key: "brand" },
  { title: "分类", dataIndex: "category", key: "category" },
  { title: "成本", dataIndex: "costUsd", key: "costUsd" },
  { title: "币种", dataIndex: "currency", key: "currency" },
];

const countryOptions = [
  { value: "Global", label: "全球 / Global" },
  { value: "Middle East", label: "中东 / Middle East" },
  { value: "Africa", label: "非洲 / Africa" },
  { value: "East Africa", label: "东非 / East Africa" },
  { value: "West Africa", label: "西非 / West Africa" },
  { value: "Southeast Asia", label: "东南亚 / Southeast Asia" },
  { value: "South Asia", label: "南亚 / South Asia" },
  { value: "Central Asia", label: "中亚 / Central Asia" },
  { value: "Latin America", label: "拉美 / Latin America" },
  { value: "Europe", label: "欧洲 / Europe" },
  { value: "Eastern Europe", label: "东欧 / Eastern Europe" },
  { value: "United Arab Emirates", label: "阿联酋 / United Arab Emirates" },
  { value: "Saudi Arabia", label: "沙特阿拉伯 / Saudi Arabia" },
  { value: "Qatar", label: "卡塔尔 / Qatar" },
  { value: "Kuwait", label: "科威特 / Kuwait" },
  { value: "Oman", label: "阿曼 / Oman" },
  { value: "Bahrain", label: "巴林 / Bahrain" },
  { value: "Jordan", label: "约旦 / Jordan" },
  { value: "Iraq", label: "伊拉克 / Iraq" },
  { value: "Iran", label: "伊朗 / Iran" },
  { value: "Syria", label: "叙利亚 / Syria" },
  { value: "Palestine", label: "巴勒斯坦 / Palestine" },
  { value: "Israel", label: "以色列 / Israel" },
  { value: "Lebanon", label: "黎巴嫩 / Lebanon" },
  { value: "Yemen", label: "也门 / Yemen" },
  { value: "Turkey", label: "土耳其 / Turkey" },
  { value: "Azerbaijan", label: "阿塞拜疆 / Azerbaijan" },
  { value: "Georgia", label: "格鲁吉亚 / Georgia" },
  { value: "Armenia", label: "亚美尼亚 / Armenia" },
  { value: "Egypt", label: "埃及 / Egypt" },
  { value: "South Africa", label: "南非 / South Africa" },
  { value: "Kenya", label: "肯尼亚 / Kenya" },
  { value: "Ethiopia", label: "埃塞俄比亚 / Ethiopia" },
  { value: "Nigeria", label: "尼日利亚 / Nigeria" },
  { value: "Ghana", label: "加纳 / Ghana" },
  { value: "Tanzania", label: "坦桑尼亚 / Tanzania" },
  { value: "Uganda", label: "乌干达 / Uganda" },
  { value: "Rwanda", label: "卢旺达 / Rwanda" },
  { value: "Morocco", label: "摩洛哥 / Morocco" },
  { value: "Algeria", label: "阿尔及利亚 / Algeria" },
  { value: "Tunisia", label: "突尼斯 / Tunisia" },
  { value: "Mauritania", label: "毛里塔尼亚 / Mauritania" },
  { value: "Senegal", label: "塞内加尔 / Senegal" },
  { value: "Ivory Coast", label: "科特迪瓦 / Ivory Coast" },
  { value: "Cameroon", label: "喀麦隆 / Cameroon" },
  { value: "Angola", label: "安哥拉 / Angola" },
  { value: "Zambia", label: "赞比亚 / Zambia" },
  { value: "Mozambique", label: "莫桑比克 / Mozambique" },
  { value: "Zimbabwe", label: "津巴布韦 / Zimbabwe" },
  { value: "Namibia", label: "纳米比亚 / Namibia" },
  { value: "Botswana", label: "博茨瓦纳 / Botswana" },
  { value: "Democratic Republic of the Congo", label: "刚果（金） / Democratic Republic of the Congo" },
  { value: "Sudan", label: "苏丹 / Sudan" },
  { value: "Libya", label: "利比亚 / Libya" },
  { value: "Russia", label: "俄罗斯 / Russia" },
  { value: "Kazakhstan", label: "哈萨克斯坦 / Kazakhstan" },
  { value: "Uzbekistan", label: "乌兹别克斯坦 / Uzbekistan" },
  { value: "Kyrgyzstan", label: "吉尔吉斯斯坦 / Kyrgyzstan" },
  { value: "Tajikistan", label: "塔吉克斯坦 / Tajikistan" },
  { value: "Turkmenistan", label: "土库曼斯坦 / Turkmenistan" },
  { value: "India", label: "印度 / India" },
  { value: "Pakistan", label: "巴基斯坦 / Pakistan" },
  { value: "Bangladesh", label: "孟加拉国 / Bangladesh" },
  { value: "Sri Lanka", label: "斯里兰卡 / Sri Lanka" },
  { value: "Nepal", label: "尼泊尔 / Nepal" },
  { value: "Indonesia", label: "印度尼西亚 / Indonesia" },
  { value: "Malaysia", label: "马来西亚 / Malaysia" },
  { value: "Thailand", label: "泰国 / Thailand" },
  { value: "Vietnam", label: "越南 / Vietnam" },
  { value: "Philippines", label: "菲律宾 / Philippines" },
  { value: "Myanmar", label: "缅甸 / Myanmar" },
  { value: "Cambodia", label: "柬埔寨 / Cambodia" },
  { value: "Laos", label: "老挝 / Laos" },
  { value: "Singapore", label: "新加坡 / Singapore" },
  { value: "China", label: "中国 / China" },
  { value: "Hong Kong", label: "中国香港 / Hong Kong" },
  { value: "Taiwan", label: "中国台湾 / Taiwan" },
  { value: "Japan", label: "日本 / Japan" },
  { value: "South Korea", label: "韩国 / South Korea" },
  { value: "Australia", label: "澳大利亚 / Australia" },
  { value: "New Zealand", label: "新西兰 / New Zealand" },
  { value: "United States", label: "美国 / United States" },
  { value: "United States of America", label: "美国 / United States of America" },
  { value: "Canada", label: "加拿大 / Canada" },
  { value: "Mexico", label: "墨西哥 / Mexico" },
  { value: "Brazil", label: "巴西 / Brazil" },
  { value: "Chile", label: "智利 / Chile" },
  { value: "Peru", label: "秘鲁 / Peru" },
  { value: "Colombia", label: "哥伦比亚 / Colombia" },
  { value: "Argentina", label: "阿根廷 / Argentina" },
  { value: "Ecuador", label: "厄瓜多尔 / Ecuador" },
  { value: "Bolivia", label: "玻利维亚 / Bolivia" },
  { value: "Paraguay", label: "巴拉圭 / Paraguay" },
  { value: "Uruguay", label: "乌拉圭 / Uruguay" },
  { value: "Panama", label: "巴拿马 / Panama" },
  { value: "Costa Rica", label: "哥斯达黎加 / Costa Rica" },
  { value: "Guatemala", label: "危地马拉 / Guatemala" },
  { value: "Belize", label: "伯利兹 / Belize" },
  { value: "Dominican Republic", label: "多米尼加共和国 / Dominican Republic" },
  { value: "Germany", label: "德国 / Germany" },
  { value: "France", label: "法国 / France" },
  { value: "United Kingdom", label: "英国 / United Kingdom" },
  { value: "Netherlands", label: "荷兰 / Netherlands" },
  { value: "Spain", label: "西班牙 / Spain" },
  { value: "Italy", label: "意大利 / Italy" },
  { value: "Poland", label: "波兰 / Poland" },
  { value: "Romania", label: "罗马尼亚 / Romania" },
  { value: "Czech Republic", label: "捷克 / Czech Republic" },
  { value: "Hungary", label: "匈牙利 / Hungary" },
  { value: "Serbia", label: "塞尔维亚 / Serbia" },
  { value: "Ukraine", label: "乌克兰 / Ukraine" },
  { value: "Belgium", label: "比利时 / Belgium" },
  { value: "Switzerland", label: "瑞士 / Switzerland" },
  { value: "Austria", label: "奥地利 / Austria" },
  { value: "Portugal", label: "葡萄牙 / Portugal" },
  { value: "Greece", label: "希腊 / Greece" },
  { value: "Denmark", label: "丹麦 / Denmark" },
  { value: "Sweden", label: "瑞典 / Sweden" },
  { value: "Norway", label: "挪威 / Norway" },
  { value: "Finland", label: "芬兰 / Finland" },
  { value: "Türkiye", label: "土耳其 / Türkiye" },
  { value: "Mongolia", label: "蒙古 / Mongolia" },
  { value: "Afghanistan", label: "阿富汗 / Afghanistan" },
  { value: "Maldives", label: "马尔代夫 / Maldives" },
  { value: "Brunei", label: "文莱 / Brunei" },
  { value: "Timor-Leste", label: "东帝汶 / Timor-Leste" },
  { value: "Papua New Guinea", label: "巴布亚新几内亚 / Papua New Guinea" },
  { value: "Fiji", label: "斐济 / Fiji" },
  { value: "Samoa", label: "萨摩亚 / Samoa" },
  { value: "Solomon Islands", label: "所罗门群岛 / Solomon Islands" },
  { value: "Vanuatu", label: "瓦努阿图 / Vanuatu" },
  { value: "Tonga", label: "汤加 / Tonga" },
  { value: "Kiribati", label: "基里巴斯 / Kiribati" },
  { value: "Madagascar", label: "马达加斯加 / Madagascar" },
  { value: "Mauritius", label: "毛里求斯 / Mauritius" },
  { value: "Seychelles", label: "塞舌尔 / Seychelles" },
  { value: "Somalia", label: "索马里 / Somalia" },
  { value: "Djibouti", label: "吉布提 / Djibouti" },
  { value: "Eritrea", label: "厄立特里亚 / Eritrea" },
  { value: "South Sudan", label: "南苏丹 / South Sudan" },
  { value: "Mali", label: "马里 / Mali" },
  { value: "Niger", label: "尼日尔 / Niger" },
  { value: "Burkina Faso", label: "布基纳法索 / Burkina Faso" },
  { value: "Benin", label: "贝宁 / Benin" },
  { value: "Togo", label: "多哥 / Togo" },
  { value: "Sierra Leone", label: "塞拉利昂 / Sierra Leone" },
  { value: "Liberia", label: "利比里亚 / Liberia" },
  { value: "Guinea", label: "几内亚 / Guinea" },
  { value: "Gambia", label: "冈比亚 / Gambia" },
  { value: "Cape Verde", label: "佛得角 / Cape Verde" },
  { value: "Malawi", label: "马拉维 / Malawi" },
  { value: "Lesotho", label: "莱索托 / Lesotho" },
  { value: "Eswatini", label: "斯威士兰 / Eswatini" },
  { value: "Gabon", label: "加蓬 / Gabon" },
  { value: "Republic of the Congo", label: "刚果（布） / Republic of the Congo" },
  { value: "Equatorial Guinea", label: "赤道几内亚 / Equatorial Guinea" },
  { value: "Central African Republic", label: "中非共和国 / Central African Republic" },
  { value: "Chad", label: "乍得 / Chad" },
  { value: "Honduras", label: "洪都拉斯 / Honduras" },
  { value: "El Salvador", label: "萨尔瓦多 / El Salvador" },
  { value: "Nicaragua", label: "尼加拉瓜 / Nicaragua" },
  { value: "Venezuela", label: "委内瑞拉 / Venezuela" },
  { value: "Jamaica", label: "牙买加 / Jamaica" },
  { value: "Trinidad and Tobago", label: "特立尼达和多巴哥 / Trinidad and Tobago" },
  { value: "Barbados", label: "巴巴多斯 / Barbados" },
  { value: "Bahamas", label: "巴哈马 / Bahamas" },
  { value: "Cuba", label: "古巴 / Cuba" },
  { value: "Haiti", label: "海地 / Haiti" },
  { value: "Guyana", label: "圭亚那 / Guyana" },
  { value: "Suriname", label: "苏里南 / Suriname" },
  { value: "Ireland", label: "爱尔兰 / Ireland" },
  { value: "Andorra", label: "安道尔 / Andorra" },
  { value: "Iceland", label: "冰岛 / Iceland" },
  { value: "Luxembourg", label: "卢森堡 / Luxembourg" },
  { value: "Croatia", label: "克罗地亚 / Croatia" },
  { value: "Slovenia", label: "斯洛文尼亚 / Slovenia" },
  { value: "Slovakia", label: "斯洛伐克 / Slovakia" },
  { value: "Bulgaria", label: "保加利亚 / Bulgaria" },
  { value: "Albania", label: "阿尔巴尼亚 / Albania" },
  { value: "Bosnia and Herzegovina", label: "波黑 / Bosnia and Herzegovina" },
  { value: "North Macedonia", label: "北马其顿 / North Macedonia" },
  { value: "Montenegro", label: "黑山 / Montenegro" },
  { value: "Moldova", label: "摩尔多瓦 / Moldova" },
  { value: "Belarus", label: "白俄罗斯 / Belarus" },
  { value: "Lithuania", label: "立陶宛 / Lithuania" },
  { value: "Latvia", label: "拉脱维亚 / Latvia" },
  { value: "Estonia", label: "爱沙尼亚 / Estonia" },
  { value: "Malta", label: "马耳他 / Malta" },
  { value: "Cyprus", label: "塞浦路斯 / Cyprus" },
  { value: "Liechtenstein", label: "列支敦士登 / Liechtenstein" },
  { value: "Monaco", label: "摩纳哥 / Monaco" },
  { value: "San Marino", label: "圣马力诺 / San Marino" },
  { value: "Vatican City", label: "梵蒂冈 / Vatican City" },
  { value: "Kosovo", label: "科索沃 / Kosovo" },
  { value: "Puerto Rico", label: "波多黎各 / Puerto Rico" },
  { value: "Aruba", label: "阿鲁巴 / Aruba" },
  { value: "Curacao", label: "库拉索 / Curacao" },
  { value: "Bermuda", label: "百慕大 / Bermuda" },
  { value: "Cayman Islands", label: "开曼群岛 / Cayman Islands" },
  { value: "Greenland", label: "格陵兰 / Greenland" },
  { value: "French Polynesia", label: "法属波利尼西亚 / French Polynesia" },
  { value: "New Caledonia", label: "新喀里多尼亚 / New Caledonia" },
  { value: "Marshall Islands", label: "马绍尔群岛 / Marshall Islands" },
  { value: "Micronesia", label: "密克罗尼西亚 / Micronesia" },
  { value: "Palau", label: "帕劳 / Palau" },
  { value: "Nauru", label: "瑙鲁 / Nauru" },
];
const countryLabelMap = new Map(countryOptions.map((item) => [item.value, item.label]));
const countryAliasMap = new Map<string, string>();
for (const item of countryOptions) {
  countryAliasMap.set(item.value.toLowerCase(), item.value);
  const [zhLabel, enLabel] = item.label.split("/").map((part) => part.trim());
  if (zhLabel) countryAliasMap.set(zhLabel.toLowerCase(), item.value);
  if (enLabel) countryAliasMap.set(enLabel.toLowerCase(), item.value);
}

const isAuthenticated = computed(() => authenticated.value);
const showEvidenceGuide = computed(() => discovery.value?.dataMode === "REAL_EVIDENCE_REQUIRED" && discovery.value.leads.length === 0);
const buyerRoleOptions = computed(() => dictionaryOptions(leadDictionaries.value?.buyerRoles ?? []));
const projectScenarioOptions = computed(() => dictionaryOptions(leadDictionaries.value?.projectScenarios ?? []));
const excludedTermOptions = computed(() => dictionaryOptions(leadDictionaries.value?.excludedTerms ?? []));
const industryTermOptions = computed(() => productDictionaryOptions(industryProductTerms()));
const productTermOptions = computed(() => productDictionaryOptions(concreteProductTerms()));
const visibleProductTerms = computed(() => {
  const terms = productDictionaries.value?.productTerms ?? [];
  const selected = new Set([
    ...selectedIndustryTerms.value,
    ...selectedProductTerms.value,
    ...sourceDiscoveryIndustryTerms.value,
    ...sourceDiscoveryProductTerms.value,
  ]);
  const pinned = terms.filter((term) => selected.has(term.labelZh));
  const rest = terms.filter((term) => !selected.has(term.labelZh));
  return [...pinned, ...rest].slice(0, 8);
});
const latestSourceDiscoveryJob = computed(() => sourceDiscoveryJobs.value[0] ?? null);
const actionableSources = computed(() => {
  const allSources = [...(sources.value?.formal ?? []), ...(sources.value?.candidates ?? [])];
  return allSources.filter((source) => source.dataMode !== "PLACEHOLDER_SOURCE" && ["healthy", "testing", "failed"].includes(source.healthStatus));
});
const hasEvidenceReadySource = computed(() =>
  (sources.value?.formal ?? []).some(
    (source) =>
      source.dataMode === "LIVE_PUBLIC_SOURCE" &&
      source.lastFetchEvidenceCount > 0 &&
      source.countries.some((country) => country === "Global" || country === leadProfile.region),
  ),
);

function handleMenuClick(event: { key: string }) {
  activeModule.value = event.key as ModuleKey;
}

function navigateModule(module: string) {
  if (navItems.some((item) => item.key === module)) {
    activeModule.value = module as ModuleKey;
  }
}

function openSourcePreparation() {
  sourceLibraryTab.value = "discovery";
  activeModule.value = "library";
}

async function handleLogin() {
  loading.value = true;
  try {
    const result = await api.login(loginForm);
    localStorage.setItem("sales_intel_token", result.token);
    authToken.value = result.token;
    currentUser.value = result.user;
    authenticated.value = true;
    activeModule.value = "overview";
    await loadWorkspace();
    if (currentUser.value?.forcePasswordChange) {
      settingsOpen.value = true;
      message.warning("请先修改初始密码，再使用业务功能");
      return;
    }
    message.success("登录成功");
  } catch (error) {
    message.error(error instanceof Error ? error.message : "登录失败");
  } finally {
    loading.value = false;
  }
}

async function logout() {
  try {
    await api.logout();
  } catch {
    // Local logout should still clear stale tokens.
  }
  localStorage.removeItem("sales_intel_token");
  authToken.value = "";
  authenticated.value = false;
  currentUser.value = null;
  message.success("已退出登录");
}

async function loadWorkspace() {
  loading.value = true;
  try {
    const me = await api.me();
    currentUser.value = me;

    const results = await Promise.allSettled([
      api.dashboard(),
      api.getPersonalSettings(),
      api.getAiSettings(),
      api.getSkills(),
      api.getLeadDictionaries(),
      api.getProductDictionaries(),
      api.listUsers(),
      api.listInquiries(),
      api.listProducts(),
      api.listSources(),
      api.listPendingPricing(),
      api.listQuoteRecords(),
      api.listOutreachRecords(),
      api.listAuditLogs(),
      api.getAiInvocations(),
      api.getQuoteRule(),
      api.listFollowUps(),
      api.listSourceDiscoveryJobs(),
      api.getSourceSearchDiagnostics(),
    ]);

    assignIfFulfilled(results[0], (value) => (dashboard.value = value as DashboardSummary));
    assignIfFulfilled(results[1], (value) => (personalSettings.value = value as PersonalSettings));
    assignIfFulfilled(results[2], (value) => (aiSettings.value = value as AiSettings));
    assignIfFulfilled(results[3], (value) => (skills.value = value as AiSkill[]));
    assignIfFulfilled(results[4], (value) => (leadDictionaries.value = value as LeadProfileDictionaries));
    assignIfFulfilled(results[5], (value) => (productDictionaries.value = value as ProductDictionaries));
    assignIfFulfilled(results[6], (value) => (users.value = value as User[]));
    assignIfFulfilled(results[7], (value) => {
      inquiries.value = value as Inquiry[];
      selectedInquiry.value = inquiries.value[0] ?? null;
    });
    assignIfFulfilled(results[8], (value) => (products.value = value as Product[]));
    assignIfFulfilled(results[9], (value) => (sources.value = value as SourceLibrary));
    assignIfFulfilled(results[10], (value) => (pendingPricing.value = value as PendingPricingItem[]));
    assignIfFulfilled(results[11], (value) => (quoteRecords.value = value as QuoteRecord[]));
    assignIfFulfilled(results[12], (value) => (outreachRecords.value = value as OutreachRecord[]));
    assignIfFulfilled(results[13], (value) => (auditLogs.value = value as AuditLog[]));
    assignIfFulfilled(results[14], (value) => (aiInvocations.value = value as AiInvocation[]));
    assignIfFulfilled(results[15], (value) => (quoteRule.value = value as QuoteRule));
    assignIfFulfilled(results[16], (value) => (allFollowUps.value = value as LeadFollowUp[]));
    assignIfFulfilled(results[17], (value) => (sourceDiscoveryJobs.value = value as SourceDiscoveryJob[]));
    assignIfFulfilled(results[18], (value) => (sourceSearchDiagnostics.value = value as SourceSearchDiagnostics));

    const failed = results.filter((result) => result.status === "rejected").length;
    if (failed > 0) {
      message.warning(`${failed} 个辅助模块加载失败，核心工作台已进入`);
    }
  } catch (error) {
    if (authToken.value) {
      localStorage.removeItem("sales_intel_token");
      authToken.value = "";
      authenticated.value = false;
      currentUser.value = null;
      message.error(error instanceof Error ? error.message : "加载失败，请重新登录");
    }
  } finally {
    loading.value = false;
  }
}

function assignIfFulfilled<T>(result: PromiseSettledResult<T>, assign: (value: T) => void) {
  if (result.status === "fulfilled") {
    assign(result.value);
  }
}

function dictionaryOptions(terms: LeadProfileTerm[]) {
  return terms
    .filter((term) => !looksCorruptedText(term.labelZh))
    .map((term) => ({
      value: term.labelZh,
      label: `${term.labelZh}${term.aliasesEn.length ? ` · ${term.aliasesEn.join(" / ")}` : ""}${term.alignmentStatus === "needs_review" ? " · 待复核" : ""}`,
    }));
}

function productDictionaryOptions(terms: ProductTerm[]) {
  return terms
    .filter((term) => !looksCorruptedText(term.labelZh))
    .map((term) => ({
      value: term.labelZh,
      label: `${term.labelZh}${term.aliasesEn.length ? ` · ${term.aliasesEn.slice(0, 3).join(" / ")}` : ""} · 正式源 ${term.formalSourceCount}`,
    }));
}

function industryProductTerms() {
  const terms = productDictionaries.value?.productTerms ?? [];
  const industryKeywords = ["行业", "系统集成", "分销", "ICT", "信息通信", "企业IT"];
  const matched = terms.filter((term) => industryKeywords.some((keyword) => term.labelZh.includes(keyword)));
  if (matched.length > 0) {
    return matched;
  }
  return fallbackProductTerms(["信息通信行业", "企业IT/系统集成", "高科技产品分销"]);
}

function concreteProductTerms() {
  const terms = productDictionaries.value?.productTerms ?? [];
  const industryLabels = new Set(industryProductTerms().map((term) => term.labelZh));
  const concrete = terms.filter((term) => !industryLabels.has(term.labelZh));
  if (concrete.length > 0) {
    return concrete;
  }
  return fallbackProductTerms(["交换机/路由器", "电脑/笔记本", "手机/移动终端", "服务器/存储", "光模块/线缆"]);
}

function fallbackProductTerms(labels: string[]): ProductTerm[] {
  return labels.map((label, index) => ({
    id: `fallback-${index}-${label}`,
    labelZh: label,
    aliasesEn: [],
    normalizedTerms: [],
    recommendedSourceTypes: [],
    defaultBuyerRoles: [],
    defaultProjectScenarios: [],
    defaultExcludedTerms: [],
    alignmentStatus: "needs_review",
    builtin: true,
    usageCount: 0,
    candidateSourceCount: 0,
    formalSourceCount: 0,
    acceptedLeadCount: 0,
  }));
}

function normalizedTags(values: string[]) {
  return Array.from(new Set(values.map((value) => value.trim()).filter((value) => value && !looksCorruptedText(value))));
}

function looksCorruptedText(value?: string) {
  if (!value) return false;
  return /\?{2,}|�|è|é|鐧|閿|鍥|璇|绯|涓/.test(value);
}

function normalizeCountryValue(value: string) {
  const cleaned = value.trim();
  return countryAliasMap.get(cleaned.toLowerCase()) ?? cleaned;
}

function normalizeSingleTag(values: string[], fallback: string) {
  const normalized = normalizedTags(values).map(normalizeCountryValue);
  return normalized.length ? [normalized[normalized.length - 1]] : [fallback];
}

function normalizeSingleLeadRegion() {
  leadRegionTags.value = normalizeSingleTag(leadRegionTags.value, leadProfile.region || "Global");
  leadProfile.region = leadRegionTags.value[0];
  sourceDiscoveryCountryTags.value = [leadProfile.region];
}

function normalizeSingleSourceDiscoveryCountry() {
  sourceDiscoveryCountryTags.value = normalizeSingleTag(sourceDiscoveryCountryTags.value, sourceDiscoveryForm.country || "Global");
  sourceDiscoveryForm.country = sourceDiscoveryCountryTags.value[0];
}

function normalizeSingleInquiryCountry() {
  newInquiryCountryTags.value = normalizeSingleTag(newInquiryCountryTags.value, newInquiry.country || "Global");
  newInquiry.country = newInquiryCountryTags.value[0];
}

function syncLeadProductDescription() {
  normalizeSingleLeadRegion();
  selectedIndustryTerms.value = normalizedTags(selectedIndustryTerms.value);
  selectedProductTerms.value = normalizedTags(selectedProductTerms.value);
  const merged = normalizedTags([...selectedIndustryTerms.value, ...selectedProductTerms.value]);
  if (merged.length > 0) {
    leadProfile.productDescription = merged.join("、");
  }
}

function syncSourceDiscoveryProductProfile() {
  normalizeSingleSourceDiscoveryCountry();
  sourceDiscoveryIndustryTerms.value = normalizedTags(sourceDiscoveryIndustryTerms.value);
  sourceDiscoveryProductTerms.value = normalizedTags(sourceDiscoveryProductTerms.value);
  const merged = normalizedTags([...sourceDiscoveryIndustryTerms.value, ...sourceDiscoveryProductTerms.value]);
  if (merged.length > 0) {
    sourceDiscoveryForm.productProfileZh = merged.join("、");
  }
}

function syncSourceDiscoveryFromLeadProfile() {
  normalizeSingleLeadRegion();
  sourceDiscoveryForm.country = leadProfile.region;
  sourceDiscoveryCountryTags.value = [leadProfile.region];
  sourceDiscoveryForm.productProfileZh = leadProfile.productDescription;
  sourceDiscoveryForm.buyerRolesZh = normalizedTags(leadProfile.buyerRoles);
  sourceDiscoveryForm.projectScenariosZh = normalizedTags(leadProfile.scenarios);
  sourceDiscoveryForm.excludeTermsZh = normalizedTags(leadProfile.excludedTerms);
  sourceDiscoveryIndustryTerms.value = normalizedTags(
    selectedIndustryTerms.value.length ? selectedIndustryTerms.value : ["信息通信行业"],
  );
  sourceDiscoveryProductTerms.value = normalizedTags(selectedProductTerms.value.length ? selectedProductTerms.value : [leadProfile.productDescription]);
}

async function learnSelectedProductTerms() {
  const known = new Set((productDictionaries.value?.productTerms ?? []).map((term) => term.labelZh));
  const terms = normalizedTags([
    ...selectedIndustryTerms.value,
    ...selectedProductTerms.value,
    ...sourceDiscoveryIndustryTerms.value,
    ...sourceDiscoveryProductTerms.value,
  ]);
  const newTerms = terms.filter((term) => !known.has(term));
  if (newTerms.length === 0) return;
  await Promise.all(newTerms.map((labelZh) => api.saveProductTerm({ labelZh })));
  productDictionaries.value = await api.getProductDictionaries();
}

async function reloadProductDictionaries() {
  productDictionaries.value = await api.getProductDictionaries();
  message.success("产品/行业词典已刷新");
}

async function savePersonalSettings() {
  if (!personalSettings.value) return;
  personalSettings.value = await api.savePersonalSettings(personalSettings.value);
  await refreshRecords();
  message.success("个人设置已保存");
}

async function saveAiSettings() {
  if (!aiSettings.value) return;
  aiSettings.value = await api.saveAiSettings(aiSettings.value);
  await refreshRecords();
  message.success("AI 设置已保存，API Key 已脱敏返回");
}

async function changePassword() {
  await api.changePassword(passwordForm);
  passwordForm.oldPassword = "";
  passwordForm.newPassword = "";
  currentUser.value = await api.me();
  settingsOpen.value = false;
  message.success("密码已修改");
}

async function saveProfile() {
  syncLeadProductDescription();
  await learnSelectedProductTerms();
  await api.saveProfile(leadProfile);
  leadDictionaries.value = await api.getLeadDictionaries();
  productDictionaries.value = await api.getProductDictionaries();
  message.success("产品画像已保存");
}

async function prepareSourcesFromLeadProfile() {
  loading.value = true;
  try {
    syncLeadProductDescription();
    syncSourceDiscoveryFromLeadProfile();
    await learnSelectedProductTerms();
    const job = await api.createSourceDiscoveryJob({
      country: leadProfile.region,
      productProfileZh: leadProfile.productDescription,
      buyerRolesZh: leadProfile.buyerRoles.filter(Boolean),
      projectScenariosZh: leadProfile.scenarios.filter(Boolean),
      excludeTermsZh: leadProfile.excludedTerms.filter(Boolean),
    });
    sourceDiscoveryJobs.value = await api.listSourceDiscoveryJobs();
    sources.value = await api.listSources();
    productDictionaries.value = await api.getProductDictionaries();
    activeModule.value = "library";
    sourceLibraryTab.value = "discovery";
    if (job.searchProvider === "disabled") {
      message.warning(`已生成 ${job.discoveryQueries.length} 条搜索计划，但未配置搜索 API，暂不能自动扩展真实候选 URL`);
    } else {
      message.success(`已按画像准备候选源 ${job.candidateCount} 个，请先验证/晋升后再获客`);
    }
  } finally {
    loading.value = false;
  }
}

async function runDiscovery() {
  loading.value = true;
  try {
    syncLeadProductDescription();
    syncSourceDiscoveryFromLeadProfile();
    await learnSelectedProductTerms();
    if (!hasEvidenceReadySource.value) {
      const job = await api.createSourceDiscoveryJob({
        country: leadProfile.region,
        productProfileZh: leadProfile.productDescription,
        buyerRolesZh: leadProfile.buyerRoles.filter(Boolean),
        projectScenariosZh: leadProfile.scenarios.filter(Boolean),
        excludeTermsZh: leadProfile.excludedTerms.filter(Boolean),
      });
      sourceDiscoveryJobs.value = await api.listSourceDiscoveryJobs();
      sources.value = await api.listSources();
      if (job.searchProvider === "disabled") {
        message.warning("当前没有已抓取证据的正式源，且搜索 API 未配置；本次会返回 0 线索，请先配置搜索 API 或让实施人员导入真实公开源。");
      } else {
        message.info("当前没有已抓取证据的正式源，系统已先准备候选源；本次如返回 0，请先验证/晋升源后重跑。");
      }
    }
    await api.saveProfile(leadProfile);
    const run = await api.startDiscovery({ ...leadProfile, searchDepth: 2 });
    discovery.value = await api.getDiscoveryRun(run.runId);
    if (discovery.value.leads[0]) {
      await selectLead(discovery.value.leads[0]);
    } else {
      selectedLead.value = null;
      leadFollowUps.value = [];
    }
    leadDictionaries.value = await api.getLeadDictionaries();
    productDictionaries.value = await api.getProductDictionaries();
    sources.value = await api.listSources();
    await refreshDashboard();
    message.success("自动获客已完成，并已生成动态源计划");
  } finally {
    loading.value = false;
  }
}

async function refreshActionableSources() {
  if (actionableSources.value.length === 0) {
    activeModule.value = "library";
    message.warning("当前没有可刷新真实源，请先在源目录审核或新增非占位源");
    return;
  }
  loading.value = true;
  try {
    const targets = actionableSources.value.slice(0, 3);
    const results = await Promise.allSettled(targets.map((source) => api.refreshSource(source.id)));
    sources.value = await api.listSources();
    await refreshRecords();
    const fetched = results.filter(
      (result) => result.status === "fulfilled" && result.value.status === "fetched",
    ).length;
    message.success(`已刷新 ${targets.length} 个真实源，新增证据源 ${fetched} 个；请重新运行自动获客`);
  } finally {
    loading.value = false;
  }
}

async function selectLead(lead: Lead) {
  selectedLead.value = lead;
  leadFollowUps.value = await api.listLeadFollowUps(lead.id);
  leadFollowUpForm.status = lead.status || "已联系";
  leadFollowUpForm.content = "";
}

async function convertLead(leadId: string) {
  const result = await api.convertLead(leadId);
  if (discovery.value) {
    discovery.value.leads = discovery.value.leads.map((lead) => (lead.id === leadId ? { ...lead, status: "已转询盘" } : lead));
  }
  inquiries.value = await api.listInquiries();
  selectedInquiry.value = inquiries.value.find((item) => item.id === result.inquiryId) ?? inquiries.value[0] ?? null;
  pendingPricing.value = await api.listPendingPricing();
  activeModule.value = "quote";
  message.success("线索已转入询盘");
}

async function updateLeadStatus(leadId: string, status: string) {
  const updated = await api.updateLeadStatus(leadId, status);
  if (discovery.value) {
    discovery.value.leads = discovery.value.leads.map((lead) => (lead.id === leadId ? updated : lead));
  }
  if (selectedLead.value?.id === leadId) {
    selectedLead.value = updated;
  }
  await refreshRecords();
  message.success(`线索状态已更新：${status}`);
}

async function saveLeadFollowUp() {
  if (!selectedLead.value) return;
  const saved = await api.saveLeadFollowUp(selectedLead.value.id, {
    channel: leadFollowUpForm.channel,
    status: leadFollowUpForm.status,
    content: leadFollowUpForm.content || "人工跟进记录",
    nextFollowUpAt: leadFollowUpForm.nextFollowUpAt || undefined,
  });
  leadFollowUps.value = await api.listLeadFollowUps(selectedLead.value.id);
  allFollowUps.value = await api.listFollowUps();
  if (discovery.value) {
    discovery.value.leads = discovery.value.leads.map((lead) =>
      lead.id === selectedLead.value?.id ? { ...lead, status: saved.status } : lead,
    );
  }
  selectedLead.value = selectedLead.value ? { ...selectedLead.value, status: saved.status } : null;
  leadFollowUpForm.content = "";
  await refreshDashboard();
  message.success("跟进记录已保存");
}

async function saveLeadFeedback(feedbackType: string) {
  if (!selectedLead.value) return;
  await api.saveLeadFeedback(selectedLead.value.id, feedbackType);
  await updateLeadStatus(selectedLead.value.id, feedbackType === "目标客户" ? "有效" : feedbackType === "不是目标客户" ? "无效" : "待复核");
  message.success(`反馈已保存：${feedbackType}`);
}

async function exportLeads() {
  if (!discovery.value) return;
  const file = await api.exportDiscoveryRun(discovery.value.runId);
  await refreshRecords();
  message.success(`线索/过滤报告已导出：${file.downloadUrl}`);
}

async function saveOutreachDraft() {
  if (!selectedLead.value) return;
  const evidenceSummary = selectedLead.value.evidence
    .map((item) => `${item.label}: ${item.text}`)
    .join("\n")
    .slice(0, 1200);
  const draft = await api.runAiSkill("outreach_draft", {
    relatedId: selectedLead.value.id,
    company: selectedLead.value.companyName,
    product: selectedLead.value.summary,
    evidenceSummary,
    channel: "email_or_whatsapp",
  });
  await api.saveOutreach({
    leadId: selectedLead.value.id,
    contact: selectedLead.value.contacts[0] ?? "unknown",
    draftContent: draft.result.message,
  });
  await refreshRecords();
  message.success("开发信草稿已保存");
}

async function selectInquiry(inquiry: Inquiry) {
  selectedInquiry.value = inquiry;
  await generateAiQuote();
}

async function matchProducts(inquiry: Inquiry) {
  selectedInquiry.value = await api.matchProducts(inquiry.id);
  inquiries.value = await api.listInquiries();
  pendingPricing.value = await api.listPendingPricing();
  message.success("产品匹配完成，未匹配项已进入待询价队列");
}

async function createInquiry() {
  normalizeSingleInquiryCountry();
  const inquiry = await api.createInquiry(newInquiry);
  inquiries.value = await api.listInquiries();
  selectedInquiry.value = inquiry;
  inquiryOpen.value = false;
  activeModule.value = "quote";
  await generateAiQuote();
  message.success("询盘已创建");
}

async function importInquiryExcel(file: File) {
  normalizeSingleInquiryCountry();
  try {
    const inquiry = await api.importInquiry(file, newInquiry);
    inquiries.value = await api.listInquiries();
    selectedInquiry.value = inquiry;
    inquiryOpen.value = false;
    activeModule.value = "quote";
    await generateAiQuote();
    message.success("Excel 询盘已导入，并已进入报价工作台");
  } catch (error) {
    showBusinessError(error, "Excel 询盘导入失败");
  }
  return false;
}

async function generateAiQuote() {
  if (!selectedInquiry.value) return;
  selectedInquiry.value = await api.matchProducts(selectedInquiry.value.id);
  quoteSuggestion.value = await api.generateAiQuote(selectedInquiry.value.id);
  quoteText.value = (await api.generateQuoteText(selectedInquiry.value.id)).text;
  pendingPricing.value = await api.listPendingPricing();
  aiInvocations.value = await api.getAiInvocations();
  message.success("AI 辅助报价已生成");
}

async function saveQuoteRule() {
  if (!quoteRule.value) return;
  quoteRule.value = await api.saveQuoteRule(quoteRule.value);
  if (selectedInquiry.value) {
    quoteSuggestion.value = await api.generateAiQuote(selectedInquiry.value.id);
  }
  await refreshRecords();
  message.success("报价规则已保存，新报价建议会按规则重算");
}

function openPendingPricing(item: PendingPricingItem) {
  selectedPendingPricing.value = item;
  pendingPricingForm.costUsd = item.costUsd ?? 0;
  pendingPricingForm.currency = item.currency || "USD";
  pendingPricingForm.supplier = item.supplier || "";
  pendingPricingForm.validUntil = item.validUntil ? item.validUntil.slice(0, 10) : "";
  pendingPricingForm.note = item.note || "";
  pendingPricingForm.updateProductCatalog = true;
  pendingPricingOpen.value = true;
}

async function resolvePendingPricing() {
  if (!selectedPendingPricing.value) return;
  await api.resolvePendingPricing(selectedPendingPricing.value.id, { ...pendingPricingForm });
  pendingPricing.value = await api.listPendingPricing();
  products.value = await api.listProducts();
  if (selectedInquiry.value) {
    selectedInquiry.value = await api.matchProducts(selectedInquiry.value.id);
    quoteSuggestion.value = await api.generateAiQuote(selectedInquiry.value.id);
    quoteText.value = (await api.generateQuoteText(selectedInquiry.value.id)).text;
  }
  pendingPricingOpen.value = false;
  await refreshRecords();
  message.success("补价已保存，可继续生成报价");
}

async function generateQuoteText(inquiryId: string) {
  quoteText.value = (await api.generateQuoteText(inquiryId)).text;
  activeModule.value = "quote";
  message.success("报价文本已生成");
}

async function exportQuote() {
  if (!selectedInquiry.value) return;
  try {
    const file = await api.exportQuote(selectedInquiry.value.id);
    await refreshRecords();
    message.success(`Excel 报价单已生成：${file.downloadUrl}`);
  } catch (error) {
    showBusinessError(error, "报价单导出失败");
  }
}

async function saveQuote() {
  if (!selectedInquiry.value) return;
  try {
    const record = await api.saveQuote(selectedInquiry.value.id);
    await refreshRecords();
    message.success(`报价记录已保存：${record.recordId}`);
  } catch (error) {
    showBusinessError(error, "报价记录保存失败");
  }
}

async function importCatalog(file: File) {
  const result = await api.importProducts(file);
  lastCatalogImport.value = result;
  products.value = await api.listProducts();
  await refreshRecords();
  message.success(`产品库导入完成：${result.imported} 行，更新 ${result.updated} 行`);
  return false;
}

function resetSourceForm() {
  Object.assign(sourceForm, {
    name: "",
    sourceType: "company_directory",
    url: "",
    countries: ["Global"],
    productTags: ["export product"],
    buyerRoles: ["buyer"],
    scenarios: ["procurement"],
    refreshCycle: "weekly",
    refreshTimezone: "UTC",
    qualityScore: 70,
  });
}

function openCreateSource() {
  sourceEditingId.value = "";
  resetSourceForm();
  sourceEditorOpen.value = true;
}

function openEditSource(source: SourceItem) {
  sourceEditingId.value = source.id;
  Object.assign(sourceForm, {
    name: source.name,
    sourceType: source.sourceType,
    url: source.url,
    countries: [...source.countries],
    productTags: [...source.productTags],
    buyerRoles: [...source.buyerRoles],
    scenarios: [...source.scenarios],
    refreshCycle: source.refreshCycle || "weekly",
    refreshTimezone: source.refreshTimezone || "UTC",
    qualityScore: source.qualityScore || 70,
  });
  sourceEditorOpen.value = true;
}

function sourcePayload(): SourceUpsertRequest {
  return {
    name: sourceForm.name.trim(),
    sourceType: sourceForm.sourceType,
    url: sourceForm.url.trim(),
    countries: sourceForm.countries.filter(Boolean),
    productTags: sourceForm.productTags.filter(Boolean),
    buyerRoles: sourceForm.buyerRoles.filter(Boolean),
    scenarios: sourceForm.scenarios.filter(Boolean),
    refreshCycle: sourceForm.refreshCycle,
    refreshTimezone: sourceForm.refreshTimezone,
    qualityScore: sourceForm.qualityScore,
  };
}

async function saveSource() {
  const payload = sourcePayload();
  if (!payload.name || !payload.url) {
    message.warning("请先填写源名称和公开 URL");
    return;
  }
  sourceSaving.value = true;
  try {
    if (sourceEditingId.value) {
      await api.updateSource(sourceEditingId.value, payload);
      message.success("公开源已更新");
    } else {
      await api.createSource(payload);
      message.success("公开源已新增");
    }
    sources.value = await api.listSources();
    sourceEditorOpen.value = false;
    await refreshRecords();
  } finally {
    sourceSaving.value = false;
  }
}

async function disableSource(source: SourceItem) {
  if (!window.confirm(`确认禁用源「${source.name}」吗？禁用后不会再进入获客计划，但历史记录会保留。`)) {
    return;
  }
  await api.disableSource(source.id);
  sources.value = await api.listSources();
  if (selectedSource.value?.id === source.id) {
    selectedSource.value = sources.value.formal.find((item) => item.id === source.id) ?? selectedSource.value;
    await loadSourceEvidence(source.id);
  }
  await refreshRecords();
  message.success("公开源已禁用，不会再进入后续获客计划");
}

async function refreshSource(sourceId: string) {
  try {
    const result = await api.refreshSource(sourceId);
    sources.value = await api.listSources();
    if (sourceDetailOpen.value && selectedSource.value?.id === sourceId) {
      await loadSourceEvidence(sourceId);
    }
    await refreshRecords();
    const suffix = result.errorMessage ? `：${result.errorMessage}` : `，证据页 ${result.evidencePages}`;
    message.success(`源刷新 ${result.status}${suffix}`);
  } catch (error) {
    showBusinessError(error, "源刷新失败");
  }
}

async function openSourceEvidence(source: SourceItem) {
  selectedSource.value = source;
  sourceDetailOpen.value = true;
  await loadSourceEvidence(source.id);
}

async function loadSourceEvidence(sourceId: string) {
  const [jobs, pages, health, profiles] = await Promise.all([
    api.listSourceFetchJobs(sourceId),
    api.listSourceEvidencePages(sourceId),
    api.getSourceHealth(sourceId),
    api.listSourceParseProfiles(sourceId),
  ]);
  sourceFetchJobs.value = jobs;
  sourceEvidencePages.value = pages;
  sourceHealth.value = health;
  sourceParseProfiles.value = profiles;
  sourceParsePreview.value = null;
  const activeProfile = profiles.find((profile) => profile.status === "enabled") ?? profiles[0];
  if (activeProfile) {
    Object.assign(sourceParseForm, {
      name: activeProfile.name,
      sourceType: activeProfile.sourceType,
      listItemSelector: activeProfile.listItemSelector,
      companyNameSelector: activeProfile.companyNameSelector,
      websiteSelector: activeProfile.websiteSelector,
      excerptSelector: activeProfile.excerptSelector,
      contactRegex: activeProfile.contactRegex,
      paginationSelector: activeProfile.paginationSelector,
      detailLinkSelector: activeProfile.detailLinkSelector,
      minExpectedItems: activeProfile.minExpectedItems,
    });
  }
}

async function runSourceDiscoveryJob() {
  loading.value = true;
  try {
    syncSourceDiscoveryProductProfile();
    await learnSelectedProductTerms();
    const job = await api.createSourceDiscoveryJob({
      country: sourceDiscoveryForm.country.trim(),
      productProfileZh: sourceDiscoveryForm.productProfileZh.trim(),
      buyerRolesZh: sourceDiscoveryForm.buyerRolesZh.filter(Boolean),
      projectScenariosZh: sourceDiscoveryForm.projectScenariosZh.filter(Boolean),
      excludeTermsZh: sourceDiscoveryForm.excludeTermsZh.filter(Boolean),
    });
    sourceDiscoveryJobs.value = await api.listSourceDiscoveryJobs();
    sources.value = await api.listSources();
    productDictionaries.value = await api.getProductDictionaries();
    if (job.searchProvider === "disabled") {
      message.warning(`源发现完成：搜索 API 未配置，只生成搜索计划，新增候选源 ${job.candidateCount} 个`);
    } else {
      message.success(`源发现完成：新增候选源 ${job.candidateCount} 个`);
    }
  } finally {
    loading.value = false;
  }
}

async function saveSourceParseProfile() {
  if (!selectedSource.value) return;
  const profile = await api.saveSourceParseProfile(selectedSource.value.id, {
    ...sourceParseForm,
    minExpectedItems: Math.max(1, sourceParseForm.minExpectedItems || 1),
  });
  sourceParseProfiles.value = await api.listSourceParseProfiles(selectedSource.value.id);
  sourceParsePreview.value = null;
  message.success(`解析规则已保存：${profile.name}`);
}

async function previewSourceParse() {
  if (!selectedSource.value) return;
  sourceParsePreview.value = await api.previewSourceParse(selectedSource.value.id);
  sourceParseProfiles.value = await api.listSourceParseProfiles(selectedSource.value.id);
  const count = sourceParsePreview.value.extractedCount;
  if (sourceParsePreview.value.status === "parsed") {
    message.success(`解析预览成功：提取 ${count} 条证据`);
  } else {
    message.warning(sourceParsePreview.value.message);
  }
}

async function validateSource(source: SourceItem) {
  sourceValidatingId.value = source.id;
  try {
    const result = await api.validateSource(source.id);
    sources.value = await api.listSources();
    if (sourceDetailOpen.value && selectedSource.value?.id === source.id) {
      selectedSource.value = findSourceById(source.id) ?? selectedSource.value;
      await loadSourceEvidence(source.id);
    }
    const statusText = result.promotable ? "可晋升正式源" : "暂不可晋升";
    message.info(`源验证 ${result.status}：${statusText}，评分 ${result.score}，证据 ${result.evidenceCount}。${result.message}`);
  } catch (error) {
    showBusinessError(error, "源验证失败");
  } finally {
    sourceValidatingId.value = "";
  }
}

async function promoteSource(sourceId: string) {
  try {
    await api.promoteSource(sourceId);
    sources.value = await api.listSources();
    await refreshRecords();
    message.success("候选源已晋升为正式源");
  } catch (error) {
    showBusinessError(error, "候选源晋升失败");
  }
}

async function runSkill(skillCode: string) {
  const result = await api.runAiSkill(skillCode, { relatedId: selectedInquiry.value?.id ?? selectedLead.value?.id ?? "workspace" });
  aiInvocations.value = await api.getAiInvocations();
  message.success(result.result.message);
}

async function generateSalesReport() {
  salesReport.value = await api.generateSalesReport();
  aiInvocations.value = await api.getAiInvocations();
  message.success("销售报表已生成");
}

async function createUser() {
  const created = await api.createUser(newUser);
  users.value = await api.listUsers();
  message.success(`用户已创建：${created.username}`);
}

async function disableUser(userId: string) {
  await api.disableUser(userId);
  users.value = await api.listUsers();
  await refreshRecords();
  message.success("用户已禁用");
}

async function resetPassword(userId: string) {
  await api.resetPassword(userId, "temporary-123");
  users.value = await api.listUsers();
  await refreshRecords();
  message.success("密码已重置为 temporary-123，用户下次登录必须修改");
}

async function refreshDashboard() {
  dashboard.value = await api.dashboard();
}

async function refreshRecords() {
  const [quoteRecordList, followUpList, outreachList, auditList, invocationList, summary] = await Promise.all([
    api.listQuoteRecords(),
    api.listFollowUps(),
    api.listOutreachRecords(),
    api.listAuditLogs(),
    api.getAiInvocations(),
    api.dashboard(),
  ]);
  quoteRecords.value = quoteRecordList;
  allFollowUps.value = followUpList;
  outreachRecords.value = outreachList;
  auditLogs.value = auditList;
  aiInvocations.value = invocationList;
  dashboard.value = summary;
}

function discoveryAlertType(dataMode: string) {
  return dataMode === "LIVE_PUBLIC_EVIDENCE" ? "success" : "warning";
}

function discoveryAlertMessage(dataMode: string) {
  if (dataMode === "LIVE_PUBLIC_EVIDENCE") {
    return "当前获客结果来自真实公开证据页";
  }
  if (dataMode === "REAL_EVIDENCE_REQUIRED") {
    const readiness = discovery.value?.sourceReadiness;
    if (readiness?.stage === "ONLY_SEARCH_PLAN") return "当前只有搜索计划，还没有真实客户源";
    if (readiness?.stage === "SOURCE_NOT_FETCHED") return "源已准备，但还没有抓到公司/项目证据页";
    if (readiness?.stage === "EVIDENCE_FILTERED") return "已抓到证据页，但未通过客户质量门槛";
    if (readiness?.stage === "NO_SOURCE") return "当前画像还没有匹配到公开源";
    return "缺少可用真实证据，本次不返回客户";
  }
  return "当前获客结果需要人工复核";
}

function sourceReadinessStageLabel(stage: string) {
  const labels: Record<string, string> = {
    READY_WITH_LEADS: "已具备可复核真实线索",
    NO_SOURCE: "还没有匹配源",
    ONLY_SEARCH_PLAN: "只有搜索计划，尚未形成源",
    SOURCE_NOT_FETCHED: "源未沉淀证据页",
    EVIDENCE_FILTERED: "证据被质量门槛过滤",
    NEEDS_REVIEW: "需要人工复核源状态",
  };
  return labels[stage] ?? "源准备状态未知";
}

function sourceReadinessColor(stage: string) {
  if (stage === "READY_WITH_LEADS") return "green";
  if (stage === "EVIDENCE_FILTERED") return "orange";
  if (stage === "ONLY_SEARCH_PLAN" || stage === "NO_SOURCE") return "red";
  return "blue";
}

function isPlaceholderPlan(item: SourcePlanItem) {
  const allSources = [...(sources.value?.formal ?? []), ...(sources.value?.candidates ?? [])];
  return item.dataMode === "PLACEHOLDER_SOURCE" || allSources.some((source) => source.id === item.sourceId && source.dataMode === "PLACEHOLDER_SOURCE");
}

function sourceStatusColor(status: string) {
  if (status === "healthy") return "green";
  if (status === "skipped" || status === "failed") return "red";
  if (status === "testing") return "orange";
  return "default";
}

function dataModeColor(dataMode: string) {
  if (dataMode === "LIVE_PUBLIC_SOURCE") return "green";
  if (dataMode === "PLACEHOLDER_SOURCE") return "red";
  if (dataMode === "UNVERIFIED_SOURCE") return "orange";
  return "default";
}

function validationStatusColor(status: string) {
  if (status === "passed") return "green";
  if (status === "failed") return "red";
  if (status === "running") return "blue";
  return "orange";
}

function sourceValidationSummary(source: SourceItem) {
  if (!source.validationStatus || source.validationStatus === "unvalidated") {
    return "未验证，不能晋升正式源";
  }
  const parts = [
    source.validationStatus,
    `${source.validationScore ?? 0}分`,
    `证据 ${source.validationEvidenceCount ?? 0}`,
  ];
  if (source.validationFailureCategory) {
    parts.push(source.validationFailureCategory);
  }
  if (source.validationMessage) {
    parts.push(source.validationMessage);
  }
  return parts.join(" · ");
}

function canPromoteSource(source: SourceItem) {
  return (
    source.candidate &&
    source.validationStatus === "passed" &&
    (source.validationScore ?? 0) >= 70 &&
    (source.validationEvidenceCount ?? 0) >= 1
  );
}

function findSourceById(sourceId: string) {
  return [...(sources.value?.formal ?? []), ...(sources.value?.candidates ?? [])].find((source) => source.id === sourceId);
}

function countryOptionLabel(item: { value: string; label: string }) {
  return (item.label.split("/")[0] ?? item.label ?? item.value).trim();
}

function countryLabel(country: string) {
  const label = countryLabelMap.get(country);
  return label ? countryOptionLabel({ value: country, label }) : country ?? "未知地区";
}

function showBusinessError(error: unknown, prefix: string) {
  const detail = error instanceof Error ? error.message : "请检查数据是否完整";
  message.warning(`${prefix}：${detail}`);
}

function sourceTypeLabel(sourceType: string) {
  const labels: Record<string, string> = {
    exhibition: "展会/展商目录",
    partner_locator: "厂商伙伴定位器",
    tender: "公开采购/招投标",
    association: "行业协会目录",
    company_directory: "公司目录",
    country_catalog: "国家/地区目录",
    search_plan: "搜索候选计划",
    search_plan_tender: "采购搜索计划",
    search_plan_association: "协会搜索计划",
    search_plan_exhibition: "展会搜索计划",
    search_plan_directory: "目录搜索计划",
    auto_discovered: "自动发现候选源",
    marketplace: "B2B平台/市场目录",
  };
  return labels[sourceType] ?? sourceType ?? "公开网页源";
}

onMounted(async () => {
  if (localStorage.getItem("sales_intel_token")) {
    await loadWorkspace();
  }
});
</script>
