<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

type RangeKey = '7d' | '30d' | '90d'

type QuickAction = {
  title: string
  desc: string
  tag: string
}

const STORAGE_THEME_KEY = 'dashboard-theme'
const STORAGE_FAV_KEY = 'dashboard-fav-actions'

const now = ref(new Date())
let nowTimer: number | undefined

const userName = computed(() => {
  return (
    localStorage.getItem('nickname') ||
    localStorage.getItem('username') ||
    '管理员'
  )
})

const greeting = computed(() => {
  const h = now.value.getHours()
  if (h < 6) return '夜深了，注意休息'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const nowText = computed(() => {
  const y = now.value.getFullYear()
  const m = String(now.value.getMonth() + 1).padStart(2, '0')
  const d = String(now.value.getDate()).padStart(2, '0')
  const hh = String(now.value.getHours()).padStart(2, '0')
  const mm = String(now.value.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${d} ${hh}:${mm}`
})

const theme = ref<'light' | 'dark'>('light')

const selectedRange = ref<RangeKey>('7d')

const trendByRange: Record<RangeKey, number[]> = {
  '7d': [42, 56, 48, 72, 80, 66, 91],
  '30d': [28, 33, 40, 38, 44, 52, 57, 54, 60, 68],
  '90d': [18, 22, 25, 31, 35, 40, 46, 49, 55, 62, 70, 78]
}

const trendPoints = computed(() => trendByRange[selectedRange.value])

const personalFocusByRange: Record<RangeKey, { title: string; progress: number; detail: string }[]> = {
  '7d': [
    { title: '高危工单处理', progress: 78, detail: '今日剩余 3 项，预计 17:30 前完成' },
    { title: '权限复核推进', progress: 62, detail: '已完成 18/29 个角色的最小权限检查' },
    { title: '接口异常治理', progress: 46, detail: 'TOP10 中已修复 4 个高频错误接口' }
  ],
  '30d': [
    { title: '账号治理专项', progress: 69, detail: '本月累计清理异常账号 126 个' },
    { title: '审批效率优化', progress: 57, detail: '平均审批时长下降 14%' },
    { title: '系统巡检覆盖', progress: 73, detail: '核心系统巡检覆盖率提升至 96%' }
  ],
  '90d': [
    { title: '统一身份治理', progress: 64, detail: '三个月累计完成 4 次关键策略迭代' },
    { title: '风险闭环执行', progress: 71, detail: '闭环处理率从 82% 提升至 93%' },
    { title: '数据质量提升', progress: 53, detail: '基础字段完整率提升到 98.2%' }
  ]
}

const personalFocus = computed(() => personalFocusByRange[selectedRange.value])

const maxTrend = computed(() => Math.max(...trendPoints.value, 1))
const linePoints = computed(() => {
  const points = trendPoints.value
  return points
    .map((v, i) => {
      const x = i * (320 / (points.length - 1 || 1))
      const y = 140 - (v / maxTrend.value) * 120
      return `${x},${y}`
    })
    .join(' ')
})

const quickActions = ref<QuickAction[]>([
  { title: '新增用户', desc: '创建后台账户并分配角色', tag: '用户' },
  { title: '审核工单', desc: '快速处理待审批流程', tag: '审批' },
  { title: '发布公告', desc: '向全员推送系统通知', tag: '通知' },
  { title: '导出报表', desc: '下载近 30 天业务数据', tag: '报表' }
])

const favoriteActions = ref<string[]>([])

const metricCards = computed(() => {
  const base = {
    '7d': { online: 1286, ticket: 73, successRate: 99.82, risk: 6 },
    '30d': { online: 2410, ticket: 96, successRate: 99.76, risk: 11 },
    '90d': { online: 3892, ticket: 132, successRate: 99.68, risk: 19 }
  }[selectedRange.value]

  return [
    { label: '在线用户', value: base.online.toLocaleString(), trend: '+9.2%', tone: 'up' },
    { label: '待处理工单', value: String(base.ticket), trend: '+3.1%', tone: 'down' },
    { label: '接口成功率', value: `${base.successRate.toFixed(2)}%`, trend: '稳定', tone: 'up' },
    { label: '风险事件', value: String(base.risk), trend: '需重点关注', tone: 'down' }
  ]
})

const showBrief = ref(false)
const briefText = ref('')
const briefLoading = ref(false)

const rangeLabel = computed(() => {
  if (selectedRange.value === '7d') return '近 7 天'
  if (selectedRange.value === '30d') return '近 30 天'
  return '近 90 天'
})

const openBrief = async () => {
  briefLoading.value = true
  showBrief.value = true
  await new Promise((resolve) => setTimeout(resolve, 350))

  const metrics = metricCards.value
  briefText.value = `【AI运营简报｜${rangeLabel.value}】\n\n` +
    `1) 在线用户 ${metrics[0].value}，趋势 ${metrics[0].trend}。\n` +
    `2) 待处理工单 ${metrics[1].value}，建议优先处理高风险单据。\n` +
    `3) 接口成功率 ${metrics[2].value}，核心链路稳定。\n` +
    `4) 风险事件 ${metrics[3].value}，建议开启高敏操作二次校验。\n` +
    `5) 本时段建议动作：\n` +
    `   - 完成角色最小权限复核；\n` +
    `   - 对异常 TOP 接口做专项治理；\n` +
    `   - 在高峰期前进行认证服务弹性扩容。`

  briefLoading.value = false
}

const closeBrief = () => {
  showBrief.value = false
}

const toggleTheme = () => {
  theme.value = theme.value === 'light' ? 'dark' : 'light'
  localStorage.setItem(STORAGE_THEME_KEY, theme.value)
}

const toggleFavorite = (title: string) => {
  const set = new Set(favoriteActions.value)
  if (set.has(title)) set.delete(title)
  else set.add(title)
  favoriteActions.value = Array.from(set)
  localStorage.setItem(STORAGE_FAV_KEY, JSON.stringify(favoriteActions.value))
}

const isFavorite = (title: string) => favoriteActions.value.includes(title)

onMounted(() => {
  const savedTheme = localStorage.getItem(STORAGE_THEME_KEY)
  if (savedTheme === 'dark' || savedTheme === 'light') {
    theme.value = savedTheme
  }

  try {
    const savedFav = JSON.parse(localStorage.getItem(STORAGE_FAV_KEY) || '[]')
    if (Array.isArray(savedFav)) {
      favoriteActions.value = savedFav.filter((x) => typeof x === 'string')
    }
  } catch {
    favoriteActions.value = []
  }

  nowTimer = window.setInterval(() => {
    now.value = new Date()
  }, 60_000)
})

onBeforeUnmount(() => {
  window.clearInterval(nowTimer)
})
</script>

<template>
  <section class="dashboard" :data-theme="theme">
    <header class="dashboard-header glass-card">
      <div>
        <p class="eyebrow">{{ greeting }}，{{ userName }}</p>
        <h2>运营仪表盘</h2>
        <p class="sub">当前时间 {{ nowText }} · 监控系统关键指标，帮助管理员快速决策。</p>
      </div>
      <div class="header-actions">
        <div class="segmented">
          <button :class="['seg-btn', selectedRange === '7d' && 'active']" @click="selectedRange = '7d'">7天</button>
          <button :class="['seg-btn', selectedRange === '30d' && 'active']" @click="selectedRange = '30d'">30天</button>
          <button :class="['seg-btn', selectedRange === '90d' && 'active']" @click="selectedRange = '90d'">90天</button>
        </div>
        <button class="ghost-btn" @click="toggleTheme">{{ theme === 'light' ? '深色模式' : '浅色模式' }}</button>
        <button class="primary-btn" @click="openBrief">生成今日简报</button>
      </div>
    </header>

    <section class="stats-grid">
      <article v-for="card in metricCards" :key="card.label" class="stat-card glass-card">
        <p class="stat-label">{{ card.label }}</p>
        <p class="stat-value">{{ card.value }}</p>
        <span :class="[card.tone === 'up' ? 'up' : 'down']">{{ card.trend }}</span>
      </article>
    </section>

    <section class="charts-grid">
      <article class="panel glass-card">
        <div class="panel-title">
          <h3>访问趋势（折线图）</h3>
          <span>{{ rangeLabel }}</span>
        </div>
        <svg viewBox="0 0 320 160" class="line-chart" role="img" aria-label="访问趋势折线图">
          <line x1="0" y1="140" x2="320" y2="140" class="axis" />
          <line x1="0" y1="20" x2="0" y2="140" class="axis" />
          <polyline :points="linePoints" class="line" />
          <g v-for="(point, i) in trendPoints" :key="i">
            <circle
              :cx="i * (320 / (trendPoints.length - 1 || 1))"
              :cy="140 - (point / maxTrend) * 120"
              r="4"
              class="dot"
            />
          </g>
        </svg>
      </article>

      <article class="panel glass-card">
        <div class="panel-title">
          <h3>模块资源占比（饼图）</h3>
          <span>实时占比</span>
        </div>
        <div class="pie-wrap">
          <div class="pie"></div>
          <ul class="legend">
            <li><span class="lg blue"></span> 认证中心 35%</li>
            <li><span class="lg green"></span> 订单系统 25%</li>
            <li><span class="lg orange"></span> 日志分析 20%</li>
            <li><span class="lg purple"></span> 其他模块 20%</li>
          </ul>
        </div>
      </article>

      <article class="panel wide glass-card">
        <div class="panel-title">
          <h3>我的重点关注</h3>
          <span>{{ rangeLabel }}</span>
        </div>
        <div class="focus-grid">
          <article v-for="item in personalFocus" :key="item.title" class="focus-item">
            <div class="focus-head">
              <strong>{{ item.title }}</strong>
              <span>{{ item.progress }}%</span>
            </div>
            <div class="focus-progress">
              <i :style="{ width: `${item.progress}%` }"></i>
            </div>
            <p>{{ item.detail }}</p>
          </article>
        </div>
      </article>
    </section>

    <section class="panel actions glass-card">
      <div class="panel-title">
        <h3>管理员快捷操作</h3>
        <span>点击星标可收藏</span>
      </div>
      <div class="action-grid">
        <button v-for="item in quickActions" :key="item.title" class="action-btn">
          <div class="action-head">
            <strong>{{ item.title }}</strong>
            <span class="tag">{{ item.tag }}</span>
          </div>
          <small>{{ item.desc }}</small>
          <span class="fav" @click.stop="toggleFavorite(item.title)">{{ isFavorite(item.title) ? '★ 已收藏' : '☆ 收藏' }}</span>
        </button>
      </div>
    </section>

    <section v-if="showBrief" class="brief-mask" @click.self="closeBrief">
      <article class="brief-card">
        <header>
          <h3>今日智能简报</h3>
          <button @click="closeBrief">×</button>
        </header>
        <div class="brief-body">
          <p v-if="briefLoading">正在生成简报...</p>
          <pre v-else>{{ briefText }}</pre>
        </div>
      </article>
    </section>
  </section>
</template>

<style scoped>
.dashboard {
  --bg: linear-gradient(140deg, #edf4ff 0%, #f7f8fc 52%, #eefaf8 100%);
  --card-bg: rgba(255, 255, 255, 0.78);
  --text: #0f172a;
  --text-sub: #64748b;
  --border: rgba(148, 163, 184, 0.2);
  --line: #2563eb;
  background: var(--bg);
  padding: 18px;
  display: grid;
  gap: 16px;
  min-height: calc(100vh - 86px);
}

.dashboard[data-theme='dark'] {
  --bg: linear-gradient(150deg, #0b1220 0%, #10192a 50%, #12221e 100%);
  --card-bg: rgba(20, 30, 48, 0.68);
  --text: #e2e8f0;
  --text-sub: #93a4be;
  --border: rgba(148, 163, 184, 0.18);
  --line: #60a5fa;
}

.glass-card {
  background: var(--card-bg);
  border: 1px solid var(--border);
  backdrop-filter: blur(10px);
  border-radius: 14px;
  box-shadow: 0 14px 30px rgba(15, 23, 42, 0.08);
}

.dashboard-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 18px;
  gap: 14px;
}

.eyebrow { margin: 0; color: var(--text-sub); font-weight: 600; font-size: 13px; }
.dashboard-header h2 { margin: 6px 0 0; color: var(--text); }
.sub { margin: 8px 0 0; color: var(--text-sub); }

.header-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.segmented { display: flex; background: rgba(148, 163, 184, .15); border-radius: 10px; padding: 4px; }
.seg-btn { border: none; padding: 8px 12px; border-radius: 8px; background: transparent; color: var(--text-sub); cursor: pointer; }
.seg-btn.active { background: #2563eb; color: #fff; }

.primary-btn, .ghost-btn {
  border: none;
  border-radius: 10px;
  padding: 10px 14px;
  cursor: pointer;
}
.primary-btn { background: #2563eb; color: #fff; }
.ghost-btn { background: rgba(148, 163, 184, .18); color: var(--text); }

.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.stat-card { padding: 14px; }
.stat-label { margin: 0; color: var(--text-sub); font-size: 13px; }
.stat-value { margin: 10px 0; font-size: 28px; font-weight: 700; color: var(--text); }
.up, .down { font-size: 12px; font-weight: 600; }
.up { color: #10b981; }
.down { color: #ef4444; }

.charts-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.panel { padding: 14px; }
.panel-title { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.panel-title h3 { margin: 0; font-size: 16px; color: var(--text); }
.panel-title span { font-size: 12px; color: var(--text-sub); }
.wide { grid-column: 1 / -1; }

.line-chart { width: 100%; height: 220px; }
.axis { stroke: rgba(148, 163, 184, .45); stroke-width: 1; }
.line { fill: none; stroke: var(--line); stroke-width: 3; }
.dot { fill: #1d4ed8; }

.pie-wrap { display: flex; align-items: center; gap: 20px; }
.pie {
  width: 170px;
  height: 170px;
  border-radius: 50%;
  background: conic-gradient(#3b82f6 0 35%, #10b981 35% 60%, #f59e0b 60% 80%, #8b5cf6 80% 100%);
  box-shadow: inset 0 0 0 18px rgba(255, 255, 255, .15);
}
.legend { margin: 0; padding: 0; list-style: none; display: grid; gap: 8px; color: var(--text); font-size: 13px; }
.lg { display: inline-block; width: 10px; height: 10px; border-radius: 50%; margin-right: 8px; }
.blue { background: #3b82f6; }
.green { background: #10b981; }
.orange { background: #f59e0b; }
.purple { background: #8b5cf6; }

.bar-chart { height: 220px; display: grid; grid-template-columns: repeat(6, 1fr); align-items: end; gap: 14px; }
.bar-item { display: grid; justify-items: center; gap: 8px; }
.bar { width: 100%; max-width: 46px; border-radius: 8px 8px 0 0; background: linear-gradient(180deg, #60a5fa, #2563eb); box-shadow: 0 8px 18px rgba(37, 99, 235, .25); }
.bar-item span { color: var(--text-sub); font-size: 12px; }

.actions { padding-bottom: 18px; }
.action-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.action-btn {
  text-align: left;
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 12px;
  background: rgba(248, 250, 252, .6);
  cursor: pointer;
  display: grid;
  gap: 8px;
  transition: transform .18s ease, box-shadow .18s ease;
  overflow: hidden;
}
.action-btn:hover { transform: translateY(-2px); box-shadow: 0 10px 22px rgba(15, 23, 42, .1); }
.action-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.action-btn strong { font-size: 14px; color: var(--text); min-width: 0; }
.action-btn small {
  font-size: 12px;
  color: var(--text-sub);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.tag {
  flex-shrink: 0;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(37, 99, 235, .15);
  color: #1d4ed8;
}
.fav {
  font-size: 12px;
  color: #f59e0b;
  line-height: 1.2;
  display: inline-flex;
  align-items: center;
  max-width: 100%;
  white-space: nowrap;
}

.focus-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.focus-item {
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 12px;
  background: rgba(248, 250, 252, .5);
  display: grid;
  gap: 8px;
}
.focus-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}
.focus-head strong { color: var(--text); font-size: 14px; }
.focus-head span { color: #2563eb; font-size: 12px; font-weight: 700; }
.focus-progress {
  width: 100%;
  height: 8px;
  border-radius: 999px;
  background: rgba(148, 163, 184, .22);
  overflow: hidden;
}
.focus-progress i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #60a5fa, #2563eb);
}
.focus-item p {
  margin: 0;
  color: var(--text-sub);
  font-size: 12px;
  line-height: 1.6;
}

.brief-mask { position: fixed; inset: 0; background: rgba(15,23,42,.45); display: grid; place-items: center; z-index: 2000; }
.brief-card { width: min(760px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 20px 48px rgba(15,23,42,.3); overflow: hidden; }
.brief-card header { display: flex; justify-content: space-between; align-items: center; padding: 12px 14px; border-bottom: 1px solid #e5e7eb; }
.brief-card header h3 { margin: 0; }
.brief-card header button { border: none; background: transparent; font-size: 20px; cursor: pointer; }
.brief-body { padding: 14px; max-height: 70vh; overflow: auto; }
.brief-body pre { margin: 0; white-space: pre-wrap; line-height: 1.6; font-family: inherit; }

@media (max-width: 1200px) {
  .stats-grid, .action-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .focus-grid { grid-template-columns: 1fr; }
}

@media (max-width: 980px) {
  .dashboard-header { flex-direction: column; align-items: flex-start; }
  .charts-grid { grid-template-columns: 1fr; }
  .header-actions { width: 100%; }
  .action-grid { grid-template-columns: 1fr; }
}
</style>
