<template>
  <el-dialog
    :model-value="visible"
    title="填报志愿"
    width="420px"
    @update:model-value="emit('update:visible', $event)"
  >
    <div v-if="classItem" class="info">
      <div class="course">{{ classItem.courseName }}（{{ classItem.courseCode }}）</div>
      <div class="jxbmc">{{ classItem.jxbmc }}</div>
      <div class="hint">当前剩余意愿值：{{ remainingPoints }}</div>
    </div>
    <el-form label-width="80px">
      <el-form-item label="投入点数">
        <el-input-number
          v-model="points"
          :min="1"
          :max="Math.max(1, remainingPoints)"
          :disabled="remainingPoints <= 0"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:visible', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { TeachingClassItem } from '@/api/student'

const props = defineProps<{
  visible: boolean
  classItem: TeachingClassItem | null
  remainingPoints: number
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'submit', points: number): void
}>()

const points = ref(1)
const submitting = ref(false)

watch(
  () => props.visible,
  (val) => {
    if (val) {
      points.value = Math.min(10, Math.max(1, props.remainingPoints))
      submitting.value = false
    }
  }
)

function handleSubmit() {
  if (points.value < 1) return
  submitting.value = true
  emit('submit', points.value)
  setTimeout(() => {
    submitting.value = false
  }, 800)
}
</script>

<style scoped>
.info {
  margin-bottom: 12px;
}
.course {
  font-weight: 600;
}
.jxbmc {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
}
.hint {
  font-size: 13px;
  color: #409eff;
  margin-top: 8px;
}
</style>