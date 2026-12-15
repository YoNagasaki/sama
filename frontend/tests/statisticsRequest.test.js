import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const source = readFileSync(new URL('../src/views/admin/Statistics.vue', import.meta.url), 'utf8')
const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]

function deferred() {
  let resolve, reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}

function setup({ roleId = 2, nextTick = async () => {} } = {}) {
  const requests = []
  const charts = []
  const listeners = new Map()
  const hooks = {}
  const context = {
    ref: value => ({ value }), reactive: value => value, nextTick,
    onMounted: callback => { hooks.mount = callback },
    onBeforeUnmount: callback => { hooks.unmount = callback },
    window: {
      addEventListener: (name, callback) => listeners.set(name, callback),
      removeEventListener: name => listeners.delete(name)
    },
    useUserStore: () => ({ roleId }),
    echarts: {
      init: () => {
        const chart = { options: [], clears: 0, disposed: false,
          setOption(option) { this.options.push(option) },
          clear() { this.clears++ }, resize() {}, dispose() { this.disposed = true }
        }
        charts.push(chart)
        return chart
      },
      graphic: { LinearGradient: class {} }
    },
    getStatistics: query => {
      const task = deferred()
      requests.push({ query, ...task })
      return task.promise
    },
    listClasses: async () => ['一班'],
    listCourses: async () => [{ courseName: '公开课程' }],
    listMyCourses: async () => [{ courseName: '教师课程' }]
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { load, resetFilters, filters, data, loading, error, hasLoaded, classOptions, courseOptions, barRef, pieRef }`, context)
  context.page.barRef.value = {}
  context.page.pieRef.value = {}
  return { ...context.page, requests, charts, hooks, listeners }
}

function result(name, grade = 80) {
  return {
    summary: { total: 1, avgScore: grade, maxScore: grade, minScore: grade, passRate: 100 },
    distribution: [{ name: '及格', count: 1 }],
    courseStats: [{ courseName: name, avgScore: grade }],
    classStats: [], studentTotals: []
  }
}

test('第二次查询先返回时，旧数据和旧图表不能覆盖最新结果', async () => {
  const page = setup()
  const first = page.load()
  page.filters.courseName = '新课程'
  const second = page.load()
  assert.equal(page.requests[0].query.courseName, '')
  assert.equal(page.requests[1].query.courseName, '新课程')
  page.requests[1].resolve(result('新课程'))
  await second
  assert.equal(page.data.courseStats[0].courseName, '新课程')
  assert.equal(page.charts[0].options.at(-1).xAxis.data[0], '新课程')
  page.requests[0].resolve(result('旧课程'))
  await first
  assert.equal(page.data.courseStats[0].courseName, '新课程')
  assert.equal(page.charts[0].options.at(-1).xAxis.data[0], '新课程')
})

test('旧请求先结束时不结束最新请求的加载状态', async () => {
  const page = setup()
  const first = page.load()
  const second = page.load()
  page.requests[0].resolve(result('旧课程'))
  await first
  assert.equal(page.loading.value, true)
  assert.equal(page.charts.length, 0)
  page.requests[1].resolve(result('新课程'))
  await second
  assert.equal(page.loading.value, false)
  assert.equal(page.data.courseStats[0].courseName, '新课程')
})

test('查询失败清除旧结果并显示错误，重试和空数据正常', async () => {
  const page = setup()
  const first = page.load()
  page.requests[0].resolve(result('旧课程'))
  await first
  const failed = page.load()
  assert.equal(page.data.summary.total, 0)
  assert.ok(page.charts.every(chart => chart.clears > 0))
  page.requests[1].reject(new Error('网络失败'))
  await failed
  assert.match(page.error.value, /失败.*重试/)
  assert.equal(page.loading.value, false)
  const retry = page.load()
  page.requests[2].resolve({ summary: { total: 0 }, distribution: [], courseStats: [], classStats: [], studentTotals: [] })
  await retry
  assert.equal(page.error.value, '')
  assert.equal(page.hasLoaded.value, true)
  assert.equal(page.charts[0].options.at(-1).title.text, '暂无统计数据')
})

test('重置筛选提交默认条件；初次失败仍加载教师课程筛选项', async () => {
  const page = setup({ roleId: 1 })
  const mounted = page.hooks.mount()
  page.requests[0].reject(new Error('统计失败'))
  await mounted
  assert.equal(page.classOptions.value[0], '一班')
  assert.equal(page.courseOptions.value[0].courseName, '教师课程')
  assert.equal(page.listeners.has('resize'), true)
  page.filters.className = '一班'
  page.filters.courseName = '教师课程'
  page.resetFilters()
  assert.equal(page.requests[1].query.className, '')
  assert.equal(page.requests[1].query.courseName, '')
  page.requests[1].resolve(result('重试课程'))
  await new Promise(resolve => setImmediate(resolve))
  assert.equal(page.data.courseStats[0].courseName, '重试课程')
  page.hooks.unmount()
  assert.equal(page.listeners.has('resize'), false)
})

test('页面卸载后，等待中的请求不能重新创建图表或监听器', async () => {
  const tick = deferred()
  const page = setup({ nextTick: () => tick.promise })
  const mounted = page.hooks.mount()
  await mounted
  const loading = page.load()
  page.requests[1].resolve(result('已过期'))
  await Promise.resolve()
  page.hooks.unmount()
  tick.resolve()
  await loading
  assert.equal(page.charts.length, 0)
  assert.equal(page.listeners.has('resize'), false)
})
