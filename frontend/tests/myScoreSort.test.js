import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import { scoreNumber, formatScore, scoreLevel, scoreTagType, fixed } from '../src/utils/format.js'

const source = readFileSync(new URL('../src/views/student/MyScore.vue', import.meta.url), 'utf8')
const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
const sample = [
  { courseName: 'C', scoreGrade: 60 }, { courseName: 'B', scoreGrade: 90 },
  { courseName: 'A', scoreGrade: 90 }, { courseName: 'Z', scoreGrade: 0 },
  { courseName: 'D', scoreGrade: null }, { courseName: 'E', scoreGrade: '异常' },
  { courseName: 'F', scoreGrade: 60 }
]

function setup(rows = sample) {
  let onSort = () => {}
  let fetchCount = 0
  let mounted = () => {}
  const options = []
  const chart = { clear() {}, setOption: option => options.push(option), resize() {}, dispose() {} }
  const context = {
    ref: value => ({ value }), reactive: value => value,
    computed: getter => ({ get value() { return getter() } }),
    watch: (_source, callback) => { onSort = callback },
    onMounted: callback => { mounted = callback }, onBeforeUnmount() {},
    nextTick: async () => {},
    useUserStore: () => ({ userName: '合成学生', userNum: '001' }),
    echarts: { init: () => chart },
    getMyScores: async () => {
      fetchCount++
      return { list: rows, summary: { total: 5, avgScore: 60, maxScore: 90, minScore: 0, passRate: 80 } }
    },
    getMyStudent: async () => ({}),
    scoreNumber, formatScore, scoreLevel, scoreTagType, fixed,
    window: { addEventListener() {}, removeEventListener() {} }
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { scores, sortedScores, sortMode, summary, chartRef, renderChart }`, context)
  context.page.chartRef.value = {}
  return { ...context.page, options, mount: () => mounted(), sort: mode => { context.page.sortMode.value = mode; onSort() }, fetchCount: () => fetchCount }
}

function names(rows) {
  return Array.from(rows, row => row.courseName)
}

test('默认、升序、降序和课程名称排序；零分参与比较，空值和异常放末尾', () => {
  const page = setup()
  page.scores.value = sample
  assert.deepEqual(names(page.sortedScores.value), ['C', 'B', 'A', 'Z', 'D', 'E', 'F'])
  page.sort('desc')
  assert.deepEqual(names(page.sortedScores.value), ['A', 'B', 'C', 'F', 'Z', 'D', 'E'])
  page.sort('asc')
  assert.deepEqual(names(page.sortedScores.value), ['Z', 'C', 'F', 'A', 'B', 'D', 'E'])
  page.sort('course')
  assert.deepEqual(names(page.sortedScores.value), ['A', 'B', 'C', 'D', 'E', 'F', 'Z'])
  assert.deepEqual(names(sample), ['C', 'B', 'A', 'Z', 'D', 'E', 'F'])
  assert.notEqual(page.sortedScores.value, sample)
})

test('切换排序同步更新表格和柱状图，不重新取数或改变统计指标', async () => {
  const page = setup()
  await page.mount()
  const summary = JSON.stringify(page.summary)
  assert.equal(page.fetchCount(), 1)
  page.sort('asc')
  const chartOrder = page.options.at(-1).xAxis.data
  assert.deepEqual(Array.from(chartOrder), names(page.sortedScores.value))
  assert.deepEqual(Array.from(page.options.at(-1).series[0].data), [0, 60, 60, 90, 90, null, null])
  assert.equal(page.fetchCount(), 1)
  assert.equal(JSON.stringify(page.summary), summary)
  assert.match(source, /:data="sortedScores"/)
  assert.match(source, /成绩从高到低/)
})

test('空数据和单条零分也能安全排序并显示图表', () => {
  const page = setup([])
  page.scores.value = []
  page.sort('asc')
  assert.deepEqual(names(page.sortedScores.value), [])
  assert.equal(page.options.at(-1).title.text, '暂无成绩数据')
  page.scores.value = [{ courseName: '唯一课程', scoreGrade: '0' }]
  page.sort('desc')
  assert.deepEqual(names(page.sortedScores.value), ['唯一课程'])
  assert.deepEqual(Array.from(page.options.at(-1).series[0].data), [0])
})
