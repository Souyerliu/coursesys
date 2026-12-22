<template>
  <div class="selection-page">
    <el-card class="status-card">
      <div class="status-row">
        <div>
          <strong>{{ info?.campaign?.name || '选课活动' }}</strong>
          <el-tag class="ml8" :type="roundTagType">{{ roundStateText }}</el-tag>
        </div>
        <div v-if="info?.round.roundNo === 1 || info?.round.roundNo === 2" class="points">
          剩余意愿值：<strong>{{ info?.points?.remaining ?? 0 }}</strong> / {{ info?.points?.total ?? 100 }}
        </div>
        <div v-else class="points">第三轮实时抢课</div>
      </div>
      <div class="tip">{{ roundTip }}</div>
    </el-card>

    <el-card class="filter-card">
      <el-form inline>
        <el-form-item>
          <el-input v-model="query.keyword" placeholder="课程号 / 课程名 / 教师" clearable @keyup.enter="loadClasses" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadClasses">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <el-table :data="classes" v-loading="loading" stripe>
        <el-table-column prop="courseCode" label="课程号" width="120" />
        <el-table-column prop="courseName" label="课程名" min-width="160" />
        <el-table-column prop="jxbmc" label="教学班" min-width="200" />
        <el-table-column prop="teacher" label="教师" width="100" />
        <el-table-column prop="scheduleText" label="上课时间" min-width="180" />
        <el-table-column prop="locationText" label="地点" min-width="150" />
        <el-table-column label="容量/余量" width="110">
          <template #default="{ row }">
            {{ row.capacity }} / {{ row.availableCount }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="info?.round.roundNo === 3 && info?.round.state === 'GRABBING'"
              type="danger"
              size="small"
              :disabled="row.availableCount <= 0 || grabbingId === row.id"
              @click="handleGrab(row)"
            >
              {{ row.availableCount <= 0 ? '名额已满' : '抢课' }}
            </el-button>
            <el-button
              v-else-if="(info?.round.roundNo === 1 || info?.round.roundNo === 2) && info?.round.state === 'BIDDING'"
              type="primary"
              size="small"
              @click="openBid(row)"
            >
              填报
            </el-button>
            <span v-else class="muted">不可操作</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          :page-size="query.size"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadClasses"
        />
      </div>
    </el-card>

    <BidDialog
      v-model:visible="bidVisible"
      :class-item="currentClass"
      :remaining-points="info?.points?.remaining ?? 0"
      @submit="handleBidSubmit"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getSelectionInfo,
  getClasses,
  createBid,
  grabClass,
  type StudentSelectionInfo,
  type TeachingClassItem,
} from '@/api/student'
import BidDialog from '@/components/BidDialog.vue'
import { ROUND_STATE_TEXT } from '@/utils/constants'

const info = ref<StudentSelectionInfo | null>(null)
const classes = ref<TeachingClassItem[]>([])
const total = ref(0)
const loading = ref(false)
const grabbingId = ref<number | null>(null)

const query = reactive({
  keyword: '',
  page: 1,
  size: 20,
})

const bidVisible = ref(false)
const currentClass = ref<TeachingClassItem | null>(null)

let pollTimer: number | null = null

const roundStateText = computed(() => {
  const state = info.value?.round.state || ''
  return ROUND_STATE_TEXT[state] || state || '未知'
})

const roundTagType = computed(() => {
  const state = info.value?.round.state
  if (state === 'BIDDING') return 'primary'
  if (state === 'GRABBING') return 'danger'
  if (state === 'PUBLISHED') return 'success'
  return 'info'
})

const roundTip = computed(() => {
  const r = info.value?.round
  if (!r) return ''
  if ((r.roundNo === 1 || r.roundNo === 2) && r.state === 'BIDDING') {
    return '当前为意愿值填报阶段，可修改或撤回志愿；允许超容填报，中签结果以抽签为准。'
  }
  if (r.roundNo === 3 && r.state === 'GRABBING') {
    return '第三轮实时抢课，先到先得；退课名额需等待教务模拟 12:00 放号。'
  }
  return `当前轮次状态：${roundStateText.value}`
})

async function loadInfo() {
  try {
    info.value = await getSelectionInfo()
  } catch (e: any) {
    ElMessage.error(e?.message || '加载选课状态失败')
  }
}

async function loadClasses() {
  loading.value = true
  try {
    const res = await getClasses({
      keyword: query.keyword || undefined,
      page: query.page,
      size: query.size,
    })
    classes.value = res.records
    total.value = res.total
  } catch (e: any) {
    ElMessage.error(e?.message || '加载教学班失败')
  } finally {
    loading.value = false
  }
}

function openBid(row: TeachingClassItem) {
  currentClass.value = row
  bidVisible.value = true
}

async function handleBidSubmit(points: number) {
  if (!currentClass.value || !info.value) return
  try {
    await createBid({
      roundNo: info.value.round.roundNo,
      classId: currentClass.value.id,
      points,
    })
    ElMessage.success('填报成功')
    bidVisible.value = false
    await Promise.all([loadInfo(), loadClasses()])
  } catch (e: any) {
    ElMessage.error(e?.message || '填报失败')
  }
}

async function handleGrab(row: TeachingClassItem) {
  grabbingId.value = row.id
  try {
    const res: any = await grabClass(row.id)
    if (res?.alreadyEnrolled) {
      ElMessage.info('你已选上该教学班')
    } else {
      ElMessage.success('抢课成功')
    }
    await Promise.all([loadInfo(), loadClasses()])
  } catch (e: any) {
    ElMessage.error(e?.message || '抢课失败')
    await loadClasses()
  } finally {
    grabbingId.value = null
  }
}

function startPollingIfNeeded() {
  stopPolling()
  if (info.value?.round.roundNo === 3 && info.value?.round.state === 'GRABBING') {
    pollTimer = window.setInterval(() => {
      if (document.visibilityState === 'visible') {
        loadInfo()
        loadClasses()
      }
    }, 3000)
  }
}

function stopPolling() {
  if (pollTimer !== null) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

onMounted(async () => {
  await loadInfo()
  await loadClasses()
  startPollingIfNeeded()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.selection-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.status-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.ml8 {
  margin-left: 8px;
}
.points {
  color: #606266;
}
.tip {
  margin-top: 8px;
  color: #909399;
  font-size: 13px;
}
.pager {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
.muted {
  color: #c0c4cc;
  font-size: 12px;
}
</style>