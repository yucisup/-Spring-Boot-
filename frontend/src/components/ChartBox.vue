<template>
  <div ref="chartRef" :style="{ width: '100%', height }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '320px' },
  animateUpdates: Boolean
})

const chartRef = ref(null)
let chart = null
let observer = null

function render() {
  if (!chartRef.value?.clientWidth) return
  if (!chart) chart = echarts.init(chartRef.value)
  chart.setOption(props.option, props.animateUpdates ? { replaceMerge: ['series'] } : { notMerge: true })
}

function resize() {
  if (chart) chart.resize()
  else render()
}

onMounted(() => {
  render()
  observer = new ResizeObserver(resize)
  observer.observe(chartRef.value)
})

onBeforeUnmount(() => {
  observer?.disconnect()
  if (chart) {
    chart.dispose()
    chart = null
  }
})

watch(
  () => props.option,
  () => nextTick(render),
  { deep: true }
)
</script>
