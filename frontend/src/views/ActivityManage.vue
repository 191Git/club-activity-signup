<template>
  <div class="page">
    <div class="head">
      <div>
        <h2 class="title">活动管理</h2>
      </div>
      <el-button type="primary" @click="openCreate">新建活动</el-button>
    </div>

    <div class="filters">
      <el-input
        v-model="keyword"
        placeholder="搜索活动名称 / 主办方 / 地点"
        clearable
        style="width: 260px"
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 150px" @change="handleSearch">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button @click="handleSearch">查询</el-button>
      <el-tooltip content="清空筛选条件" placement="top">
        <span><el-button link @click="resetFilters">重置</el-button></span>
      </el-tooltip>
    </div>

    <div v-reveal class="table-wrap">
      <el-table v-loading="loading" :data="rows" class="club-table" stripe style="width: 100%">
      <el-table-column prop="title" label="活动名称" min-width="200">
        <template #default="{ row }">
          <router-link v-if="row.approvalStatus === 'PUBLISHED'" :to="`/activities/${row.id}`" class="link">
            {{ row.title }}
          </router-link>
          <span v-else>{{ row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="categoryLabel" label="分类" width="100" />
      <el-table-column label="开始时间" width="160">
        <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
      </el-table-column>
      <el-table-column prop="statusLabel" label="运行状态" width="100" />
      <el-table-column label="审批状态" width="130">
        <template #default="{ row }">
          <el-tag size="small" :type="approvalType(row.approvalStatus)">{{ row.approvalStatusLabel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="报名" width="100">
        <template #default="{ row }">{{ row.registeredCount }} / {{ row.capacity }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" align="center" header-align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-tooltip content="查看活动完整信息" placement="top">
              <span><el-button link type="primary" @click="openDetail(row)">查看详情</el-button></span>
            </el-tooltip>
            <el-tooltip v-if="['DRAFT', 'REJECTED'].includes(row.approvalStatus)" content="编辑该活动" placement="top">
              <span><el-button link type="primary" @click="openEdit(row)">编辑</el-button></span>
            </el-tooltip>
            <el-tooltip v-if="['DRAFT', 'REJECTED'].includes(row.approvalStatus)" content="提交学校审批" placement="top">
              <span><el-button link type="success" @click="onSubmit(row)">提交审批</el-button></span>
            </el-tooltip>
            <el-tooltip v-if="row.approvalStatus === 'PENDING'" content="撤回审批申请" placement="top">
              <span><el-button type="warning" plain size="small" @click="onWithdraw(row)">撤回</el-button></span>
            </el-tooltip>
            <el-tooltip v-if="row.approvalStatus === 'APPROVED'" content="发布该活动" placement="top">
              <span><el-button link type="success" @click="onPublish(row)">发布</el-button></span>
            </el-tooltip>
            <el-tooltip v-if="row.approvalStatus !== 'PENDING'" content="删除该活动，不可恢复" placement="top">
              <span><el-button type="danger" plain size="small" @click="onDelete(row)">删除</el-button></span>
            </el-tooltip>
          </div>
        </template>
      </el-table-column>
      </el-table>
    </div>

    <div class="pager">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :page-size="pageSize"
        :current-page="page"
        :total="total"
        @current-change="handlePageChange"
      />
    </div>

    <el-dialog v-model="detailVisible" title="活动详情" width="720px" align-center :close-on-click-modal="false" destroy-on-close>
      <div v-if="detailData" class="detail-view">
        <div class="dv-row"><span class="dv-label">活动名称</span><span>{{ detailData.title }}</span></div>
        <div class="dv-row"><span class="dv-label">活动分类</span><span>{{ detailData.categoryLabel || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">主办社团</span><span>{{ detailData.organizer || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">主办学院</span><span>{{ detailData.college || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">活动负责人</span><span>{{ detailData.leaders || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">活动地点</span><span>{{ detailData.location || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">起止时间</span><span>{{ formatTime(detailData.startTime) }} ~ {{ formatTime(detailData.endTime) }}</span></div>
        <div class="dv-row"><span class="dv-label">人数上限</span><span>{{ detailData.capacity }} 人（已报名 {{ detailData.registeredCount }} 人）</span></div>
        <div class="dv-row"><span class="dv-label">开放组队</span><span>{{ detailData.allowTeam ? '是' : '否' }}</span></div>
        <div class="dv-row"><span class="dv-label">活动简介</span><span class="dv-text">{{ detailData.description || '—' }}</span></div>
        <div class="dv-row">
          <span class="dv-label">审批状态</span>
          <span>
            <el-tag size="small" :type="approvalType(detailData.approvalStatus)">{{ detailData.approvalStatusLabel }}</el-tag>
            <el-tag size="small" type="info" class="dv-status">{{ detailData.statusLabel }}</el-tag>
          </span>
        </div>
        <div class="dv-row"><span class="dv-label">审批意见</span><span class="dv-text">{{ detailData.approvalRemark || '—' }}</span></div>
        <div class="dv-row"><span class="dv-label">报名数</span><span>{{ detailData.registeredCount }} 人</span></div>
        <div v-if="detailData.stampUrl" class="dv-row">
          <span class="dv-label">盖章图片</span>
          <span>
            <el-image
              :src="detailData.stampUrl"
              :preview-src-list="[detailData.stampUrl]"
              :preview-teleported="true"
              fit="contain"
              class="dv-stamp"
            />
          </span>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑活动' : '新建活动'" width="640px" align-center :close-on-click-modal="false" destroy-on-close header-class="af-header" body-class="af-body" footer-class="af-footer">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="活动名称" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="活动分类" prop="category">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="主办社团" prop="organizer">
          <el-input v-model="form.organizer" maxlength="60" />
        </el-form-item>
        <el-form-item label="主办学院" prop="college">
          <el-input v-model="form.college" maxlength="100" placeholder="选填，如：计算机学院" />
        </el-form-item>
        <el-form-item label="活动负责人" prop="leaders">
          <el-input v-model="form.leaders" maxlength="255" placeholder="多人用英文逗号分隔，如：李慧敏,张老师" />
        </el-form-item>
        <el-form-item label="活动地点" prop="location">
          <el-input v-model="form.location" maxlength="100" />
        </el-form-item>
        <el-form-item label="起止时间" required>
          <div class="time-pair">
            <el-date-picker
              v-model="form.startTime"
              type="datetime"
              placeholder="开始时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              class="time-picker"
            />
            <span class="time-sep">-</span>
            <el-date-picker
              v-model="form.endTime"
              type="datetime"
              placeholder="结束时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              class="time-picker"
            />
          </div>
        </el-form-item>
        <el-form-item label="人数上限" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="10000" />
        </el-form-item>
        <el-form-item v-if="form.id" label="运行状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开放组队">
          <el-switch v-model="form.allowTeam" />
        </el-form-item>
        <el-form-item label="活动简介" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="5" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item label="活动背景图">
          <div class="upload-row">
            <el-upload :show-file-list="false" accept="image/png,image/jpeg" :http-request="onUploadCover">
              <el-button>上传背景图</el-button>
            </el-upload>
            <span class="text-muted small">支持 JPG / PNG；不上传则使用默认背景</span>
          </div>
          <div v-if="form.coverUrl" class="upload-preview">
            <el-image :src="form.coverUrl" fit="cover" class="upload-thumb" />
            <el-button link type="danger" @click="form.coverUrl = ''">移除</el-button>
          </div>
        </el-form-item>
        <el-form-item label="盖章图片">
          <div class="upload-row">
            <el-upload :show-file-list="false" accept="image/png,image/jpeg" :http-request="onUploadStamp">
              <el-button>上传盖章图片</el-button>
            </el-upload>
            <span class="text-muted small">作为审批佐证，仅在详情页展示</span>
          </div>
          <div v-if="form.stampUrl" class="upload-preview">
            <el-image :src="form.stampUrl" fit="cover" class="upload-thumb" />
            <el-button link type="danger" @click="form.stampUrl = ''">移除</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { uploadImage } from '../api/upload'
import {
  createActivity,
  deleteActivity,
  fetchAdminActivities,
  fetchAdminActivity,
  publishActivity,
  submitActivity,
  updateActivity,
  withdrawActivity
} from '../api/admin'

const statusOptions = [
  { value: 'NOT_STARTED', label: '报名中' },
  { value: 'ONGOING', label: '进行中' },
  { value: 'FINISHED', label: '已结束' },
  { value: 'CANCELLED', label: '已取消' }
]

const categoryOptions = [
  { value: 'LECTURE', label: '学术讲座' },
  { value: 'ARTS', label: '文体艺术' },
  { value: 'SPORTS', label: '体育竞技' },
  { value: 'VOLUNTEER', label: '志愿服务' },
  { value: 'CONTEST', label: '竞赛比拼' },
  { value: 'RECRUIT', label: '社团纳新' },
  { value: 'OTHER', label: '其他' }
]

const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const statusFilter = ref('')
const loading = ref(false)

const dialogVisible = ref(false)
const detailVisible = ref(false)
const detailData = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  title: '',
  category: 'LECTURE',
  organizer: '',
  location: '',
  startTime: '',
  endTime: '',
  capacity: 20,
  status: 'NOT_STARTED',
  description: '',
  college: '',
  leaders: '',
  coverUrl: '',
  stampUrl: '',
  allowTeam: true
})

const rules = {
  title: [{ required: true, message: '请输入活动名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择活动分类', trigger: 'change' }],
  organizer: [{ required: true, message: '请输入主办社团', trigger: 'blur' }],
  location: [{ required: true, message: '请输入活动地点', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入人数上限', trigger: 'blur' }],
  description: [{ required: true, message: '请填写活动简介', trigger: 'blur' }]
}

async function openDetail(row) {
  try {
    const res = await fetchAdminActivity(row.id)
    detailData.value = res.data
    detailVisible.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function load() {
  loading.value = true
  try {
    const res = await fetchAdminActivities({
      keyword: keyword.value || undefined,
      status: statusFilter.value || undefined,
      page: page.value - 1,
      size: pageSize.value
    })
    rows.value = res.data.content
    total.value = res.data.totalElements
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  load()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
  page.value = 1
  load()
}

function handlePageChange(next) {
  page.value = next
  load()
}

function approvalType(status) {
  switch (status) {
    case 'PENDING':
      return 'warning'
    case 'APPROVED':
    case 'PUBLISHED':
      return 'success'
    case 'REJECTED':
      return 'danger'
    default:
      return 'info'
  }
}

function formatTime(value) {
  if (!value) return '-'
  const d = new Date(value)
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

function openCreate() {
  form.id = null
  form.title = ''
  form.category = 'LECTURE'
  form.organizer = ''
  form.location = ''
  form.startTime = ''
  form.endTime = ''
  form.capacity = 20
  form.status = 'NOT_STARTED'
  form.description = ''
  form.college = ''
  form.leaders = ''
  form.coverUrl = ''
  form.stampUrl = ''
  form.allowTeam = true
  dialogVisible.value = true
}

function openEdit(row) {
  form.id = row.id
  form.title = row.title
  form.category = row.category
  form.organizer = row.organizer
  form.location = row.location
  form.startTime = row.startTime
  form.endTime = row.endTime
  form.capacity = row.capacity
  form.status = row.status
  form.description = row.description || ''
  form.college = row.college || ''
  form.leaders = row.leaders || ''
  form.coverUrl = row.coverUrl || ''
  form.stampUrl = row.stampUrl || ''
  form.allowTeam = row.allowTeam
  dialogVisible.value = true
}

async function uploadField(options, field) {
  try {
    const res = await uploadImage(options.file)
    form[field] = res.data.url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error(e.message || '图片上传失败')
  }
}

function onUploadCover(options) {
  return uploadField(options, 'coverUrl')
}

function onUploadStamp(options) {
  return uploadField(options, 'stampUrl')
}

async function onSave() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择开始和结束时间')
    return
  }
  if (new Date(form.endTime).getTime() <= new Date(form.startTime).getTime()) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  const payload = {
    title: form.title,
    category: form.category,
    organizer: form.organizer,
    location: form.location,
    startTime: form.startTime,
    endTime: form.endTime,
    capacity: form.capacity,
    description: form.description,
    college: form.college.trim() || null,
    leaders: form.leaders.trim() || null,
    coverUrl: form.coverUrl || '',
    stampUrl: form.stampUrl || '',
    allowTeam: form.allowTeam
  }
  if (form.id) {
    payload.status = form.status
  }
  saving.value = true
  try {
    if (form.id) {
      await updateActivity(form.id, payload)
      ElMessage.success('已保存修改')
    } else {
      await createActivity(payload)
      ElMessage.success('已保存为草稿，可在列表中提交审批')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function onSubmit(row) {
  try {
    await submitActivity(row.id)
    ElMessage.success('已提交学校审批')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function onWithdraw(row) {
  try {
    await ElMessageBox.confirm(`确定撤回「${row.title}」的审批申请吗？`, '撤回确认', {
      type: 'warning',
      confirmButtonText: '撤回',
      cancelButtonText: '取消'
    })
    await withdrawActivity(row.id)
    ElMessage.success('已撤回审批申请')
    await load()
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error(e.message)
  }
}

async function onPublish(row) {
  try {
    await publishActivity(row.id)
    ElMessage.success('活动已发布')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.title}」吗？报名与组队记录会一并删除。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await deleteActivity(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    if (e !== 'cancel' && e?.message) ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 14px;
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
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.link {
  color: #1f5c8b;
  text-decoration: none;
}

.detail-view {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dv-row {
  display: flex;
  gap: 12px;
  font-size: 13.5px;
  color: #10243a;
  line-height: 1.6;
}

.dv-label {
  flex: 0 0 84px;
  color: #8a97a8;
}

.dv-text {
  white-space: pre-wrap;
  word-break: break-word;
}

.dv-status {
  margin-left: 6px;
}

.dv-stamp {
  width: 180px;
  height: 120px;
  border-radius: 10px;
  border: 1px solid #e6ebf2;
  background: #fafbfc;
}

.upload-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.upload-preview {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
}

.upload-thumb {
  width: 150px;
  height: 86px;
  border-radius: 10px;
  border: 1px solid #e6ebf2;
  background: #fafbfc;
}

.small {
  font-size: 12px;
  color: #8a97a8;
}

.time-pair {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.time-picker {
  flex: 1;
}

.time-sep {
  color: #8a97a8;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
