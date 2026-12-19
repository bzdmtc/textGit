const DB_NAME = 'smart-learning-downloads'
const STORE = 'chunks'
const CHUNK_SIZE = 1024 * 1024

interface StoredChunk {
  id: string
  fileKey: string
  index: number
  data: ArrayBuffer
}

export interface DownloadProgress {
  loaded: number
  total: number
  percent: number
  resumed: boolean
}

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, 1)
    request.onupgradeneeded = () => {
      const db = request.result
      if (!db.objectStoreNames.contains(STORE)) {
        const store = db.createObjectStore(STORE, { keyPath: 'id' })
        store.createIndex('fileKey', 'fileKey', { unique: false })
      }
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error || new Error('IndexedDB 不可用'))
  })
}

function readChunks(db: IDBDatabase, fileKey: string): Promise<StoredChunk[]> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readonly')
    const request = tx.objectStore(STORE).index('fileKey').getAll(IDBKeyRange.only(fileKey))
    request.onsuccess = () => resolve((request.result as StoredChunk[]).sort((a, b) => a.index - b.index))
    request.onerror = () => reject(request.error)
  })
}

function putChunk(db: IDBDatabase, chunk: StoredChunk): Promise<void> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readwrite')
    tx.objectStore(STORE).put(chunk)
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

function clearChunks(db: IDBDatabase, fileKey: string): Promise<void> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, 'readwrite')
    const request = tx.objectStore(STORE).index('fileKey').openCursor(IDBKeyRange.only(fileKey))
    request.onsuccess = () => {
      const cursor = request.result
      if (cursor) {
        cursor.delete()
        cursor.continue()
      }
    }
    tx.oncomplete = () => resolve()
    tx.onerror = () => reject(tx.error)
  })
}

function saveBlob(blob: Blob, fileName: string) {
  const objectUrl = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = objectUrl
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
}

/**
 * 下载端：先 HEAD 看服务器是否支持 Range，再按 1MB Range 分段下载。
 * 已下载的分片放 IndexedDB；失败/刷新后从已有分片继续。
 * 返回 false 表示服务器不支持 Range，调用方应退回浏览器原生下载。
 */
export async function downloadWithResume(options: {
  url: string
  fileName: string
  fileKey: string
  expectedSize?: number
  onProgress?: (progress: DownloadProgress) => void
}): Promise<boolean> {
  if (typeof indexedDB === 'undefined') return false
  const head = await fetch(options.url, { method: 'HEAD', cache: 'no-store' })
  const acceptRanges = head.headers.get('Accept-Ranges') || ''
  const total = Number(head.headers.get('Content-Length') || options.expectedSize || 0)
  if (!head.ok || total <= 0 || !acceptRanges.toLowerCase().includes('bytes')) {
    return false
  }

  const db = await openDb()
  const existing = await readChunks(db, options.fileKey)
  let offset = 0
  for (const chunk of existing) {
    if (chunk.index !== offset / CHUNK_SIZE) break
    offset += chunk.data.byteLength
  }
  const resumed = offset > 0
  options.onProgress?.({
    loaded: offset,
    total,
    percent: Math.round((offset / total) * 100),
    resumed,
  })

  while (offset < total) {
    const end = Math.min(total - 1, offset + CHUNK_SIZE - 1)
    const response = await fetch(options.url, {
      headers: { Range: `bytes=${offset}-${end}` },
      cache: 'no-store',
    })
    if (response.status === 206) {
      const data = await response.arrayBuffer()
      if (data.byteLength !== end - offset + 1) {
        throw new Error('分片长度不正确')
      }
      await putChunk(db, {
        id: `${options.fileKey}:${Math.floor(offset / CHUNK_SIZE)}`,
        fileKey: options.fileKey,
        index: Math.floor(offset / CHUNK_SIZE),
        data,
      })
      offset += data.byteLength
      options.onProgress?.({
        loaded: offset,
        total,
        percent: Math.round((offset / total) * 100),
        resumed,
      })
    } else if (response.status === 200) {
      // 服务器忽略 Range，直接使用完整响应，避免重复拼接。
      const blob = await response.blob()
      saveBlob(blob, options.fileName)
      await clearChunks(db, options.fileKey)
      return true
    } else {
      throw new Error(`下载失败 HTTP ${response.status}`)
    }
  }

  const parts = await readChunks(db, options.fileKey)
  const blob = new Blob(parts.map((chunk) => chunk.data), {
    type: head.headers.get('Content-Type') || 'application/octet-stream',
  })
  saveBlob(blob, options.fileName)
  await clearChunks(db, options.fileKey)
  return true
}
