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

export const searchApi = {
  search(params: { q: string; type?: string; page?: number; size?: number; semantic?: boolean }) {
    return http.get<ApiResponse<SearchResult>>('/public/search', { params })
  },
  suggest(params: { q: string; type?: string; size?: number }) {
    return http.get<ApiResponse<SuggestItem[]>>('/public/search/suggest', { params })
  },
}
