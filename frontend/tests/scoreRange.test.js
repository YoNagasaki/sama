import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import { collectScores } from '../src/utils/scoreExcel.js'

const source = readFileSync(new URL('../src/views/admin/ScoreManage.vue', import.meta.url), 'utf8')

function mount(fetchPage = async () => ({ records: [], total: 0 })) {
  const calls = { requests: [], warnings: [], downloads: [] }
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    computed: getter => ({ get value() { return getter() } }),
    onMounted() {},
    useRoute: () => ({ query: {} }),
    useUserStore: () => ({ roleId: 2 }),
    ElMessage: {
      warning: message => calls.warnings.push(message),
      info() {}, success() {}, error() {}
    },
    ElMessageBox: {},
    pageScores: async filters => {
      calls.requests.push({ ...filters })
      return fetchPage(filters)
    },
    excelUtils: {
      collectScores,
      downloadScores: async records => calls.downloads.push(records)
    },
    listCourses: async () => [], listMyCourses: async () => [],
    listClasses: async () => [], listStudents: async () => []
  }
  const code = script.replace(/^import .*$/gm, '')
    .replace("await import('@/utils/scoreExcel')", 'await Promise.resolve(excelUtils)')
  vm.runInNewContext(`${code}\nglobalThis.page = { query, scoreFilters, load, search, resetQuery, exportExcel, rows, total }`, context)
  return { ...context.page, calls }
}

test('空区间、单端点、正常区间和相等区间均可查询，0 不会丢失', async () => {
  const page = mount()
  const cases = [
    [null, null, null, null],
    ['60', null, 60, null],
    [null, '100', null, 100],
    ['60', '100', 60, 100],
    ['0', '0', 0, 0],
    [0, 0, 0, 0],
    ['60', '60', 60, 60],
    ['', ' ', null, null]
  ]
  for (const [minimum, maximum, expectedMin, expectedMax] of cases) {
    page.query.minScore = minimum
    page.query.maxScore = maximum
    await page.load()
    const request = page.calls.requests.at(-1)
    assert.equal(request.minScore, expectedMin)
    assert.equal(request.maxScore, expectedMax)
  }
  assert.equal(page.calls.requests.length, cases.length)
  assert.equal(page.calls.warnings.length, 0)
  assert.match(source, /<el-input\s+v-model="query\.minScore"/)
  assert.match(source, /<el-input\s+v-model="query\.maxScore"/)
})

test('倒置、负数、超过 100、非法数字和无穷大均提示且不查询', async () => {
  const page = mount()
  const invalid = [
    ['80', '60'], ['-1', null], [null, '101'], ['abc', null],
    [Number.NaN, null], [null, Number.POSITIVE_INFINITY], ['1e2', null]
  ]
  for (const [minimum, maximum] of invalid) {
    page.query.minScore = minimum
    page.query.maxScore = maximum
    await page.load()
  }
  assert.equal(page.calls.requests.length, 0)
  assert.equal(page.calls.warnings.length, invalid.length)
  assert.match(page.calls.warnings[0], /最低分不能高于最高分/)
})

test('搜索回第一页，重置清空区间并保留每页条数', async () => {
  const page = mount()
  Object.assign(page.query, { page: 4, size: 20, keyword: '测试', className: '一班', courseName: '数学', minScore: '0', maxScore: '100' })
  page.search()
  await new Promise(resolve => setImmediate(resolve))
  assert.equal(page.calls.requests.at(-1).page, 1)
  assert.equal(page.calls.requests.at(-1).minScore, 0)
  assert.equal(page.calls.requests.at(-1).maxScore, 100)
  assert.equal(page.calls.requests.at(-1).keyword, '测试')
  page.resetQuery()
  await new Promise(resolve => setImmediate(resolve))
  assert.equal(page.calls.requests.at(-1).page, 1)
  assert.equal(page.calls.requests.at(-1).size, 20)
  assert.equal(page.calls.requests.at(-1).keyword, '')
  assert.equal(page.calls.requests.at(-1).minScore, null)
  assert.equal(page.calls.requests.at(-1).maxScore, null)
})

test('导出与查询使用同一校验，合法零分条件从第一页导出全部记录', async () => {
  const all = Array.from({ length: 205 }, (_, scoreId) => ({ scoreId }))
  const page = mount(async ({ page, size }) => ({ total: all.length, records: all.slice((page - 1) * size, page * size) }))
  Object.assign(page.query, { page: 3, size: 10, minScore: '0', maxScore: '0' })
  await page.exportExcel()
  assert.equal(page.calls.downloads.length, 1)
  assert.equal(page.calls.downloads[0].length, 205)
  assert.equal(page.calls.requests[0].page, 1)
  assert.equal(page.calls.requests[0].minScore, 0)
  assert.equal(page.calls.requests[0].maxScore, 0)
  page.query.minScore = '-1'
  await page.exportExcel()
  assert.equal(page.calls.downloads.length, 1)
  assert.equal(page.calls.requests.length, 3)
  assert.equal(page.calls.warnings.length, 1)
})
