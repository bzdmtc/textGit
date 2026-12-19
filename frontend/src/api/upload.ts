import http from './http'
import type { ApiResponse } from '@/types'

export interface StoredFile {
  url: string
  originalName: string
  size: number
}

export interface ChunkInitResult {
  uploadId: string
  chunkSize: number
  totalChunks: number
  uploadedChunks: number[]
}

const CHUNK_SIZE = 1024 * 1024

export function uploadFile(file: File, category: string) {
  const form = new FormData()
  form.append('file', file)
  form.append('category', category)
  return http.post<ApiResponse<StoredFile>>('/admin/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

function resumeKey(file: File, category: string) {
  return `material-upload:${category}:${file.name}:${file.size}:${file.lastModified}`
}

function readResumeId(key: string) {
  try { return localStorage.getItem(key) || '' } catch { return '' }
}

function writeResumeId(key: string, uploadId: string) {
  try { localStorage.setItem(key, uploadId) } catch { /* private mode: resume is optional */ }
}

function clearResumeId(key: string) {
  try { localStorage.removeItem(key) } catch { /* ignore */ }
}

function sleep(ms: number) {
  return new Promise((resolve) => window.setTimeout(resolve, ms))
}

/**
 * 分片上传：每个分片 1MB，已上传分片记录在 localStorage；
 * 页面刷新后再次选择同一文件，会从服务端返回的 uploadedChunks 继续。
 */
export async function uploadFileChunked(
  file: File,
  category: string,
  onProgress?: (percent: number, uploaded: number, total: number) => void,
): Promise<StoredFile> {
  const key = resumeKey(file, category)
  let uploadId = readResumeId(key)
  let init
  try {
    init = await http.post<ApiResponse<ChunkInitResult>>('/admin/upload/chunk/init', {
      uploadId: uploadId || undefined,
      fileName: file.name,
      fileSize: file.size,
      chunkSize: CHUNK_SIZE,
      category,
    })
  } catch (error) {
    // 本地记录的上传任务在服务端不存在时，重新创建一个任务。
    if (!uploadId) throw error
    clearResumeId(key)
    uploadId = ''
    init = await http.post<ApiResponse<ChunkInitResult>>('/admin/upload/chunk/init', {
      fileName: file.name,
      fileSize: file.size,
      chunkSize: CHUNK_SIZE,
      category,
    })
  }
  const task = init.data.data
  uploadId = task.uploadId
  writeResumeId(key, uploadId)
  const uploaded = new Set(task.uploadedChunks || [])
  const total = task.totalChunks
  onProgress?.(Math.round((uploaded.size / total) * 100), uploaded.size, total)

  for (let index = 0; index < total; index += 1) {
    if (uploaded.has(index)) continue
    const start = index * task.chunkSize
    const end = Math.min(file.size, start + task.chunkSize)
    const part = file.slice(start, end)
    let success = false
    for (let attempt = 1; attempt <= 3 && !success; attempt += 1) {
      try {
        const form = new FormData()
        form.append('chunk', part, `${file.name}.${index}.part`)
        await http.post(`/admin/upload/chunk/${uploadId}/${index}`, form, {
          headers: { 'Content-Type': 'multipart/form-data' },
        })
        success = true
      } catch (error) {
        if (attempt === 3) throw error
        await sleep(attempt * 500)
      }
    }
    uploaded.add(index)
    onProgress?.(Math.round((uploaded.size / total) * 100), uploaded.size, total)
  }

  const merged = await http.post<ApiResponse<StoredFile>>(`/admin/upload/chunk/${uploadId}/merge`)
  clearResumeId(key)
  onProgress?.(100, total, total)
  return merged.data.data
}
