export interface PerfMetrics {
  performance: number
  fcp: number
  lcp: number
  tbt: number
  cls: number
}

export interface PerfPage {
  name: string
  path: string
  baseline: PerfMetrics
  after: PerfMetrics
}

export const performanceReport = {
  tool: 'Lighthouse 12.8.2',
  chrome: 'Headless Chrome',
  mode: '移动端默认配置',
  testedAt: '2026-12-08',
  target: 'http://127.0.0.1:4173（生产构建 + Vite preview）',
  pages: [
    {
      name: '首页',
      path: '/',
      baseline: { performance: 74, fcp: 3357, lcp: 4198, tbt: 253, cls: 0.031 },
      after: { performance: 74, fcp: 3474, lcp: 4204, tbt: 226, cls: 0 },
    },
    {
      name: '课程中心',
      path: '/courses',
      baseline: { performance: 73, fcp: 3356, lcp: 3793, tbt: 117, cls: 0.168 },
      after: { performance: 79, fcp: 3508, lcp: 3940, tbt: 122, cls: 0 },
    },
  ] satisfies PerfPage[],
  optimizations: [
    {
      title: '课程/首页骨架屏',
      location: 'frontend/src/views/public/HomeView.vue、CourseListView.vue',
      detail: '首屏 loading 从 false 改为 true，课程卡和名师卡先用固定高度骨架占位，数据返回后替换。',
      result: '课程页 CLS 0.168 → 0，首页 CLS 0.031 → 0，课程页 Performance 73 → 79。',
    },
    {
      title: '图片懒加载',
      location: 'SearchView.vue、SeckillView.vue、UniversityListView.vue、UniversityDetailView.vue',
      detail: '非首屏图片增加 loading="lazy" 和 decoding="async"，避免一次性下载全部图片。',
      result: '减少首屏图片请求，降低带宽竞争。',
    },
    {
      title: '聊天悬浮窗异步加载',
      location: 'frontend/src/layouts/PublicLayout.vue',
      detail: 'ChatWidget 改为 defineAsyncComponent，首页先渲染主体，再加载聊天组件。',
      result: '降低首屏同步执行的组件量。',
    },
    {
      title: '保留已有路由懒加载与搜索防抖',
      location: 'frontend/src/router/index.ts、PublicLayout.vue、SearchView.vue',
      detail: '页面路由按需加载；搜索联想 250ms 防抖，避免每次输入都请求。',
      result: '避免一次性加载全部页面和不必要的搜索请求。',
    },
  ],
  issues: [
    {
      issue: 'LCP 仍约 4.2s',
      cause: '热门课程卡片依赖 /api/v1/public/home 数据，数据返回后才出现，课程封面被判定为 LCP。',
      solution: '继续做首页接口缓存/预取或 SSR；骨架屏先解决 CLS 和空白等待，LCP 需要减少数据到渲染的等待。',
    },
    {
      issue: '主 JS 仍约 887KB',
      cause: 'main.ts 全量引入 Element Plus，没有按需引入；Element Plus 占据主包大头。',
      solution: '使用 unplugin-vue-components/unplugin-auto-import 按需引入 Element Plus，并配合 chunk 拆分。',
    },
    {
      issue: 'ECharts chunk 约 516KB',
      cause: 'ECharts 只用于后台图表，但体积较大。',
      solution: '仅在后台统计路由异步加载，并按需引入图表类型；目前组件已按需 import。',
    },
    {
      issue: '缺少性能回归门禁',
      cause: '当前只有 Playwright 功能冒烟，没有 CI 性能阈值。',
      solution: '接入 Lighthouse CI，对首页/课程页设置 LCP、CLS、TBT 阈值，合并前自动跑。',
    },
  ],
}
