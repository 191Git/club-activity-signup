<template>
  <div class="page">
    <div class="list-head">
      <div>
        <h2 class="title">组队招募</h2>
        <p class="text-muted">点击队伍查看成员、私信队友；加入队伍会自动报名该活动</p>
      </div>
      <el-button @click="router.push('/activities')">去活动广场</el-button>
    </div>

    <div v-loading="loading" class="team-grid">
      <article v-for="item in teams" :key="item.id" class="team-card" @click="openDetail(item.id)">
        <div class="team-top">
          <el-tag size="small" :type="item.status === 'OPEN' ? 'success' : 'info'">{{ item.statusLabel }}</el-tag>
          <span class="team-count">{{ item.memberCount }} / {{ item.neededCount }} 人</span>
        </div>
        <h3 class="team-title">{{ item.title }}</h3>
        <p class="team-activity">🎪 {{ item.activityTitle }}</p>
        <p class="team-desc">{{ item.description || '队长暂未填写招募说明。' }}</p>
        <div class="team-foot">
          <span>还差 {{ item.remaining }} 人</span>
          <span class="team-actions">
            <el-tooltip v-if="canModerate" content="解散该队伍并通知队员" placement="top">
              <el-button size="small" type="danger" plain @click.stop="onDelete(item)">删除队伍</el-button>
            </el-tooltip>
            <span class="detail-link">查看队伍 →</span>
          </span>
        </div>
      </article>
    </div>

    <el-empty v-if="!loading && teams.length === 0" description="暂无组队招募" />

    <el-dialog v-model="detailVisible" :title="detail?.title || '队伍详情'" width="580px" destroy-on-close>
      <div v-if="detail" class="detail-body">
        <p class="detail-activity">活动：{{ detail.activityTitle }}</p>
        <p class="detail-desc">{{ detail.description || '队长暂未填写招募说明。' }}</p>
        <div class="detail-progress">
          <el-tag size="small" :type="detail.status === 'OPEN' ? 'success' : 'info'">{{ detail.statusLabel }}</el-tag>
          <span>已加入 {{ detail.memberCount }} / {{ detail.neededCount }} 人，还差 {{ detail.remaining }} 人</span>
        </div>

        <h4 class="member-title">队伍成员</h4>
        <div v-if="detail.members.length === 0" class="text-muted">暂无成员</div>
        <div v-for="member in detail.members" :key="member.peerRef" class="member-row">
          <span class="member-name">
            {{ member.nickname }}
            <el-tag v-if="member.captain" size="small" type="warning">队长</el-tag>
          </span>
          <el-tooltip :disabled="!member.self" content="不能给自己发私信" placement="top">
            <span>
              <el-button size="small" :disabled="member.self" @click="dmMember(member)">私信</el-button>
            </span>
          </el-tooltip>
        </div>

        <div class="detail-foot">
          <template v-if="detail.status !== 'OPEN'">
            <el-button disabled>该队伍已{{ detail.statusLabel }}</el-button>
          </template>
          <template v-else-if="!userStore.isLoggedIn">
            <el-button type="primary" @click="goLogin">登录后加入</el-button>
          </template>
          <template v-else-if="isSelfMember">
            <el-button disabled>你已在该队伍中</el-button>
          </template>
          <template v-else>
            <el-button type="primary" :loading="joining" @click="doJoin">加入队伍（自动报名活动）</el-button>
          </template>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteTeam, fetchTeamDetail, fetchTeams, joinTeam } from '../api/team'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const teams = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref(null)
const joining = ref(false)

const canModerate = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const isSelfMember = computed(() => (detail.value?.members || []).some((m) => m.self))

async function load() {
  loading.value = true
  try {
    const res = await fetchTeams({ page: 0, size: 100 })
    teams.value = res.data || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function openDetail(id) {
  try {
    const res = await fetchTeamDetail(id)
    detail.value = res.data
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function doJoin() {
  if (!detail.value) return
  joining.value = true
  try {
    const res = await joinTeam(detail.value.id)
    ElMessage.success(res.data.message + '（当前报名 ' + res.data.registrationCount + ' 人）')
    detail.value = res.data.team
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    joining.value = false
  }
}

async function onDelete(item) {
  try {
    await ElMessageBox.confirm(
      `确定解散「${item.title}」吗？队员会收到系统私信，请重新组队。`,
      '解散队伍',
      { type: 'warning', confirmButtonText: '解散', cancelButtonText: '取消' }
    )
    await deleteTeam(item.id)
    ElMessage.success('已解散队伍并通知队员')
    if (detail.value && detail.value.id === item.id) detailVisible.value = false
    await load()
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error(e.message)
  }
}

function dmMember(member) {
  router.push({ path: '/messages', query: { peer: member.peerRef, nickname: member.nickname } })
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: '/teams' } })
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
  gap: 8px;
  align-items: center;
  font-size: 12.5px;
  color: #55677c;
}

.team-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-link {
  color: #2f5878;
}

.detail-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-activity {
  margin: 0;
  color: #2f5878;
  font-size: 13.5px;
}

.detail-desc {
  margin: 0;
  color: #55677c;
  font-size: 13.5px;
  line-height: 1.6;
}

.detail-progress {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #44546a;
}

.member-title {
  margin: 10px 0 2px;
  font-size: 14px;
  color: #10243a;
}

.member-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed #e6ebf2;
}

.member-name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #10243a;
  font-size: 14px;
}

.detail-foot {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
