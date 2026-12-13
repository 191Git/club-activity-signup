<template>
  <div class="page">
    <div class="list-head">
      <div>
        <h2 class="title">活动广场</h2>
        <p class="text-muted">按关键词与分类筛选，点击标题查看详情并报名</p>
      </div>
      <div class="filters">
        <el-input
          v-model="keyword"
          placeholder="搜索活动 / 主办方 / 地点"
          clearable
          style="width: 240px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="category" placeholder="全部分类" clearable style="width: 150px" @change="handleSearch">
          <el-option v-for="item in categories" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
      </div>
    </div>

    <div v-loading="loading" class="grid">
      <el-card
        v-for="item in activities"
        :key="item.id"
        class="activity-card"
        shadow="hover"
        @click="goDetail(item.id)"
      >
        <div class="card-top">
          <el-tag size="small" effect="plain">{{ item.categoryLabel }}</el-tag>
          <div class="card-right">
            <span class="heat" :class="'heat-' + item.heatLevel" :title="'热度：' + item.heatLevel">🔥</span>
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
      </el-card>
    </div>

    <el-empty v-if="!loading && activities.length === 0" description="没有找到符合条件的活动" />

    <div class="pager" v-if="total > 0">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :page-size="pageSize"
        :current-page="page"
        :total="total"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchActivities } from '../api/activity'

const router = useRouter()
const route = useRoute()
const initialKeyword = typeof route.query.keyword === 'string' ? route.query.keyword : ''

const categories = [
  { value: 'LECTURE', label: '学术讲座' },
  { value: 'ARTS', label: '文体艺术' },
  { value: 'SPORTS', label: '体育竞技' },
  { value: 'VOLUNTEER', label: '志愿服务' },
  { value: 'CONTEST', label: '竞赛比拼' },
  { value: 'RECRUIT', label: '社团纳新' },
  { value: 'OTHER', label: '其他' }
]

const activities = ref([])
const keyword = ref(initialKeyword)
const category = ref('')
const page = ref(1)
const pageSize = ref(6)
const total = ref(0)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await fetchActivities({
      page: page.value - 1,
      size: pageSize.value,
      keyword: keyword.value || undefined,
      category: category.value || undefined
    })
    activities.value = res.data.content
    total.value = res.data.totalElements
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  load()
}

function handlePageChange(next) {
  page.value = next
  load()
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

onMounted(load)
</script>

<style scoped>
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 18px;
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

.activity-card {
  cursor: pointer;
  border-radius: 12px;
}

.activity-card :deep(.el-card__body) {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  height: 100%;
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-right {
  display: flex;
  align-items: center;
  gap: 6px;
}

.heat {
  font-size: 16px;
  line-height: 1;
}

.heat-hot {
  font-size: 20px;
  filter: drop-shadow(0 1px 3px rgba(217, 45, 32, 0.5));
}

.heat-warm {
  color: #d9480f;
}

.heat-cool {
  color: #e46a55;
  opacity: 0.85;
}

.card-title {
  margin: 2px 0 0;
  font-size: 16px;
  color: #10243a;
  line-height: 1.4;
}

.meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 12.5px;
  color: #55677c;
}

.desc {
  margin: 0;
  font-size: 13px;
  color: #55677c;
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
  color: #55677c;
  border-top: 1px dashed #dce3ec;
  padding-top: 8px;
}

.seats.full {
  color: #b42318;
}

.pager {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}
</style>
