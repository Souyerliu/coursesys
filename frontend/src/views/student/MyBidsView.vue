<template>
  <div class="page">
    <el-card>
      <div class="toolbar">
        <el-radio-group v-model="roundNo" @change="loadBids">
          <el-radio-button :value="1">第 1 轮</el-radio-button>
          <el-radio-button :value="2">第 2 轮</el-radio-button>
        </el-radio-group>
        <el-button @click="loadBids">刷新</el-button>
      </div>

      <el-alert v-if="notPublished" type="info" :closable="false" title="本轮已抽签但尚未发布，请等待教务发布结果" />

      <el-table v-else :data="bids" v-loading="loading" stripe>
        <el-table-column prop="courseCode" label="课程号" width="120" />
        <el-table-column prop="courseName" label="课程名" min-width="160" />
        <el-table-column prop="jxbmc" label="教学班" min-width="200" />
        <el-table-column prop="points" label="投点" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ BID_STATUS_TEXT[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <template v-if="row.status === 'ACTIVE'">
              <el-button link type="primary" @click="openEdit(row)">修改点数</el-button>
              <el-button link type="danger" @click="handleWithdraw(row)">撤回</el-button>
            </template>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="editVisible" title="修改志愿点数" width="360px">
      <el-input-number v-model="editPoints" :min="1" :max="100" />
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="handleEditSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBids, updateBid, withdrawBid, type BidItem } from '@/api/student'
import { BID_STATUS_TEXT } from '@/utils/constants'

const roundNo = ref(1)
const bids = ref<BidItem[]>([])
const loading = ref(false)
const notPublished = ref(false)

const editVisible = ref(false)
const editPoints = ref(1)
const editingRow = ref<BidItem | null>(null)

function statusTagType(status: string) {
  if (status === 'WON') return 'success'
  if (status === 'LOST') return 'danger'
  if (status === 'ACTIVE') return 'primary'
  return 'info'
}

async function loadBids() {
  loading.value = true
  notPublished.value = false
  try {
    bids.value = await getBids(roundNo.value)
  } catch (e: any) {
    if (e?.code === 'RESULT_NOT_PUBLISHED') {
      notPublished.value = true
      bids.value = []
    } else {
      ElMessage.error(e?.message || '加载志愿失败')
    }
  } finally {
    loading.value = false
  }
}

function openEdit(row: BidItem) {
  editingRow.value = row
  editPoints.value = row.points
  editVisible.value = true
}

async function handleEditSubmit() {
  if (!editingRow.value) return
  try {
    await updateBid(editingRow.value.bidId, editPoints.value)
    ElMessage.success('修改成功')
    editVisible.value = false
    await loadBids()
  } catch (e: any) {
    ElMessage.error(e?.message || '修改失败')
  }
}

async function handleWithdraw(row: BidItem) {
  try {
    await ElMessageBox.confirm('确认撤回该志愿？撤回后将返还本轮意愿值。', '提示', {
      type: 'warning',
    })
    await withdrawBid(row.bidId)
    ElMessage.success('已撤回')
    await loadBids()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.message || '撤回失败')
    }
  }
}

onMounted(loadBids)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}
.muted {
  color: #c0c4cc;
}
</style>