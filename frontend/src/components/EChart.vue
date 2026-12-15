<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts/core'
import { BarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import type { ECharts } from 'echarts/core'
import type { EChartsOption } from 'echarts'

echarts.use([BarChart, LineChart, GridComponent, TooltipComponent, CanvasRenderer])

const props = defineProps<{
  option: EChartsOption
  height?: string
  /** 数据刷新时是否保留动画；默认关闭，避免定时刷新/投屏时整张图反复从 0 重播 */
  animateUpdate?: boolean
}>()

const element = ref<HTMLDivElement | null>(null)
let chart: ECharts | null = null
let observer: ResizeObserver | null = null
let hasRendered = false

function render() {
  if (!chart) return
  if (!hasRendered) {
    chart.setOption(props.option, true)
    hasRendered = true
    return
  }
  const nextOption: EChartsOption = props.animateUpdate
    ? props.option
    : { ...props.option, animation: false }
  chart.setOption(nextOption, true)
}

onMounted(() => {
  if (!element.value) return
  chart = echarts.init(element.value)
  render()
  // 监听容器尺寸变化（侧栏折叠、窗口缩放、投屏全屏切换），避免画布拉伸错位
  observer = new ResizeObserver(() => chart?.resize())
  observer.observe(element.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  observer?.disconnect()
  observer = null
  chart?.dispose()
  chart = null
  hasRendered = false
})
</script>

<template>
  <div ref="element" :style="{ width: '100%', height: height || '320px' }" />
</template>
