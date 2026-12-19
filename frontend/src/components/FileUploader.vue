<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadFile, uploadFileChunked, type StoredFile } from '@/api/upload'

const props = withDefaults(defineProps<{
  modelValue?: string
  category: string
  accept?: string
  label?: string
  chunked?: boolean
}>(), {
  modelValue: '',
  accept: 'image/*',
  label: '上传文件',
  chunked: false,
})

const emit = defineEmits<{ 'update:modelValue': [value: string]; uploaded: [value: StoredFile] }>()
const uploading = ref(false)
const progress = ref(0)
const progressText = ref('')

async function handleUpload(options: { file: File; onSuccess?: (response: unknown) => void; onError?: (error: Error) => void }) {
  uploading.value = true
  progress.value = 0
  progressText.value = ''
  try {
    const file: StoredFile = props.chunked
      ? await uploadFileChunked(options.file, props.category, (percent, done, total) => {
          progress.value = percent
          progressText.value = `已上传 ${done}/${total} 片`
        })
      : (await uploadFile(options.file, props.category)).data.data
    emit('update:modelValue', file.url)
    emit('uploaded', file)
    options.onSuccess?.(file)
  } catch (error) {
    options.onError?.(error as Error)
  } finally {
    uploading.value = false
  }
}

function copyUrl() {
  if (props.modelValue) {
    navigator.clipboard?.writeText(props.modelValue)
    ElMessage.success('地址已复制')
  }
}
</script>

<template>
  <div class="uploader">
    <el-upload
      :show-file-list="false"
      :accept="accept"
      :disabled="uploading"
      :http-request="handleUpload"
    >
      <el-button :loading="uploading">{{ label }}</el-button>
    </el-upload>
    <el-progress
      v-if="chunked && uploading"
      :percentage="progress"
      :stroke-width="10"
      :format="() => progressText || `${progress}%`"
    />
    <div v-if="modelValue" class="upload-preview">
      <img v-if="accept.includes('image')" :src="modelValue" alt="preview" />
      <span class="url" @click="copyUrl">{{ modelValue }}</span>
    </div>
  </div>
</template>

<style scoped>
.uploader {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.upload-preview {
  display: flex;
  align-items: center;
  gap: 10px;
}

.upload-preview img {
  width: 120px;
  height: 68px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #e5e7eb;
}

.url {
  color: #6b7280;
  font-size: 12px;
  word-break: break-all;
  cursor: pointer;
}
</style>
