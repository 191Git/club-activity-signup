<template>
  <div class="page">
    <div class="list-head">
      <div>
        <h2 class="title">活动广场</h2>
        <p class="text-muted">按状态分区展示：即将开始 / 进行中 / 已结束；使用顶部搜索框与分类筛选</p>
      </div>
      <div class="filters">
        <el-tag v-if="keyword" closable @close="clearKeyword">搜索：{{ keyword }}</el-tag>
        <el-select v-model="category" placeholder="全部分类" clearable style="width: 160px" @change="loadAll">
          <el-option v-for="item in categories" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </div>
    </div>

    <section v-for="group in visibleGroups" :key="group.key" class="group">
      <div class="group-head">
        <h3>{{ group.title }}</h3>
        <span class="group-count">{{ group.items.length }} 场</span>
      </div>

      <div v-loading="group.loading" class="grid">
        <article
          v-for="item in group.items"
          :key="item.id"
          class="activity-card"
          @click="goDetail(item.id)"
        >
          <div class="card-body">
            <div class="card-top">
              <el-tag size="small" effect="plain">{{ item.categoryLabel }}</el-tag>
              <div class="card-tags">
                <span v-if="item.heatLevel === 'hot'" class="hot-badge">🔥 人气爆棚</span>
                <el-tag size="small" :type="statusType(item.status)">{{ item.statusLabel }}</el-tag>
              </div>
            </div>

            <h3 class="card-title">{{ item.title }}</h3>

            <div class="meta">
              <span>🏛 {{ item.organizer }}</span>
              <span>📍 {{ item.location }}</span>
              <span>🕒 {{ formatRange(item.startTime, item.endTime) }}</span>
            </div>

            <p class="desc">{{ item.descriptionExcerpt }}</p>

            <div class="card-foot">
              <span class="seats" :class="{ full: item.remainingSeats <= 0 }">
                {{ item.remainingSeats > 0 ? '剩余 ' + item.remainingSeats + ' 个名额' : '名额已满' }}
              </span>
              <span class="view-count">👁 {{ item.viewCount }}</span>
            </div>
          </div>
        </article>

        <el-empty
          v-if="!group.loading && group.items.length === 0"
          description="暂无活动"
          :image-size="60"
          class="empty"
        />
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchActivities } from '../api/activity'

const router = useRouter()
const route = useRoute()
const routeKeyword = () => (typeof route.query.keyword === 'string' ? route.query.keyword : '')

const categories = [
  { value: 'LECTURE', label: '学术讲座' },
  { value: 'ARTS', label: '文体艺术' },
  { value: 'SPORTS', label: '体育竞技' },
  { value: 'VOLUNTEER', label: '志愿服务' },
  { value: 'CONTEST', label: '竞赛比拼' },
  { value: 'RECRUIT', label: '社团纳新' },
  { value: 'OTHER', label: '其他' }
]

// 后端 /api/activities 支持 status 参数；分段后每段各取前 6 条
const groups = reactive([
  { key: 'NOT_STARTED', title: '即将开始', items: [], loading: false },
  { key: 'ONGOING', title: '进行中', items: [], loading: false },
  { key: 'FINISHED', title: '已结束', items: [], loading: false }
])

const keyword = ref(routeKeyword())
const category = ref('')
const loading = ref(false)

// 支持首页统计卡跳转 /activities?status=ONGOING，只显示对应分区
const visibleGroups = computed(() => {
  const status = typeof route.query.status === 'string' ? route.query.status : ''
  return status ? groups.filter((g) => g.key === status) : groups
})

async function loadGroup(group) {
  group.loading = true
  try {
    const res = await fetchActivities({
      page: 0,
      size: 6,
      status: group.key,
      keyword: keyword.value || undefined,
      category: category.value || undefined
    })
    group.items = res.data.content
  } catch (e) {
    group.items = []
    console.error('加载活动失败', group.key, e)
  } finally {
    group.loading = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.all(groups.map(loadGroup))
  } finally {
    loading.value = false
  }
}

function clearKeyword() {
  router.replace({ path: '/activities' })
}

function goDetail(id) {
  router.push(`/activities/${id}`)
}

function statusType(status) {
  switch (status) {
    case 'NOT_STARTED':
      return 'success'
    case 'ONGOING':
      return 'warning'
    case 'CANCELLED':
      return 'danger'
    default:
      return 'info'
  }
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatRange(start, end) {
  if (!start) return '-'
  const s = new Date(start)
  const e = end ? new Date(end) : null
  const head = `${pad(s.getMonth() + 1)}-${pad(s.getDate())} ${pad(s.getHours())}:${pad(s.getMinutes())}`
  if (!e) return head
  return `${head} ~ ${pad(e.getHours())}:${pad(e.getMinutes())}`
}

watch(() => route.query.keyword, (val) => {
  keyword.value = typeof val === 'string' ? val : ''
  loadAll()
})

onMounted(loadAll)
</script>

<style scoped>
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 22px;
  flex-wrap: wrap;
}

.title {
  margin: 0 0 4px;
  color: #10243a;
}

.filters {
  display: flex;
  gap: 10px;
  align-items: center;
}

.group {
  margin-bottom: 30px;
}

.group-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 14px;
  padding-left: 12px;
  border-left: 4px solid #e04a1f;
}

.group-head h3 {
  margin: 0;
  font-size: 19px;
  color: #10243a;
}

.group-count {
  font-size: 12.5px;
  color: #55677c;
}

.grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  min-height: 120px;
}

@media (max-width: 1080px) {
  .grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .grid {
    grid-template-columns: 1fr;
  }
}

/* 卡片：本地风景图 + 深色遮罩，文字浮在上层 */
.activity-card {
  position: relative;
  cursor: pointer;
  border-radius: 14px;
  overflow: hidden;
  min-height: 310px;
  color: #fff;
  box-shadow: 0 10px 24px rgba(18, 58, 94, 0.16);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.activity-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 16px 30px rgba(18, 58, 94, 0.24);
}

.activity-card::before {
  content: "";
  position: absolute;
  inset: 0;
  background: url('../assets/landscape.jpg') center / cover no-repeat;
  opacity: 0.5;
  transition: transform 0.5s ease;
}

.activity-card:hover::before {
  transform: scale(1.04);
}

.activity-card::after {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(8, 24, 40, 0.35) 0%, rgba(8, 24, 40, 0.78) 100%);
}

.card-body {
  position: relative;
  z-index: 1;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 9px;
  min-height: 310px;
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-tags {
  display: flex;
  align-items: center;
  gap: 6px;
}

.hot-badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(224, 74, 31, 0.9);
  color: #fff;
  white-space: nowrap;
}

.card-top :deep(.el-tag) {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.45);
  color: #fff;
}

.card-title {
  margin: 2px 0 0;
  font-size: 18px;
  line-height: 1.4;
  color: #fff;
  text-shadow: 0 1px 6px rgba(0, 0, 0, 0.35);
}

.meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.86);
}

.desc {
  margin: 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.82);
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-foot {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.9);
  border-top: 1px dashed rgba(255, 255, 255, 0.35);
  padding-top: 9px;
}

.seats.full {
  color: #ffb4a8;
}

.empty {
  grid-column: 1 / -1;
  background: #fff;
  border-radius: 14px;
  padding: 10px 0;
}
</style>
