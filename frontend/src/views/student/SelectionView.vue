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
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="课程号 / 课程名 / 教师" clearable @keyup.enter="loadClasses" />
        </el-form-item>
        <el-form-item label="学院">
          <el-input v-model="query.college" placeholder="开课学院" clearable />
        </el-form-item>
        <el-form-item label="课程性质">
          <el-select v-model="query.courseType" placeholder="全部" clearable style="width: 160px">
            <el-option label="必修" value="COMPULSORY" />
            <el-option label="选修" value="ELECTIVE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="query.hasSeat">只看有余量</el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadClasses">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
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
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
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

    <el-drawer v-model="detailVisible" title="教学班详情" size="480px">
      <div v-loading="detailLoading">
        <template v-if="detail">
          <h3>{{ detail.courseName }}（{{ detail.courseCode }}）</h3>
          <p class="detail-jxbmc">{{ detail.jxbmc }}</p>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="教师">{{ detail.teacher || '-' }}</el-descriptions-item>
            <el-descriptions-item label="开课学院">{{ detail.college || '-' }}</el-descriptions-item>
            <el-descriptions-item label="学分">{{ detail.credits ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="课程性质">{{ detail.courseType || '-' }}</el-descriptions-item>
            <el-descriptions-item label="容量 / 已选 / 余量">
              {{ detail.capacity }} / {{ detail.enrolledCount }} / {{ detail.availableCount }}
            </el-descriptions-item>
            <el-descriptions-item label="年级限制">{{ detail.gradeText || '无' }}</el-descriptions-item>
            <el-descriptions-item label="选课限制">{{ detail.restrictionText || '无' }}</el-descriptions-item>
          </el-descriptions>

          <h4 class="meeting-title">上课时间片</h4>
          <el-table :data="detail.meetings" size="small" border>
            <el-table-column prop="weekdayText" label="星期" width="70" />
            <el-table-column prop="weekText" label="周次" min-width="90" />
            <el-table-column prop="periodText" label="节次" min-width="90" />
            <el-table-column prop="location" label="地点" min-width="120" />
          </el-table>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getSelectionInfo,
  getClasses,
  getClassDetail,
  createBid,
  grabClass,
  type StudentSelectionInfo,
  type TeachingClassItem,
  type TeachingClassDetail,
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
  college: '',
  courseType: '',
  hasSeat: false,
  page: 1,
  size: 20,
})

const bidVisible = ref(false)
const currentClass = ref<TeachingClassItem | null>(null)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<TeachingClassDetail | null>(null)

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
      college: query.college || undefined,
      courseType: query.courseType || undefined,
      hasSeat: query.hasSeat || undefined,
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

function resetQuery() {
  query.keyword = ''
  query.college = ''
  query.courseType = ''
  query.hasSeat = false
  query.page = 1
  loadClasses()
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

async function openDetail(row: TeachingClassItem) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await getClassDetail(row.id)
  } catch (e: any) {
    ElMessage.error(e?.message || '加载教学班详情失败')
  } finally {
    detailLoading.value = false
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
.detail-jxbmc {
  color: #909399;
  font-size: 13px;
  margin-top: 4px;
}
.meeting-title {
  margin: 16px 0 8px;
}
</style>