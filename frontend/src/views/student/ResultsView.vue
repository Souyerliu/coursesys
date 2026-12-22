<template>
  <div class="page">
    <el-card>
      <div class="toolbar">
        <el-radio-group v-model="roundNo" @change="loadResults">
          <el-radio-button :value="1">第 1 轮</el-radio-button>
          <el-radio-button :value="2">第 2 轮</el-radio-button>
        </el-radio-group>
        <el-button @click="loadResults">刷新</el-button>
      </div>

      <el-alert v-if="notPublished" type="info" :closable="false" title="本轮已抽签但尚未发布，请等待教务发布结果" />

      <el-table v-else :data="results" v-loading="loading" stripe>
        <el-table-column prop="courseCode" label="课程号" width="120" />
        <el-table-column prop="courseName" label="课程名" min-width="160" />
        <el-table-column prop="jxbmc" label="教学班" min-width="200" />
        <el-table-column prop="points" label="投点" width="80" />
        <el-table-column prop="weightSnapshot" label="抽签权重" width="100" />
        <el-table-column label="结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'WON' ? 'success' : 'danger'">
              {{ row.status === 'WON' ? '中签' : '落选' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="resultRank" label="名次" width="80" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getResults, type BidItem } from '@/api/student'

const roundNo = ref(1)
const results = ref<BidItem[]>([])
const loading = ref(false)
const notPublished = ref(false)

async function loadResults() {
  loading.value = true
  notPublished.value = false
  try {
    results.value = await getResults(roundNo.value)
  } catch (e: any) {
    if (e?.code === 'RESULT_NOT_PUBLISHED') {
      notPublished.value = true
      results.value = []
    } else {
      ElMessage.error(e?.message || '加载结果失败')
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadResults)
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
</style>