<template>
  <div class="page">
    <div class="head">
      <div>
        <h2>举报处理</h2>
        <p class="text-muted">处理讨论区与私信中的举报；处理动作会写入审计日志</p>
      </div>
      <el-select v-model="status" style="width: 160px" @change="load">
        <el-option label="待处理" value="PENDING" />
        <el-option label="已处理" value="PROCESSED" />
        <el-option label="全部" value="" />
      </el-select>
    </div>

    <el-table v-loading="loading" :data="rows" class="club-table" stripe style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="targetType" label="类型" width="130" />
      <el-table-column prop="reporterNickname" label="举报人" width="150" />
      <el-table-column prop="reason" label="原因" min-width="160" show-overflow-tooltip />
      <el-table-column prop="targetSummary" label="被举报内容" min-width="200" show-overflow-tooltip />
      <el-table-column prop="createdAtText" label="时间" width="110" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 'PENDING' ? 'warning' : 'success'">
            {{ row.status === 'PENDING' ? '待处理' : '已处理' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="210" align="center" header-align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <template v-if="row.status === 'PENDING'">
              <el-tooltip content="驳回该举报" placement="top">
                <span><el-button size="small" @click="handle(row, 'DISMISS')">驳回</el-button></span>
              </el-tooltip>
              <el-tooltip content="删除被举报内容" placement="top">
                <span><el-button size="small" type="danger" @click="handle(row, 'DELETE_TARGET')">删除内容</el-button></span>
              </el-tooltip>
            </template>
            <span v-else class="text-muted">已处理</span>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && rows.length === 0" description="暂无举报" />

    <div class="pager" v-if="total > 0">
      <el-pagination
        background
        layout="prev, pager, next, total"
        :page-size="size"
        :current-page="page + 1"
        :total="total"
        @current-change="onPage"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchReports, handleReport } from '../api/social'

const rows = ref([])
const loading = ref(false)
const status = ref('PENDING')
const page = ref(0)
const size = ref(10)
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const res = await fetchReports({
      status: status.value || undefined,
      page: page.value,
      size: size.value
    })
    rows.value = res.data.content
    total.value = res.data.totalElements
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function onPage(next) {
  page.value = next - 1
  load()
}

async function handle(row, action) {
  let remark = ''
  try {
    const input = await ElMessageBox.prompt(
      action === 'DISMISS' ? '填写驳回备注（可留空）' : '填写删除理由（可留空）',
      action === 'DISMISS' ? '驳回举报' : '删除被举报内容',
      { inputPlaceholder: '备注', confirmButtonText: '确定', cancelButtonText: '取消' }
    )
    remark = input.value || ''
  } catch (e) {
    return
  }
  try {
    await handleReport(row.id, action, remark)
    ElMessage.success(action === 'DISMISS' ? '已驳回' : '内容已删除')
    await load()
  } catch (e) {
    ElMessage.error(e.message)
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
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.head h2 {
  margin: 0 0 4px;
  color: #10243a;
}

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: center;
}
</style>
