import http from './http'
import type { ApiResponse } from '@/types'

export interface SearchItem {
  type: 'course' | 'university'
  id: number
  title: string
  titleHtml: string
  summary: string
  summaryHtml: string
  price: number | null
  coverUrl: string | null
  extra: Record<string, unknown>
  score: number
}

export interface SearchResult {
  total: number
  took: number
  page: number
  size: number
  degraded: boolean
  corrected: { original: string; corrected: string; source: string } | null
  items: SearchItem[]
}

export interface SuggestItem {
  type: 'course' | 'university'
  id: number
  text: string
}

export interface DeepPageItem {
  id: number
  title: string
  category: string
  content: string
}

export interface DeepPageResult {
  mode: string
  keyword: string
  afterId: number
  size: number
  tookMs: number
  note: string
  items: DeepPageItem[]
}

export const searchApi = {
  search(params: { q: string; type?: string; page?: number; size?: number; semantic?: boolean }) {
    return http.get<ApiResponse<SearchResult>>('/public/search', { params })
  },
  suggest(params: { q: string; type?: string; size?: number }) {
    return http.get<ApiResponse<SuggestItem[]>>('/public/search/suggest', { params })
  },
  // 深分页实验：mode 支持 range / search_after / from
  // q 非空时先做标题/正文全文检索，再按 id 深翻页
  deepPage(params: { afterId: number; size: number; mode: string; q?: string }) {
    return http.get<ApiResponse<DeepPageResult>>('/public/search/demo/deep-page', { params })
  },
}
