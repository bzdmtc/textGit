import http from './http'
import type {
  AnalyticsProfile,
  AnalyticsProfileDetail,
  ApiResponse,
  PageResult,
  RealtimeFeature,
  RecommendationResult,
} from '@/types'

export const analyticsApi = {
  // 后台画像分页
  profiles(params: { keyword?: string; page?: number; size?: number }) {
    return http.get<ApiResponse<PageResult<AnalyticsProfile>>>('/admin/profiles', { params })
  },
  // 画像详情：快照 + 实时特征
  profile(userId: number) {
    return http.get<ApiResponse<AnalyticsProfileDetail>>(`/admin/profiles/${userId}`)
  },
  // 手动触发一次聚合
  aggregate() {
    return http.post<ApiResponse<void>>('/admin/profiles/aggregate')
  },
  // 当前登录用户的实时特征
  myFeatures() {
    return http.get<ApiResponse<RealtimeFeature>>('/profile/me/features')
  },
  // 基于实时特征的课程推荐
  recommendations(limit = 4) {
    return http.get<ApiResponse<RecommendationResult>>('/profile/me/recommendations', { params: { limit } })
  },
}
