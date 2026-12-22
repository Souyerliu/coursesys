<template>
  <div class="page" v-loading="loading">
    <el-card>
      <div class="header">
        <div>
          <h3>{{ data?.campaign?.name || '选课活动' }}</h3>
          <div class="sub">
            <el-tag>{{ CAMPAIGN_STATE_TEXT[data?.campaign?.state || ''] || data?.campaign?.state }}</el-tag>
            <span class="ml8">当前轮次：第 {{ data?.campaign?.currentRound ?? '-' }} 轮</span>
          </div>
        </div>
        <el-button type="primary" @click="router.push('/admin/rounds')">前往时间线</el-button>
      </div>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="6">
        <el-card>
          <div class="stat-label">学生数</div>
          <div class="stat-value">{{ data?.summary.studentCount ?? '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">课程 / 教学班</div>
          <div class="stat-value">{{ data?.summary.courseCount ?? '-' }} / {{ data?.summary.classCount ?? '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">总容量</div>
          <div class="stat-value">{{ data?.summary.totalCapacity ?? '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">已确认 / 待释放</div>
          <div class="stat-value">{{ data?.summary.enrolledCount ?? '-' }} / {{ data?.summary.pendingReleaseCount ?? '-' }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>轮次状态</template>
      <el-table :data="data?.rounds || []" size="small">
        <el-table-column prop="roundNo" label="轮次" width="80">
          <template #default="{ row }">第 {{ row.roundNo }} 轮</template>
        </el-table-column>
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag>{{ ROUND_STATE_TEXT[row.state] || row.state }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="pending-tip">
        待释放名额总数：<strong>{{ data?.pendingReleaseTotal ?? 0 }}</strong>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getDashboard, type AdminDashboardData } from '@/api/admin'
import { CAMPAIGN_STATE_TEXT, ROUND_STATE_TEXT } from '@/utils/constants'

const router = useRouter()
const data = ref<AdminDashboardData | null>(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    data.value = await getDashboard()
  } catch (e: any) {
    ElMessage.error(e?.message || '加载总览失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.sub {
  margin-top: 8px;
  color: #606266;
}
.ml8 {
  margin-left: 8px;
}
.stat-label {
  color: #909399;
  font-size: 13px;
}
.stat-value {
  font-size: 22px;
  font-weight: 600;
  margin-top: 6px;
}
.pending-tip {
  margin-top: 12px;
  color: #606266;
}
</style>