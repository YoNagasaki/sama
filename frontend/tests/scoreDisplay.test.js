import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import asyncValidator from 'async-validator'
import { scoreNumber, formatScore, scoreLevel, scoreTagType, fixed } from '../src/utils/format.js'

const Schema = asyncValidator.default
const readView = path => readFileSync(new URL(path, import.meta.url), 'utf8')

test('未录入、异常和真实零分分开显示，等级边界正确', () => {
  for (const value of [null, undefined, '', '   ']) {
    assert.equal(scoreNumber(value), null)
    assert.equal(formatScore(value), '未录入')
    assert.equal(scoreLevel(value), '未录入')
    assert.equal(scoreTagType(value), 'info')
  }
  for (const value of ['abc', NaN, Infinity, -1, 101, '59.999']) {
    assert.ok(Number.isNaN(scoreNumber(value)))
    assert.equal(formatScore(value), '异常数据')
    assert.equal(scoreLevel(value), '异常数据')
    assert.equal(scoreTagType(value), 'info')
  }
  for (const value of [0, '0', ' 0 ']) {
    assert.equal(formatScore(value), '0.00')
    assert.equal(scoreLevel(value), '不及格')
    assert.equal(scoreTagType(value), 'danger')
  }
  assert.deepEqual([59.99, 60, 70, 80, 90, 100].map(scoreLevel),
    ['不及格', '及格', '中等', '良好', '优秀', '优秀'])
  assert.equal(formatScore(59.99), '59.99')
  assert.equal(fixed(null), '0.00') // 统计卡片共用的 fixed 保持原行为
})

function scorePage(calls) {
  const source = readView('../src/views/admin/ScoreManage.vue')
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  const context = {
    ref: value => ({ value }), reactive: value => value,
    computed: getter => ({ get value() { return getter() } }),
    onMounted() {}, useRoute: () => ({ query: {} }), useUserStore: () => ({ roleId: 2 }),
    ElMessage: { warning() {}, success() {}, error() {}, info() {} }, ElMessageBox: {},
    pageScores: async () => ({ records: [], total: 0 }),
    createScore: async payload => calls.push({ kind: 'create', payload }),
    updateScore: async (id, payload) => calls.push({ kind: 'update', id, payload }),
    deleteScore: async () => {}, listStudents: async () => [],
    listCourses: async () => [], listMyCourses: async () => [], listClasses: async () => [],
    scoreNumber, formatScore, scoreLevel, scoreTagType
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { form, rules, formRef, openEdit, openCreate, submit, scoreClass }`, context)
  context.page.formRef.value = { validate: () => new Schema(context.page.rules).validate(context.page.form) }
  return { ...context.page, source }
}

test('单条成绩保留两位小数，非法精度不静默舍入或提交', async () => {
  const calls = []
  const page = scorePage(calls)
  page.openEdit({ scoreId: 7, stuNum: '001', courseName: '数学', scoreGrade: 59.99 })
  assert.equal(page.form.scoreGrade, '59.99')
  await page.submit()
  assert.equal(calls[0].payload.scoreGrade, '59.99')
  assert.equal(calls[0].kind, 'update')

  page.openCreate()
  Object.assign(page.form, { stuNum: '001', courseName: '数学' })
  for (const grade of [null, '', '-1', '101', '59.999', 'abc', 'Infinity']) {
    page.form.scoreGrade = grade
    await page.submit()
  }
  assert.equal(calls.length, 1)
  page.form.scoreGrade = '0'
  await page.submit()
  assert.equal(calls.length, 2)
  assert.equal(calls[1].payload.scoreGrade, '0')
  assert.match(page.source, /<el-input v-model="form\.scoreGrade"/)
})

test('成绩管理与个人成绩不会把空值标成不及格', () => {
  const page = scorePage([])
  for (const value of [null, '', 'abc', NaN, Infinity]) assert.equal(page.scoreClass(value), '')
  assert.equal(page.scoreClass(0), 'failed')
  assert.equal(page.scoreClass(90), 'excellent')
})

test('个人成绩图表把未录入和异常值留空，真实零分仍绘制', () => {
  const source = readView('../src/views/student/MyScore.vue')
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  const options = []
  const chart = { clear() {}, setOption: option => options.push(option), resize() {}, dispose() {} }
  const context = {
    ref: value => ({ value }), reactive: value => value,
    computed: getter => ({ get value() { return getter() } }), watch() {},
    onMounted() {}, onBeforeUnmount() {}, nextTick: async () => {},
    useUserStore: () => ({ userName: '测试', userNum: '001' }),
    echarts: { init: () => chart },
    getMyScores: async () => {}, getMyStudent: async () => {},
    scoreNumber, formatScore, scoreLevel, scoreTagType, fixed,
    window: { addEventListener() {}, removeEventListener() {} }
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { scores, chartRef, renderChart, scoreClass }`, context)
  const page = context.page
  page.chartRef.value = {}
  page.scores.value = [null, 0, '', NaN, Infinity, 59.99, 'abc'].map((scoreGrade, i) => ({ courseName: `课程${i}`, scoreGrade }))
  page.renderChart()
  assert.deepEqual(Array.from(options[0].series[0].data), [null, 0, null, null, null, 59.99, null])
  assert.equal(page.scoreClass(null), '')
  assert.equal(page.scoreClass(0), 'failed')
})

test('批量录入保留空白与真实零分语义，异常原成绩阻止保存', () => {
  const source = readView('../src/views/teacher/BatchScore.vue')
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  const context = {
    ref: value => ({ value }), computed: getter => ({ get value() { return getter() } }),
    onMounted() {}, onUnmounted() {}, onBeforeRouteLeave() {},
    useRoute: () => ({ query: {} }), useUserStore: () => ({ roleId: 2 }),
    scoreNumber, formatScore
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { rows, status, counts, changes, restore }`, context)
  const page = context.page
  assert.equal(page.status({ draft: '', scoreGrade: null }), 'empty')
  assert.equal(page.status({ draft: '0', scoreGrade: null }), 'add')
  assert.equal(page.status({ draft: '0', scoreGrade: 0 }), 'same')
  assert.equal(page.status({ draft: '0', scoreGrade: '0' }), 'same')
  assert.equal(page.status({ draft: '', scoreGrade: 0 }), 'skip')
  assert.equal(page.status({ draft: '', scoreGrade: '  ' }), 'empty')
  assert.equal(page.status({ draft: '', scoreGrade: 'abc' }), 'invalid')
  page.rows.value = [{ stuNum: '001', draft: '', scoreGrade: null }, { stuNum: '002', draft: '0', scoreGrade: null }]
  assert.equal(page.counts.value.empty, 1)
  assert.equal(page.counts.value.add, 1)
  assert.deepEqual(Array.from(page.changes.value, row => row.stuNum), ['002'])
})
