<template>
  <div class="page">
    <div class="head">
      <div>
        <h2 class="title">学校审批中心</h2>
        <p class="text-muted">审核社团提交的活动：通过后由社团管理员在「活动管理」发布；只有「已发布」且未取消的活动才会出现在活动广场；驳回须填写原因</p>
      </div>
      <el-button :loading="loading" @click="loadAll">刷新</el-button>
    </div>

    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <el-tab-pane :label="`待审批（${pending.length}）`" name="pending">
        <el-table v-loading="loading" :data="pending" class="club-table" stripe style="width: 100%">
          <el-table-column prop="title" label="活动名称" min-width="200" />
          <el-table-column prop="categoryLabel" label="分类" width="100" />
          <el-table-column prop="organizer" label="主办社团" width="140" />
          <el-table-column label="开始时间" width="160">
            <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
          </el-table-column>
          <el-table-column prop="applicantName" label="提交人" width="100" />
          <el-table-column label="盖章图" width="90" align="center">
            <template #default="{ row }">
              <el-image
                v-if="row.stampUrl"
                class="stamp-thumb"
                :src="row.stampUrl"
                :preview-src-list="[row.stampUrl]"
                :preview-teleported="true"
                fit="cover"
              >
                <template #error><span class="text-muted">加载失败</span></template>
              </el-image>
              <span v-else class="text-muted">未上传</span>
            </template>
          </el-table-column>
          <el-table-column label="简介" min-width="220">
            <template #default="{ row }">
              <span class="ellipsis">{{ row.description || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" align="center" header-align="center" fixed="right">
            <template #default="{ row }">
              <div class="op-cell">
                <el-button link type="success" @click="openDialog(row, 'approve')">通过</el-button>
                <el-button link type="danger" @click="openDialog(row, 'reject')">驳回</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && pending.length === 0" description="暂无待审批活动" />
      </el-tab-pane>

      <el-tab-pane :label="`已处理（${processed.length}）`" name="processed">
        <el-alert
          class="status-tip"
          type="info"
          :closable="false"
          show-icon
          title="「已发布」= 已上架活动广场（已取消的除外）；「已通过待发布」= 学校已通过，还需社团管理员在「活动管理」点击发布；「已驳回」= 未通过。"
        />
        <el-table v-loading="loading" :data="processed" class="club-table" stripe style="width: 100%">
          <el-table-column prop="title" label="活动名称" min-width="220" />
          <el-table-column prop="categoryLabel" label="分类" width="100" />
          <el-table-column prop="organizer" label="主办社团" width="140" />
          <el-table-column prop="applicantName" label="提交人" width="100" />
          <el-table-column label="审批结果" width="130">
            <template #default="{ row }">
              <el-tag size="small" :type="approvalType(row.approvalStatus)">
                {{ row.approvalStatusLabel }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="广场展示" width="150" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.approvalStatus === 'PUBLISHED' && row.status !== 'CANCELLED'" size="small" type="success">广场可见</el-tag>
              <el-tag v-else-if="row.approvalStatus === 'PUBLISHED'" size="small" type="info">已取消·不上架</el-tag>
              <el-tag v-else-if="row.approvalStatus === 'APPROVED'" size="small" type="warning">未上架·待发布</el-tag>
              <el-tag v-else size="small" type="info">未上架</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="运行状态" width="100">
            <template #default="{ row }">{{ row.statusLabel }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && processed.length === 0" description="暂无已处理记录" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="dialogVisible" :title="mode === 'approve' ? '审批通过' : '驳回活动'" width="480px" align-center :close-on-click-modal="false">
      <p class="dialog-title">{{ current?.title }}</p>
      <div v-if="current?.stampUrl" class="stamp-box">
        <span class="stamp-label">部门盖章</span>
        <el-image
          class="stamp-dialog-img"
          :src="current.stampUrl"
          :preview-src-list="[current.stampUrl]"
          :preview-teleported="true"
          fit="cover"
        >
          <template #error><span class="text-muted">加载失败</span></template>
        </el-image>
      </div>
      <template v-if="mode === 'reject'">
        <el-input
          v-model="remark"
          type="textarea"
          :rows="4"
          maxlength="255"
          show-word-limit
          placeholder="请填写驳回原因（必填）"
        />
        <p class="hint">驳回原因会展示给社团管理员，便于修改后重新提交。</p>
      </template>
      <p v-else class="hint">通过后活动进入「待发布」，可由社团管理员继续发布。</p>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="mode === 'approve' ? 'success' : 'danger'" :loading="submitting" @click="onConfirm">
          {{ mode === 'approve' ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { approveActivity, fetchPending, fetchProcessed, rejectActivity } from '../api/approval'

const activeTab = ref('pending')
const pending = ref([])
const processed = ref([])
const loading = ref(false)

const dialogVisible = ref(false)
const submitting = ref(false)
const mode = ref('approve')
const current = ref(null)
const remark = ref('')

async function loadAll() {
  loading.value = true
  try {
    const [p, d] = await Promise.all([fetchPending(), fetchProcessed()])
    pending.value = p.data
    processed.value = d.data
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  // 两个列表已同时加载，切换只做展示
}

function openDialog(row, nextMode) {
  current.value = row
  mode.value = nextMode
  remark.value = ''
  dialogVisible.value = true
}

async function onConfirm() {
  if (mode.value === 'reject' && !remark.value.trim()) {
    ElMessage.warning('驳回原因不能为空')
    return
  }
  submitting.value = true
  try {
    if (mode.value === 'approve') {
      await approveActivity(current.value.id, remark.value.trim())
      ElMessage.success('已通过审批')
    } else {
      await rejectActivity(current.value.id, remark.value.trim())
      ElMessage.success('已驳回')
    }
    dialogVisible.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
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

onMounted(loadAll)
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

.ellipsis {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 13px;
  color: #55677c;
}

.dialog-title {
  margin: 0 0 10px;
  font-weight: 600;
  color: #10243a;
}

.hint {
  margin: 8px 0 0;
  font-size: 12.5px;
  color: #55677c;
}

.status-tip {
  margin-bottom: 12px;
  border-radius: 10px;
}

.stamp-thumb {
  width: 52px;
  height: 38px;
  border-radius: 6px;
  border: 1px solid rgba(18, 58, 94, 0.15);
  cursor: zoom-in;
  display: inline-block;
  vertical-align: middle;
  overflow: hidden;
}

.stamp-thumb :deep(img),
.stamp-dialog-img :deep(img) {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.stamp-box {
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.stamp-label {
  font-size: 13px;
  font-weight: 600;
  color: #10243a;
  flex: none;
}

.stamp-dialog-img {
  width: 110px;
  height: 80px;
  border-radius: 8px;
  border: 1px solid rgba(18, 58, 94, 0.15);
  cursor: zoom-in;
  overflow: hidden;
}
</style>
