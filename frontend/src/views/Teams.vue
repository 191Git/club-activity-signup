<template>
  <div class="page">
    <div class="list-head">
      <div>
        <h2 class="title">组队招募</h2>
        <p class="text-muted">点击队伍查看成员、私信队友；加入队伍会自动报名该活动</p>
      </div>
      <div class="head-actions">
        <el-button type="primary" @click="openCreate">发布招募</el-button>
        <el-button @click="router.push('/activities')">去活动广场</el-button>
      </div>
    </div>

    <section v-for="group in teamGroups" :key="group.key" class="team-group">
      <div v-if="group.title" class="group-head">
        <h3>{{ group.title }}</h3>
        <span class="group-count">{{ group.items.length }}</span>
      </div>
      <div v-loading="loading" class="team-grid">
        <article v-for="item in group.items" :key="item.id" class="team-card" @click="openDetail(item.id)">
          <div class="team-top">
            <el-tag size="small" :type="item.status === 'OPEN' ? 'success' : 'info'">{{ item.statusLabel }}</el-tag>
            <span class="team-count">{{ item.memberCount }} / {{ item.neededCount }} 人</span>
          </div>
          <h3 class="team-title">{{ item.title }}</h3>
          <p class="team-activity">🎪 {{ item.activityTitle }}</p>
          <p v-if="item.contact" class="team-contact">📞 {{ item.contact }}</p>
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
      <p v-if="!loading && group.items.length === 0" class="text-muted empty-tip">
        {{ group.title ? '暂无队伍' : '暂无组队招募' }}
      </p>
    </section>

    <el-dialog v-model="createVisible" title="发布招募" width="560px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="96px">
        <el-form-item label="活动" prop="activityId">
          <el-select v-model="createForm.activityId" placeholder="请选择活动" style="width: 100%" :loading="activitiesLoading">
            <el-option v-for="act in activities" :key="act.id" :label="act.title" :value="act.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="招募标题" prop="title">
          <el-input v-model="createForm.title" maxlength="60" show-word-limit placeholder="如：竞赛小队找两名队友" />
        </el-form-item>
        <el-form-item label="招募说明" prop="description">
          <el-input v-model="createForm.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="需要人数" prop="neededCount">
          <el-input-number v-model="createForm.neededCount" :min="2" :max="50" />
          <span class="text-muted small">含队长共需人数</span>
        </el-form-item>
        <el-form-item label="联系方式" prop="contact">
          <el-input v-model="createForm.contact" maxlength="100" placeholder="选填，如 QQ / 微信" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">发布</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" :title="detail?.title || '队伍详情'" width="580px" destroy-on-close>
      <div v-if="detail" class="detail-body">
        <p class="detail-activity">活动：{{ detail.activityTitle }}</p>
        <p class="detail-contact">联系方式：{{ detail.contact || '队长未填写' }}</p>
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
            <span v-if="isStaff" class="member-real">
              <span v-if="member.realName">{{ member.realName }}</span>
              <span v-if="member.studentNo">学号 {{ member.studentNo }}</span>
              <span v-if="member.phone">手机 {{ member.phone }}</span>
            </span>
          </span>
          <el-tooltip :disabled="!member.self" content="不能给自己发私信" placement="top">
            <span>
              <el-button size="small" :disabled="member.self" @click="dmMember(member)">私信</el-button>
            </span>
          </el-tooltip>
        </div>

        <div class="detail-foot">
          <template v-if="detail.mine">
            <el-button type="danger" plain :loading="removing" @click="onDeleteMine">删除队伍</el-button>
          </template>
          <template v-else-if="isSelfMember">
            <el-button type="warning" plain :loading="leaving" @click="onLeave">退出队伍</el-button>
          </template>
          <template v-if="detail.status !== 'OPEN'">
            <el-button disabled>该队伍{{ detail.statusLabel }}</el-button>
          </template>
          <template v-else-if="!userStore.isLoggedIn">
            <el-button type="primary" @click="goLogin">登录后加入</el-button>
          </template>
          <template v-else-if="!isSelfMember">
            <el-button type="primary" :loading="joining" @click="doJoin">加入队伍（自动报名活动）</el-button>
          </template>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createTeam, deleteMyTeam, deleteTeam, fetchTeamDetail, fetchTeams, joinTeam, leaveTeam } from '../api/team'
import { fetchActivities } from '../api/activity'
import { useUserStore } from '../stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const teams = ref([])
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref(null)
const joining = ref(false)
const leaving = ref(false)
const removing = ref(false)
const createVisible = ref(false)
const creating = ref(false)
const activitiesLoading = ref(false)
const activities = ref([])
const createFormRef = ref()
const createForm = reactive({ activityId: null, title: '', description: '', neededCount: 2, contact: '' })
const createRules = {
  activityId: [{ required: true, message: '请选择活动', trigger: 'change' }],
  title: [{ required: true, message: '请填写招募标题', trigger: 'blur' }],
  neededCount: [{ required: true, message: '请填写需要人数', trigger: 'blur' }]
}

const canModerate = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const isStaff = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))

// 登录后按归属分三组；游客只显示一组「全部招募」
const teamGroups = computed(() => {
  if (!userStore.isLoggedIn) {
    return [{ key: 'all', title: '', items: teams.value }]
  }
  return [
    { key: 'mine', title: '我发起的', items: teams.value.filter((item) => item.mine) },
    { key: 'joined', title: '我参与的', items: teams.value.filter((item) => !item.mine && item.joined) },
    { key: 'other', title: '其他招募', items: teams.value.filter((item) => !item.mine && !item.joined) }
  ]
})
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

async function loadActivities() {
  activitiesLoading.value = true
  try {
    const res = await fetchActivities({ page: 0, size: 50 })
    activities.value = (res.data.content || []).filter((item) => ['NOT_STARTED', 'ONGOING'].includes(item.status))
  } catch (e) {
    activities.value = []
  } finally {
    activitiesLoading.value = false
  }
}

async function openCreate() {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  createForm.activityId = null
  createForm.title = ''
  createForm.description = ''
  createForm.neededCount = 2
  createForm.contact = ''
  createVisible.value = true
  await loadActivities()
  const preId = Number(route.query.activityId)
  if (preId && activities.value.some((item) => item.id === preId)) {
    createForm.activityId = preId
  }
}

async function submitCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) return
  creating.value = true
  try {
    await createTeam({
      activityId: createForm.activityId,
      title: createForm.title.trim(),
      description: createForm.description.trim() || null,
      neededCount: createForm.neededCount,
      contact: createForm.contact.trim() || null
    })
    ElMessage.success('招募已发布')
    createVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    creating.value = false
  }
}

async function onLeave() {
  if (!detail.value) return
  try {
    await ElMessageBox.confirm(`确定退出「${detail.value.title}」吗？退出后可重新加入。`, '退出确认', {
      type: 'warning',
      confirmButtonText: '退出队伍',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  leaving.value = true
  try {
    await leaveTeam(detail.value.id)
    ElMessage.success('已退出队伍')
    detailVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    leaving.value = false
  }
}

async function onDeleteMine() {
  if (!detail.value) return
  try {
    await ElMessageBox.confirm(`确定删除「${detail.value.title}」吗？删除后队伍与成员记录不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除队伍',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  removing.value = true
  try {
    await deleteMyTeam(detail.value.id)
    ElMessage.success('已删除队伍')
    detailVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    removing.value = false
  }
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: '/teams' } })
}

onMounted(async () => {
  await load()
  if (route.query.create === '1') {
    await openCreate()
  }
})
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

.head-actions {
  display: flex;
  gap: 10px;
}

.small {
  font-size: 12px;
  color: #55677c;
  margin-left: 8px;
}

.team-group {
  margin-bottom: 26px;
}

.group-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.group-head h3 {
  margin: 0;
  font-size: 18px;
  color: #10243a;
}

.group-count {
  font-size: 12.5px;
  color: #55677c;
  padding: 1px 10px;
  border-radius: 999px;
  background: #eef3f8;
}

.empty-tip {
  font-size: 13px;
  padding: 6px 2px 0;
}

.team-contact {
  margin: 0;
  font-size: 12.5px;
  color: #55677c;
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

.detail-contact {
  margin: 0;
  color: #55677c;
  font-size: 13px;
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

.member-real {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-left: 6px;
  font-size: 12px;
  color: #8a97a8;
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
