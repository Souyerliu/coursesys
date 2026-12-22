<template>
  <div class="page">
    <el-card>
      <div class="toolbar">
        <span>已确认选课</span>
        <el-button @click="loadEnrollments">刷新</el-button>
      </div>

      <el-table :data="enrollments" v-loading="loading" stripe>
        <el-table-column prop="courseCode" label="课程号" width="120" />
        <el-table-column prop="courseName" label="课程名" min-width="160" />
        <el-table-column prop="jxbmc" label="教学班" min-width="200" />
        <el-table-column label="来源" width="100">
          <template #default="{ row }">
            {{ ENROLLMENT_SOURCE_TEXT[row.source] || row.source }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'">
              {{ row.status === 'CONFIRMED' ? '已确认' : '已退课' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button v-if="row.status === 'CONFIRMED'" link type="danger" @click="handleDrop(row)">
              退课
            </el-button>
            <span v-else class="muted">{{ row.withdrawalMode === 'PENDING' ? '待统一释放' : '已释放' }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEnrollments, dropEnrollment, type EnrollmentItem } from '@/api/student'
import { ENROLLMENT_SOURCE_TEXT } from '@/utils/constants'

const enrollments = ref<EnrollmentItem[]>([])
const loading = ref(false)

async function loadEnrollments() {
  loading.value = true
  try {
    enrollments.value = await getEnrollments()
  } catch (e: any) {
    ElMessage.error(e?.message || '加载课程失败')
  } finally {
    loading.value = false
  }
}

async function handleDrop(row: EnrollmentItem) {
  try {
    await ElMessageBox.confirm(`确认退掉《${row.courseName}》？`, '提示', { type: 'warning' })
    const res: any = await dropEnrollment(row.enrollmentId)
    if (res?.result === 'PENDING_RELEASE') {
      ElMessage.success('退课成功，名额已暂存，等待教务模拟 12:00 放号')
    } else {
      ElMessage.success('退课成功，名额已立即释放')
    }
    await loadEnrollments()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e?.message || '退课失败')
    }
  }
}

onMounted(loadEnrollments)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}
.muted {
  color: #c0c4cc;
  font-size: 12px;
}
</style>