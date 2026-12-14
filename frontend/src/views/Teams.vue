<template>
  <div class="page">
    <div class="list-head">
      <div>
        <h2 class="title">组队招募</h2>
        <p class="text-muted">找到志同道合的队友，一起参加活动</p>
      </div>
      <el-button @click="router.push('/activities')">去活动广场</el-button>
    </div>

    <div v-loading="loading" class="team-grid">
      <article v-for="item in teams" :key="item.id" class="team-card" @click="goActivity(item)">
        <div class="team-top">
          <el-tag size="small" :type="item.status === 'OPEN' ? 'success' : 'info'">{{ item.statusLabel }}</el-tag>
          <span class="team-count">{{ item.memberCount }} / {{ item.neededCount }} 人</span>
        </div>
        <h3 class="team-title">{{ item.title }}</h3>
        <p class="team-activity">🎪 {{ item.activityTitle }}</p>
        <p class="team-desc">{{ item.description || '队长暂未填写招募说明。' }}</p>
        <div class="team-foot">
          <span>还差 {{ item.remaining }} 人</span>
          <span>查看活动 →</span>
        </div>
      </article>
    </div>

    <el-empty v-if="!loading && teams.length === 0" description="暂无组队招募" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchActivities, fetchActivityTeams } from '../api/activity'

const router = useRouter()
const teams = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await fetchActivities({ page: 0, size: 50 })
    const activities = res.data.content || []
    const all = []
    for (const activity of activities) {
      try {
        const teamsRes = await fetchActivityTeams(activity.id)
        for (const team of teamsRes.data || []) {
          all.push({ ...team, activityId: activity.id, activityTitle: activity.title })
        }
      } catch (e) {
        // 单个活动加载失败不影响其他活动
      }
    }
    teams.value = all
  } finally {
    loading.value = false
  }
}

function goActivity(item) {
  router.push(`/activities/${item.activityId}`)
}

onMounted(load)
</script>

<style scoped>
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.title {
  margin: 0 0 4px;
  color: #10243a;
}

.team-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  min-height: 120px;
}

@media (max-width: 1080px) {
  .team-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .team-grid {
    grid-template-columns: 1fr;
  }
}

.team-card {
  background: #fff;
  border: 1px solid #e6ebf2;
  border-radius: 14px;
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 8px;
  transition: transform 0.16s ease, box-shadow 0.16s ease;
}

.team-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 26px rgba(18, 58, 94, 0.12);
}

.team-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.team-count {
  font-size: 12.5px;
  color: #55677c;
}

.team-title {
  margin: 4px 0 0;
  font-size: 17px;
  color: #10243a;
}

.team-activity {
  margin: 0;
  font-size: 13px;
  color: #2f5878;
}

.team-desc {
  margin: 0;
  font-size: 13px;
  color: #55677c;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.team-foot {
  margin-top: auto;
  padding-top: 10px;
  border-top: 1px dashed #e6ebf2;
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: #55677c;
}
</style>
