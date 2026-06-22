<template>
  <section class="panel chart-panel">
    <div class="panel-title">
      <h2>{{ title }}</h2>
      <slot name="actions" />
    </div>
    <div ref="chartEl" class="chart"></div>
  </section>
</template>

<script setup>
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  title: { type: String, required: true },
  option: { type: Object, required: true }
})

const chartEl = ref(null)
let chart = null

const axisTheme = {
  axisLine: { lineStyle: { color: 'rgba(77, 151, 255, 0.38)' } },
  axisTick: { lineStyle: { color: 'rgba(77, 151, 255, 0.28)' } },
  axisLabel: { color: '#42648a' },
  splitLine: { lineStyle: { color: 'rgba(155, 207, 255, 0.24)' } }
}

const baseOption = {
  color: ['#1f7aff', '#4aa3ff', '#66d9ff', '#8bb8ff', '#2fd0c8', '#7c9cff'],
  backgroundColor: 'transparent',
  textStyle: {
    color: '#27486f'
  },
  tooltip: {
    trigger: 'item',
    backgroundColor: 'rgba(232, 245, 255, 0.82)',
    borderColor: 'rgba(135, 197, 255, 0.58)',
    borderWidth: 1,
    textStyle: { color: '#0b2a58' },
    extraCssText: 'backdrop-filter: blur(12px); border-radius: 8px; box-shadow: 0 12px 28px rgba(31,122,255,.16);'
  },
  grid: {
    left: 34,
    right: 22,
    top: 32,
    bottom: 32,
    containLabel: true
  },
  legend: {
    textStyle: { color: '#42648a' }
  }
}

function isPlainObject(value) {
  return Object.prototype.toString.call(value) === '[object Object]'
}

function mergeDeep(base, override) {
  // 关键修复：如果override是null，直接返回null覆盖base
  if (override === null) return null
  if (!isPlainObject(base)) return override === undefined ? base : override
  const output = { ...base }
  if (!isPlainObject(override)) return output
  Object.keys(override).forEach((key) => {
    output[key] = isPlainObject(output[key]) && isPlainObject(override[key])
      ? mergeDeep(output[key], override[key])
      : override[key]
  })
  return output
}

function mergeAxis(axis) {
  if (!axis) return undefined
  if (Array.isArray(axis)) {
    return axis.map((item) => mergeDeep(axisTheme, item))
  }
  return mergeDeep(axisTheme, axis)
}

// 核心新增：自动识别图表类型并调整配置
function adaptOptionForChartType(option) {
  // 检查是否包含graph类型的系列
  const hasGraphSeries = option.series && (
    (Array.isArray(option.series) && option.series.some(s => s.type === 'graph')) ||
    option.series.type === 'graph'
  )

  if (hasGraphSeries) {
    // 对graph图谱自动移除不兼容的配置
    return {
      ...option,
      grid: null, // 移除网格，让图谱占满整个容器
      legend: null, // 移除图例，graph不需要图例
      // 自动添加graph专属的主题优化
      tooltip: {
        ...option.tooltip,
        trigger: 'item'
      }
    }
  }

  return option
}

function themedOption(option) {
  // 第一步：先根据图表类型适配基础配置
  const adaptedOption = adaptOptionForChartType(option)
  // 第二步：合并通用主题
  const merged = mergeDeep(baseOption, adaptedOption)
  // 第三步：合并坐标轴主题（仅对非graph图表生效）
  if (adaptedOption.grid !== null) {
    merged.xAxis = mergeAxis(option.xAxis)
    merged.yAxis = mergeAxis(option.yAxis)
  }
  return merged
}

function render() {
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)
  chart.setOption(themedOption(props.option), true)
}

function resize() {
  if (chart) chart.resize()
}

onMounted(() => {
  render()
  window.addEventListener('resize', resize)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  if (chart) chart.dispose()
})
</script>

<style scoped>
/* 保留你原有的样式不变 */
.panel {
  position: relative;
  overflow: hidden;
  margin-bottom: 24rpx;
  padding: 28rpx;
  background: rgba(219, 240, 250, 0.62);
  border: 1rpx solid rgba(255, 255, 255, 0.74);
  border-radius: 12rpx;
  box-shadow: 0 18rpx 52rpx rgba(16, 83, 172, 0.14);
  -webkit-backdrop-filter: blur(28rpx);
  backdrop-filter: blur(28rpx);
}

.panel-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16rpx;
}

.panel-title h2 {
  margin: 0;
  font-size: 28rpx;
  font-weight: 600;
  color: #071b3a;
}

.chart {
  width: 100%;
  height: 350px;
}
</style>