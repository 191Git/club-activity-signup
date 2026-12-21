<template>
  <div class="detail">
    <div class="back-bar">
      <el-button link class="back-btn" @click="router.back()">← 返回</el-button>
      <span class="back-title">活动详情</span>
      <span class="back-spacer"></span>
    </div>

    <div v-loading="loading" class="detail-wrap">
      <template v-if="detail">
        <div class="detail-actions">
          <el-button v-if="userStore.isLoggedIn" plain @click="router.push('/messages')">我的私信</el-button>
        </div>

        <div class="hero" :style="heroStyle">
          <div class="hero-title-row">
            <h1 class="hero-title">{{ detail.title }}</h1>
            <el-tag size="small" class="status-tag" :type="statusType(detail.status)">{{ detail.statusLabel }}</el-tag>
          </div>
          <div class="hero-meta">
            <span>👁 {{ detail.viewCount }} 次浏览</span>
          </div>
        </div>

        <div class="top-grid">
          <el-card shadow="never" class="block">
            <h3 class="block-title">活动信息</h3>
            <div class="info-grid">
              <div><span class="label">活动地点</span><span>{{ detail.location }}</span></div>
              <div><span class="label">开始时间</span><span>{{ formatTime(detail.startTime) }}</span></div>
              <div><span class="label">结束时间</span><span>{{ formatTime(detail.endTime) }}</span></div>
              <div><span class="label">主办社团</span><span>{{ detail.organizer }}</span></div>
              <div><span class="label">报名名额</span><span>{{ detail.registeredCount }} / {{ detail.capacity }} 人</span></div>
              <div><span class="label">主办学院</span><span>{{ detail.college || '—' }}</span></div>
              <div><span class="label">活动负责人</span><span>{{ detail.leaders || '—' }}</span></div>
              <div v-if="!canSignup"><span class="label">审批状态</span><span>{{ detail.approvalStatusLabel }}</span></div>
            </div>
            <div v-if="detail.stampUrl" class="stamp-box">
              <span class="stamp-label">部门盖章</span>
              <el-image
                :src="detail.stampUrl"
                :preview-src-list="[detail.stampUrl]"
                :preview-teleported="true"
                fit="contain"
                class="stamp-img"
              >
                <template #error><span class="text-muted">盖章图片加载失败</span></template>
              </el-image>
            </div>
          </el-card>

          <el-card shadow="never" class="block">
            <h3 class="block-title">报名情况</h3>
            <div class="seats-big">
              <span class="seats-num">{{ detail.remainingSeats }}</span>
              <span class="text-muted">/ {{ detail.capacity }} 个名额</span>
            </div>
            <el-progress
              :percentage="percent"
              :status="detail.remainingSeats <= 0 ? 'exception' : undefined"
              :stroke-width="8"
            />
            <p class="text-muted small">已报名 {{ detail.registeredCount }} 人</p>

            <template v-if="myRegistration">
              <el-alert
                type="success"
                :closable="false"
                show-icon
                :title="'你已报名（' + (myRegistration.remark || '无备注') + '）'"
                class="alert"
              />
              <el-button type="danger" plain class="full-btn" :loading="submitting" @click="onCancel">
                取消报名
              </el-button>
            </template>

            <template v-else>
              <el-button
                v-if="isClosed"
                class="full-btn"
                disabled
              >{{ detail.status === 'FINISHED' ? '活动已结束' : '活动已取消' }}</el-button>
              <el-button
                v-else-if="detail.remainingSeats <= 0"
                class="full-btn"
                disabled
              >名额已满</el-button>
              <el-button
                v-else-if="!userStore.isLoggedIn"
                type="primary"
                class="full-btn"
                @click="goLogin"
              >登录后报名</el-button>
              <el-button
                v-else
                type="primary"
                class="full-btn"
                :loading="submitting"
                @click="onSignup"
              >立即报名</el-button>
            </template>

            <p class="text-muted small tip">报名成功后可在「我的报名」查看；活动开始前可取消。</p>
          </el-card>
        </div>

        <el-card shadow="never" class="block">
          <h3 class="block-title">活动简介</h3>
          <p v-if="detail.description" class="description">{{ detail.description }}</p>
          <p v-else class="text-muted">主办方暂未填写活动简介。</p>
        </el-card>

        <el-card shadow="never" class="block">
          <h3 class="block-title">活动掠影</h3>
          <div class="gallery">
            <div v-for="(img, i) in gallery" :key="i" class="gallery-item">
              <img :src="img.url" :alt="'活动图片 ' + (i + 1)" />
              <el-button
                v-if="canManageGallery && img.attachmentId != null"
                class="gallery-delete"
                type="danger"
                size="small"
                circle
                :loading="deletingAttachment === img.attachmentId"
                @click="onDeleteAttachment(img.attachmentId)"
              >×</el-button>
            </div>
          </div>
          <div v-if="userStore.isLoggedIn" class="gallery-actions">
            <input ref="fileInput" type="file" accept="image/png,image/jpeg" hidden @change="onUpload" />
            <el-button size="small" :loading="uploading" @click="fileInput?.click()">上传活动图片</el-button>
            <span class="text-muted small">仅支持 JPG / PNG，单张不超过 1MB</span>
          </div>
          <p class="text-muted small">
            {{ attachments.length > 0 ? '当前展示用户上传的活动图片' : '当前为本地示意图，上传后会自动替换' }}
          </p>
        </el-card>

        <el-card shadow="never" class="block">
          <div class="block-head">
            <h3 class="block-title">本活动的组队招募</h3>
            <el-tooltip v-if="myRegistration" content="已报名后可发布队伍招募" placement="top">
              <span><el-button type="primary" plain size="small" @click="goCreateTeam">发布招募</el-button></span>
            </el-tooltip>
          </div>
          <div v-if="teamsLoading" class="text-muted">加载中…</div>
          <div v-else-if="teams.length === 0" class="text-muted">暂无组队</div>
          <div v-else class="team-list">
            <div v-for="team in teams" :key="team.id" class="team-item clickable" @click="openTeamDetail(team.id)">
              <div class="team-top">
                <span class="team-title">{{ team.title }}</span>
                <el-tag size="small" effect="plain">{{ team.statusLabel }}</el-tag>
              </div>
              <p class="team-desc">{{ team.description || '队长暂未填写招募说明。' }}</p>
              <div class="team-meta">
                <span>已加入 {{ team.memberCount }} / {{ team.neededCount }} 人</span>
                <span>还差 {{ team.remaining }} 人</span>
                <span class="team-hint">点击查看 / 加入 →</span>
              </div>
            </div>
          </div>
        </el-card>

        <el-card shadow="never" class="block">
          <h3 class="block-title">讨论区</h3>
          <div v-if="comments.length === 0" class="text-muted empty-comment">还没有留言，来抢沙发～</div>
          <div v-else class="comment-list">
            <div v-for="comment in comments" :key="comment.id" class="comment-item">
              <div class="comment-top">
                <span class="comment-nick">{{ comment.nickname }}</span>
                <el-tag v-if="comment.staffLabel" size="small" type="success">{{ comment.staffLabel }}</el-tag>
                <span class="comment-time">{{ comment.createdAtText }}</span>
              </div>
              <p class="comment-content">{{ comment.content }}</p>
              <div class="comment-actions">
                <el-tooltip :content="comment.mine ? '不能给自己发私信' : '私信该用户'" placement="top">
                  <span>
                    <el-button link size="small" :disabled="comment.mine" @click="dmComment(comment)">私信</el-button>
                  </span>
                </el-tooltip>
                <el-tooltip content="举报该内容" placement="top">
                  <span>
                    <el-button link size="small" type="danger" @click="reportCommentAction(comment)">举报</el-button>
                  </span>
                </el-tooltip>
              </div>
            </div>
          </div>

          <div v-if="userStore.isLoggedIn" class="comment-form">
            <el-input
              v-model="commentText"
              type="textarea"
              :rows="2"
              maxlength="500"
              show-word-limit
              placeholder="友善发言，匿名展示"
            />
            <el-button type="primary" :loading="commentSending" @click="submitComment">发表留言</el-button>
          </div>
          <p v-else class="text-muted login-tip">登录后参与讨论</p>
        </el-card>

        <el-card shadow="never" class="block">
          <div class="block-head">
            <h3 class="block-title">活动评价</h3>
            <span class="eval-public-tip">所有评价对所有访问者可见</span>
          </div>
          <div v-if="evaluations.length === 0" class="text-muted empty-eval">暂无评价，快来发表第一条吧</div>
          <div v-else class="eval-list">
            <div v-for="item in evaluations" :key="item.id" class="eval-item">
              <div class="eval-top">
                <span class="eval-nick">{{ item.nickname }}</span>
                <el-rate :model-value="item.rating" disabled size="small" />
                <span class="eval-time">{{ formatEvalTime(item.createdAt) }}</span>
              </div>
              <p class="eval-content">{{ item.content }}</p>
            </div>
          </div>
          <div v-if="evalTotal > evalSize" class="eval-pager">
            <el-pagination
              background
              layout="prev, pager, next"
              :page-size="evalSize"
              :current-page="evalPage"
              :total="evalTotal"
              @current-change="onEvalPage"
            />
          </div>

          <div v-if="userStore.isLoggedIn && detail.status === 'FINISHED'" class="eval-form">
            <div class="eval-rate-row">
              <span class="eval-label">评分</span>
              <el-rate v-model="evalRating" />
            </div>
            <el-input
              v-model="evalContent"
              type="textarea"
              :rows="3"
              maxlength="1000"
              show-word-limit
              placeholder="说说你对这场活动的真实感受"
            />
            <div class="eval-form-foot">
              <el-checkbox v-model="evalAnonymous">匿名评价</el-checkbox>
              <el-button type="primary" :loading="evalSubmitting" @click="submitEvaluation">提交评价</el-button>
            </div>
          </div>
          <p v-else-if="userStore.isLoggedIn" class="text-muted login-tip">活动结束后可评价</p>
          <p v-else class="text-muted login-tip">登录后评价</p>
        </el-card>

        <el-card shadow="never" class="block call-block">
          <h3 class="block-title">为活动打 call</h3>
          <div class="celebrate-row">
            <el-button class="wish-btn" @click="onCelebration('WISH')">
              期待中 🌱 <span class="count">{{ counts.wishClicks }}</span>
            </el-button>
            <el-tooltip :disabled="canCelebrate" content="活动结束后可撒花" placement="top">
              <span>
                <el-button class="celeb-btn" :disabled="!canCelebrate" @click="onCelebration('CELEBRATE')">
                  完美撒花 🌸 <span class="count">{{ counts.celebrateClicks }}</span>
                </el-button>
              </span>
            </el-tooltip>
          </div>
          <p v-if="!canCelebrate" class="text-muted small">活动结束后可撒花</p>
        </el-card>
      </template>

      <el-empty v-else-if="!loading" description="活动不存在或未发布" />

      <div class="fx-layer" aria-hidden="true">
        <template v-for="fx in petals" :key="fx.id">
          <span
            v-if="fx.kind === 'petal'"
            class="petal-shape"
            :class="['shape-' + fx.shape, { 'fx-fade': fx.fading }]"
            :style="{
              left: fx.left + '%',
              width: fx.size + 'px',
              height: fx.size + 'px',
              background: fx.color,
              animationDelay: fx.delay + 'ms',
              animationDuration: fx.duration + 'ms'
            }"
          ></span>
          <span
            v-else-if="fx.kind === 'leaf'"
            class="leaf-fx"
            :class="{ 'fx-fade': fx.fading }"
            :style="{
              left: fx.left + '%',
              fontSize: fx.size + 'px',
              animationDelay: fx.delay + 'ms',
              animationDuration: fx.duration + 'ms'
            }"
          >{{ fx.emoji }}</span>
          <span
            v-else
            class="wish-text-fx"
            :class="{ 'fx-fade': fx.fading }"
            :style="{
              left: fx.left + '%',
              fontSize: fx.size + 'px',
              animationDelay: fx.delay + 'ms',
              animationDuration: fx.duration + 'ms'
            }"
          >期待中</span>
        </template>
      </div>
    </div>

    <el-dialog v-model="teamDialogVisible" :title="teamDetail?.title || '队伍详情'" width="580px" destroy-on-close>
      <div v-if="teamDetail" class="detail-body">
        <p class="detail-activity">活动：{{ teamDetail.activityTitle }}</p>
        <p class="detail-desc">{{ teamDetail.description || '队长暂未填写招募说明。' }}</p>
        <div class="detail-progress">
          <el-tag size="small" :type="teamDetail.status === 'OPEN' ? 'success' : 'info'">{{ teamDetail.statusLabel }}</el-tag>
          <span>已加入 {{ teamDetail.memberCount }} / {{ teamDetail.neededCount }} 人，还差 {{ teamDetail.remaining }} 人</span>
        </div>

        <h4 class="member-title">队伍成员</h4>
        <div v-if="teamDetail.members.length === 0" class="text-muted">暂无成员</div>
        <div v-for="member in teamDetail.members" :key="member.peerRef" class="member-row">
          <span class="member-name">
            {{ member.nickname }}
            <el-tag v-if="member.captain" size="small" type="warning">队长</el-tag>
          </span>
          <el-tooltip :content="member.self ? '不能给自己发私信' : '私信该用户'" placement="top">
            <span>
              <el-button size="small" :disabled="member.self" @click="dmMember(member)">私信</el-button>
            </span>
          </el-tooltip>
        </div>

        <div class="team-dialog-foot">
          <el-tooltip v-if="canModerateTeam" content="解散该队伍并通知队员" placement="top">
            <span><el-button type="danger" plain size="small" @click="removeTeam(teamDetail)">删除队伍</el-button></span>
          </el-tooltip>
          <span class="flex-spacer"></span>
          <template v-if="teamDetail.status !== 'OPEN'">
            <el-button disabled>该队伍已{{ teamDetail.statusLabel }}</el-button>
          </template>
          <template v-else-if="!userStore.isLoggedIn">
            <el-button type="primary" @click="goLogin">登录后加入</el-button>
          </template>
          <template v-else-if="isSelfTeamMember">
            <el-button disabled>你已在该队伍中</el-button>
          </template>
          <template v-else>
            <el-button type="primary" :loading="teamJoining" @click="joinTeamAction">加入队伍（自动报名活动）</el-button>
          </template>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchActivity, fetchActivityTeams, reportView } from '../api/activity'
import { createEvaluation, fetchEvaluations } from '../api/evaluation'
import { fetchAttachments, uploadAttachment, deleteAttachment } from '../api/upload'
import { deleteTeam, fetchTeamDetail, joinTeam } from '../api/team'
import {
  celebrate,
  createComment,
  fetchCelebrationCounts,
  fetchCommentPeer,
  fetchComments,
  reportComment
} from '../api/social'
import img1 from '../assets/activity-1.jpg'
import img2 from '../assets/activity-2.jpg'
import img3 from '../assets/activity-3.jpg'
import { cancelRegistration, fetchMyRegistrations, signup } from '../api/registration'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activityId = Number(route.params.id)
const detail = ref(null)
const myRegistration = ref(null)
const teams = ref([])
const loading = ref(false)
const teamsLoading = ref(false)
const submitting = ref(false)
let viewTimer = null
let petalTimer = null
let ambientTimer = null
const ambientTimers = []
let ambientSeq = 0
const localGallery = [img1, img2, img3]
const attachments = ref([])
const uploading = ref(false)
const fileInput = ref(null)
const evaluations = ref([])
const evalPage = ref(1)
const evalSize = ref(5)
const evalTotal = ref(0)
const evalRating = ref(5)
const evalContent = ref('')
const evalAnonymous = ref(false)
const evalSubmitting = ref(false)
const teamDialogVisible = ref(false)
const teamDetail = ref(null)
const teamJoining = ref(false)
const canModerateTeam = computed(() => ['ADMIN', 'SCHOOL', 'SUPER_ADMIN'].includes(userStore.role))
const isSelfTeamMember = computed(() => (teamDetail.value?.members || []).some((m) => m.self))

const gallery = computed(() => {
  const uploaded = attachments.value.map((item) => ({ url: item.url, attachmentId: item.id }))
  if (uploaded.length === 0) return localGallery.map((url) => ({ url, attachmentId: null }))
  // 上传图优先，不足 3 张时用本地示意图补齐；attachmentId 为空的是示意图，不可删
  return [...uploaded, ...localGallery.map((url) => ({ url, attachmentId: null }))]
    .slice(0, Math.max(3, uploaded.length))
})
const canManageGallery = computed(() => ['ADMIN', 'SUPER_ADMIN'].includes(userStore.role))
const deletingAttachment = ref(null)
const comments = ref([])
const commentText = ref('')
const commentSending = ref(false)
const counts = ref({ wishClicks: 0, celebrateClicks: 0, totalClicks: 0 })
const petals = ref([])

const heroStyle = computed(() => {
  const cover = detail.value?.coverUrl
  if (!cover) return {}
  return {
    backgroundImage: `linear-gradient(135deg, rgba(18, 58, 94, 0.82), rgba(26, 77, 115, 0.62)), url(${cover})`,
    backgroundSize: 'cover',
    backgroundPosition: 'center'
  }
})

const canCelebrate = computed(() => detail.value?.status === 'FINISHED')

const isClosed = computed(() => ['FINISHED', 'CANCELLED'].includes(detail.value?.status))
const canSignup = computed(() => {
  if (!detail.value || isClosed.value) return false
  return !['FINISHED', 'CANCELLED'].includes(detail.value.status)
})
const percent = computed(() => {
  if (!detail.value || !detail.value.capacity) return 0
  return Math.min(100, Math.round((detail.value.registeredCount * 100) / detail.value.capacity))
})
const heatLabel = computed(() => {
  switch (detail.value?.heatLevel) {
    case 'hot':
      return '人气爆棚'
    case 'warm':
      return '热度上升'
    default:
      return '刚刚起步'
  }
})

async function loadDetail() {
  loading.value = true
  try {
    const res = await fetchActivity(activityId)
    detail.value = res.data
  } catch (e) {
    detail.value = null
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function loadMyRegistration() {
  if (!userStore.isLoggedIn) {
    myRegistration.value = null
    return
  }
  try {
    const res = await fetchMyRegistrations()
    myRegistration.value = (res.data || []).find((item) => item.activityId === activityId) || null
  } catch (e) {
    myRegistration.value = null
  }
}

async function loadTeams() {
  teamsLoading.value = true
  try {
    const res = await fetchActivityTeams(activityId)
    teams.value = res.data || []
  } catch (e) {
    teams.value = []
  } finally {
    teamsLoading.value = false
  }
}

async function onSignup() {
  submitting.value = true
  try {
    await signup({ activityId, remark: '' })
    ElMessage.success('报名成功')
    await loadDetail()
    await loadMyRegistration()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function onCancel() {
  if (!myRegistration.value) return
  submitting.value = true
  try {
    await cancelRegistration(myRegistration.value.id)
    ElMessage.success('已取消报名')
    myRegistration.value = null
    await loadDetail()
    await loadMyRegistration()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function loadComments() {
  try {
    const res = await fetchComments(activityId)
    comments.value = res.data || []
  } catch (e) {
    comments.value = []
  }
}

async function loadCounts() {
  try {
    const res = await fetchCelebrationCounts(activityId)
    counts.value = res.data
  } catch (e) {
    counts.value = { wishClicks: 0, celebrateClicks: 0, totalClicks: 0 }
  }
}

async function submitComment() {
  if (!commentText.value.trim()) return
  commentSending.value = true
  try {
    await createComment(activityId, commentText.value.trim())
    commentText.value = ''
    await loadComments()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    commentSending.value = false
  }
}

async function dmComment(comment) {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const res = await fetchCommentPeer(comment.id)
    router.push({ path: '/messages', query: { peer: res.data.peerRef, nickname: res.data.nickname } })
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function reportCommentAction(comment) {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('请填写举报原因', '举报留言', {
      inputPlaceholder: '如：辱骂、广告、与活动无关',
      confirmButtonText: '提交举报',
      cancelButtonText: '取消'
    })
    await reportComment(comment.id, (value || '').trim() || '违规内容')
    ElMessage.success('举报已提交')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '举报失败')
  }
}

async function onCelebration(type) {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  try {
    const res = await celebrate(activityId, type)
    counts.value = res.data
    if (type === 'CELEBRATE') {
      spawnCelebration(res.data.totalClicks)
    } else {
      spawnWish(res.data.totalClicks)
    }
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function scheduleClear() {
  if (petalTimer) clearTimeout(petalTimer)
  petalTimer = window.setTimeout(() => {
    petals.value.forEach((fx) => {
      fx.fading = true
    })
    petalTimer = window.setTimeout(() => {
      petals.value = petals.value.filter((fx) => !fx.fading)
    }, 800)
  }, 4800)
}

function stopAmbient() {
  if (ambientTimer) {
    clearInterval(ambientTimer)
    ambientTimer = null
  }
  if (petals.value.length > 0) {
    petals.value.forEach((fx) => {
      fx.fading = true
    })
    const timer = window.setTimeout(() => {
      petals.value = petals.value.filter((fx) => !fx.fading)
    }, 800)
    ambientTimers.push(timer)
  }
}

function spawnAmbient() {
  if (petals.value.length >= 12) return
  const base = 'amb-' + Date.now() + '-' + (ambientSeq++ % 1000)
  const colors = ['#ffb7c5', '#ff9ebb', '#ffd1dc', '#f78fb3', '#ffc4d6']
  const items = []
  const petalCount = Math.random() < 0.35 ? 1 : 2
  for (let i = 0; i < petalCount; i++) {
    items.push({
      id: base + '-p' + i,
      kind: 'petal',
      fading: false,
      shape: Math.floor(Math.random() * 3),
      left: Math.random() * 96,
      delay: 0,
      duration: 3800 + Math.random() * 1600,
      size: 10 + Math.random() * 10,
      color: colors[Math.floor(Math.random() * colors.length)]
    })
  }
  if (Math.random() < 0.5) {
    items.push({
      id: base + '-leaf',
      kind: 'leaf',
      fading: false,
      emoji: Math.random() < 0.5 ? '🍃' : '🌿',
      left: Math.random() * 96,
      delay: 0,
      duration: 4000 + Math.random() * 1600,
      size: 14 + Math.random() * 8
    })
  }
  const room = 12 - petals.value.length
  const usable = items.slice(0, Math.max(0, room))
  if (usable.length === 0) return
  petals.value = [...petals.value, ...usable]
  const ids = usable.map((item) => item.id)
  const fadeTimer = window.setTimeout(() => {
    petals.value.forEach((item) => {
      if (ids.includes(item.id)) item.fading = true
    })
    const removeTimer = window.setTimeout(() => {
      petals.value = petals.value.filter((item) => !ids.includes(item.id))
    }, 800)
    ambientTimers.push(removeTimer)
  }, 4800)
  ambientTimers.push(fadeTimer)
}

function startAmbient() {
  if (ambientTimer) clearInterval(ambientTimer)
  ambientTimer = window.setInterval(spawnAmbient, 1800)
  spawnAmbient()
}

function spawnWish(totalClicks) {
  const leafCount = Math.min(6 + totalClicks * 2, 40)
  const textCount = Math.min(2 + Math.floor(totalClicks / 3), 8)
  const now = Date.now()
  const emojis = ['🍃', '🌿', '🌱']
  const items = []
  for (let i = 0; i < leafCount; i++) {
    items.push({
      id: 'burst-' + now + '-l' + i,
      kind: 'leaf',
      fading: false,
      emoji: emojis[i % emojis.length],
      left: Math.random() * 96,
      delay: Math.random() * 1500,
      duration: 3200 + Math.random() * 2000,
      size: 16 + Math.random() * 14
    })
  }
  for (let i = 0; i < textCount; i++) {
    items.push({
      id: 'burst-' + now + '-t' + i,
      kind: 'text',
      fading: false,
      left: 6 + Math.random() * 78,
      delay: 200 + Math.random() * 1400,
      duration: 3200 + Math.random() * 1600,
      size: 20 + Math.random() * 12
    })
  }
  petals.value = [...petals.value, ...items]
  scheduleClear()
}

function spawnCelebration(totalClicks) {
  const count = Math.min(8 + totalClicks * 2, 80)
  const colors = ['#ffb7c5', '#ff9ebb', '#ffd1dc', '#f78fb3', '#ffc4d6', '#f9a8c9']
  const now = Date.now()
  const burst = Array.from({ length: count }, (_, i) => ({
    id: 'burst-' + now + '-p' + i,
    kind: 'petal',
    fading: false,
    shape: i % 3,
    left: Math.random() * 98,
    delay: Math.random() * 1500,
    duration: 3000 + Math.random() * 2000,
    size: 12 + Math.random() * 14,
    color: colors[i % colors.length]
  }))
  petals.value = [...petals.value, ...burst]
  scheduleClear()
}

async function loadAttachments() {
  try {
    const res = await fetchAttachments(activityId)
    attachments.value = res.data || []
  } catch (e) {
    attachments.value = []
  }
}

async function onUpload(event) {
  const file = event.target.files && event.target.files[0]
  if (!file) return
  uploading.value = true
  try {
    await uploadAttachment(activityId, file)
    ElMessage.success('上传成功')
    await loadAttachments()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    uploading.value = false
    event.target.value = ''
  }
}

async function onDeleteAttachment(attachmentId) {
  try {
    await ElMessageBox.confirm('确定删除这张活动图片吗？删除后不可恢复。', '删除图片', { type: 'warning' })
  } catch (e) {
    return
  }
  deletingAttachment.value = attachmentId
  try {
    await deleteAttachment(activityId, attachmentId)
    ElMessage.success('图片已删除')
    await loadAttachments()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    deletingAttachment.value = null
  }
}

async function loadEvaluations() {
  try {
    const res = await fetchEvaluations(activityId, { page: evalPage.value - 1, size: evalSize.value })
    evaluations.value = res.data.content || []
    evalTotal.value = res.data.totalElements || 0
  } catch (e) {
    evaluations.value = []
  }
}

function onEvalPage(next) {
  evalPage.value = next
  loadEvaluations()
}

async function submitEvaluation() {
  if (detail.value?.status !== 'FINISHED') {
    ElMessage.warning('活动结束后可评价')
    return
  }
  if (!evalRating.value || evalRating.value < 1) {
    ElMessage.warning('请选择评分')
    return
  }
  if (!evalContent.value.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }
  evalSubmitting.value = true
  try {
    await createEvaluation(activityId, {
      rating: evalRating.value,
      content: evalContent.value.trim(),
      isAnonymous: evalAnonymous.value
    })
    ElMessage.success('评价成功')
    evalContent.value = ''
    evalAnonymous.value = false
    evalPage.value = 1
    await loadEvaluations()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    evalSubmitting.value = false
  }
}

function formatEvalTime(value) {
  if (!value) return ''
  const d = new Date(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

async function openTeamDetail(teamId) {
  try {
    const res = await fetchTeamDetail(teamId)
    teamDetail.value = res.data
    teamDialogVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function joinTeamAction() {
  if (!teamDetail.value) return
  teamJoining.value = true
  try {
    const res = await joinTeam(teamDetail.value.id)
    ElMessage.success(res.data.message + '（当前报名 ' + res.data.registrationCount + ' 人）')
    teamDetail.value = res.data.team
    await loadTeams()
    await loadDetail()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    teamJoining.value = false
  }
}

async function removeTeam(team) {
  try {
    await ElMessageBox.confirm(
      `确定解散「${team.title}」吗？队员会收到系统私信，请重新组队。`,
      '解散队伍',
      { type: 'warning', confirmButtonText: '解散', cancelButtonText: '取消' }
    )
    await deleteTeam(team.id)
    ElMessage.success('已解散队伍并通知队员')
    teamDialogVisible.value = false
    await loadTeams()
    await loadDetail()
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error(e.message)
  }
}

function goCreateTeam() {
  router.push({ path: '/teams', query: { create: '1', activityId: String(activityId) } })
}

function dmMember(member) {
  router.push({ path: '/messages', query: { peer: member.peerRef, nickname: member.nickname } })
}

function goLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

function pad(n) {
  return String(n).padStart(2, '0')
}

function formatTime(value) {
  if (!value) return '-'
  const d = new Date(value)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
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

watch(
  [() => detail.value?.status, () => counts.value.totalClicks],
  ([status, total]) => {
    const active = status === 'FINISHED' || (total || 0) > 0
    if (active) {
      startAmbient()
    } else {
      stopAmbient()
    }
  },
  { immediate: true }
)

onMounted(async () => {
  await loadDetail()
  await loadMyRegistration()
  loadTeams()
  loadComments()
  loadCounts()
  loadAttachments()
  loadEvaluations()

  const viewKey = 'view_counted_' + activityId
  viewTimer = window.setTimeout(async () => {
    if (sessionStorage.getItem(viewKey)) return
    try {
      await reportView(activityId)
      sessionStorage.setItem(viewKey, '1')
      if (detail.value) detail.value.viewCount = (detail.value.viewCount || 0) + 1
    } catch (e) {
      // 浏览计数失败不影响页面
    }
  }, 5000)
})

onUnmounted(() => {
  if (viewTimer) clearTimeout(viewTimer)
  if (petalTimer) clearTimeout(petalTimer)
  if (ambientTimer) clearInterval(ambientTimer)
  ambientTimer = null
  ambientTimers.forEach((timer) => clearTimeout(timer))
  ambientTimers.length = 0
  petals.value = []
})
</script>

<style scoped>
.detail {
  --block-gap: 22px;
  max-width: 1120px;
  margin: 0 auto;
  padding: 0 20px 40px;
}

.back-bar {
  display: grid;
  grid-template-columns: 90px 1fr 90px;
  align-items: center;
  padding: 18px 0 6px;
}

.back-btn {
  justify-self: start;
}

.back-title {
  text-align: center;
  font-size: 21px;
  font-weight: 700;
  color: #10243a;
}

.top-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: var(--block-gap);
  margin-top: var(--block-gap);
  align-items: stretch;
}

.top-grid .block {
  margin-bottom: 0;
  height: 100%;
}

@media (max-width: 900px) {
  .top-grid {
    grid-template-columns: 1fr;
  }
}

.detail-wrap {
  position: relative;
}

/* hero 外的热度角标 */
.heat-badge {
  position: absolute;
  top: -6px;
  right: 0;
  z-index: 3;
  padding: 6px 14px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid #e6ebf2;
  box-shadow: 0 8px 18px rgba(18, 58, 94, 0.12);
  font-size: 13px;
  color: #c2410c;
}

.heat-hot {
  color: #b42318;
  font-weight: 600;
}

.heat-warm {
  color: #c2410c;
}

.hero {
  background: #1b4e73;
  color: #fff;
  border-radius: var(--radius-lg);
  padding: 26px 24px;
}

.hero-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.hero-title {
  margin: 0;
  font-size: 26px;
  line-height: 1.35;
}

.status-tag {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.5);
  color: #fff;
}

.hero-meta {
  display: flex;
  gap: 18px;
  flex-wrap: wrap;
  margin-top: 10px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.86);
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: 16px;
  margin-top: 16px;
}

@media (max-width: 900px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}

.block {
  border-radius: 12px;
  margin-bottom: var(--block-gap);
}

.block-title {
  margin: 0 0 12px;
  color: #10243a;
  font-size: 16px;
}

.stamp-box {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.stamp-label {
  font-size: 12px;
  color: #8a97a8;
}

.stamp-img {
  width: 180px;
  height: 120px;
  border-radius: 10px;
  border: 1px solid #e6ebf2;
  background: #fafbfc;
  cursor: zoom-in;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 24px;
  font-size: 13.5px;
}

.label {
  display: block;
  color: #55677c;
  font-size: 12px;
  margin-bottom: 2px;
}

.description {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.8;
  color: #10243a;
  font-size: 14px;
}

/* 组队区块 */
.team-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.team-item {
  border: 1px solid #e6ebf2;
  border-radius: 10px;
  padding: 12px 14px;
}

.team-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.team-title {
  font-weight: 600;
  color: #10243a;
}

.team-desc {
  margin: 6px 0;
  font-size: 13px;
  color: #55677c;
  line-height: 1.5;
}

.team-meta {
  display: flex;
  gap: 16px;
  font-size: 12.5px;
  color: #2f5878;
  align-items: center;
  flex-wrap: wrap;
}

.team-hint {
  margin-left: auto;
  color: #e04a1f;
}

.block-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.block-head .block-title {
  margin-bottom: 0;
}

.team-item.clickable {
  cursor: pointer;
  transition: background 0.15s ease, border-color 0.15s ease;
}

.team-item.clickable:hover {
  background: #f7fafd;
  border-color: #c9d8e8;
}

/* 组队详情弹窗 */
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

.team-dialog-foot {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.flex-spacer {
  flex: 1;
}

.seats-big {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 8px;
}

.seats-num {
  font-size: 30px;
  font-weight: 700;
  color: #1f5c8b;
}

.small {
  font-size: 12.5px;
}

.alert {
  margin: 10px 0;
}

.full-btn {
  width: 100%;
  margin-top: 10px;
}

.tip {
  margin-top: 10px;
}

.detail-actions {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 10px;
}

.gallery {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.gallery-item {
  position: relative;
}

.gallery img {
  width: 100%;
  height: 130px;
  object-fit: cover;
  border-radius: 10px;
  display: block;
}

.gallery-delete {
  position: absolute;
  top: 6px;
  right: 6px;
}

.empty-comment {
  font-size: 13px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.comment-item {
  border-bottom: 1px dashed #e6ebf2;
  padding-bottom: 10px;
}

.comment-top {
  display: flex;
  align-items: center;
  gap: 8px;
}

.comment-nick {
  font-weight: 600;
  color: #123a5e;
  font-size: 13.5px;
}

.comment-time {
  margin-left: auto;
  font-size: 12px;
  color: #8a97a8;
}

.comment-content {
  margin: 6px 0 4px;
  font-size: 14px;
  line-height: 1.65;
  color: #10243a;
  white-space: pre-wrap;
}

.comment-actions {
  display: flex;
  gap: 4px;
  justify-content: flex-end;
}

.comment-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.comment-form .el-button {
  align-self: flex-end;
}

.login-tip {
  margin-top: 12px;
  font-size: 13px;
}

.call-block {
  max-width: 560px;
  margin: 0 auto var(--block-gap);
}

.call-block .block-title {
  text-align: center;
}

.celebrate-row {
  display: flex;
  justify-content: center;
  gap: 18px;
  flex-wrap: wrap;
  margin: 14px 0 6px;
}

.wish-btn,
.celeb-btn {
  height: 52px;
  padding: 0 30px;
  border-radius: 26px;
  font-size: 16px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.wish-btn {
  background: #eef7ee;
  border-color: #b9dfb9;
  color: #2f7d32;
}

.wish-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(47, 125, 50, 0.18);
}

.celeb-btn {
  background: #fdeef4;
  border-color: #f3bcd3;
  color: #b4235a;
}

.celeb-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 10px 20px rgba(180, 35, 90, 0.18);
}

.count {
  margin-left: 6px;
  font-weight: 600;
}

/* 花瓣飘落 */
.gallery-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
}

.eval-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.eval-item {
  border-bottom: 1px dashed #e6ebf2;
  padding-bottom: 10px;
}

.eval-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.eval-nick {
  font-weight: 600;
  color: #123a5e;
  font-size: 13.5px;
}

.eval-time {
  margin-left: auto;
  font-size: 12px;
  color: #8a97a8;
}

.eval-content {
  margin: 6px 0 0;
  font-size: 14px;
  line-height: 1.65;
  color: #10243a;
  white-space: pre-wrap;
}

.empty-eval {
  font-size: 13px;
}

.eval-pager {
  margin: 12px 0;
  display: flex;
  justify-content: center;
}

.eval-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 14px;
  border-top: 1px solid #eef2f7;
  padding-top: 14px;
}

.eval-rate-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.eval-label {
  font-size: 13px;
  color: #55677c;
}

.eval-form-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.fx-layer {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 9999;
  overflow: hidden;
}

.fx-fade {
  opacity: 0 !important;
  transition: opacity 0.8s ease;
}

.petal-shape {
  position: absolute;
  top: -40px;
  opacity: 0.92;
  border-radius: 0 100% 0 100%;
  box-shadow: inset -2px -2px 4px rgba(0, 0, 0, 0.08);
  animation-name: petal-fall;
  animation-timing-function: linear;
  animation-fill-mode: forwards;
}

.petal-shape.shape-1 {
  border-radius: 60% 40% 60% 40% / 50% 50% 50% 50%;
}

.petal-shape.shape-2 {
  border-radius: 50% 50% 50% 0;
}

.leaf-fx {
  position: absolute;
  top: -40px;
  animation-name: leaf-fall;
  animation-timing-function: linear;
  animation-fill-mode: forwards;
}

.wish-text-fx {
  position: absolute;
  top: -50px;
  color: #2f7d32;
  font-weight: 700;
  text-shadow: 0 2px 8px rgba(255, 255, 255, 0.8);
  animation-name: text-fall;
  animation-timing-function: ease-in;
  animation-fill-mode: forwards;
  white-space: nowrap;
}

@keyframes petal-fall {
  0% {
    transform: translateY(0) rotate(0deg) translateX(0);
    opacity: 0;
  }
  10% {
    opacity: 1;
  }
  50% {
    transform: translateY(55vh) rotate(200deg) translateX(30px);
  }
  100% {
    transform: translateY(105vh) rotate(460deg) translateX(-24px);
    opacity: 0.85;
  }
}

@keyframes leaf-fall {
  0% {
    transform: translateY(0) rotate(-15deg);
    opacity: 0;
  }
  12% {
    opacity: 1;
  }
  50% {
    transform: translateY(52vh) translateX(-26px) rotate(18deg);
  }
  100% {
    transform: translateY(105vh) translateX(22px) rotate(-22deg);
    opacity: 0.9;
  }
}

@keyframes text-fall {
  0% {
    transform: translateY(0) scale(0.85);
    opacity: 0;
  }
  15% {
    opacity: 1;
    transform: translateY(10vh) scale(1);
  }
  80% {
    opacity: 1;
  }
  100% {
    transform: translateY(60vh) scale(1.05);
    opacity: 0;
  }
}
</style>
