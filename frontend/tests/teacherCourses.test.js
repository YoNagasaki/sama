import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const source = readFileSync(new URL('../src/views/teacher/MyCourses.vue', import.meta.url), 'utf8')
const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]

function page(items = []) {
  let mounted
  let requests = 0
  const routes = []
  const context = {
    ref: value => ({ value }),
    computed: getter => ({ get value() { return getter() } }),
    onMounted: callback => { mounted = callback },
    useRouter: () => ({ push: route => routes.push(route) }),
    useUserStore: () => ({ userName: '测试教师', userNum: '0001' }),
    listMyCourses: async () => { requests++; return items },
    formatDate: value => value
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = {
    courses, keyword, filteredCourses, sortOrder, displayCourses, totalCredit, totalHours, loading, enterScore
  }`, context)
  return { ...context.page, mounted, routes, get requests() { return requests } }
}

const courses = [
  { courseId: 1, courseName: '高等数学', courseCredit: 4, courseHours: 64 },
  { courseId: 2, courseName: 'Web开发', courseCredit: 3, courseHours: 48 },
  { courseId: 3, courseName: 'web安全', courseCredit: 2, courseHours: 32 }
]

test('课程关键词支持中文、英文大小写和首尾空格，原始列表与汇总不变', async () => {
  const p = page(courses)
  await p.mounted()
  assert.deepEqual(Array.from(p.filteredCourses.value, item => item.courseId), [1, 2, 3])
  p.keyword.value = ' 数学 '
  assert.deepEqual(Array.from(p.filteredCourses.value, item => item.courseId), [1])
  p.keyword.value = ' WEB '
  assert.deepEqual(Array.from(p.filteredCourses.value, item => item.courseId), [2, 3])
  p.keyword.value = '不存在'
  assert.equal(p.filteredCourses.value.length, 0)
  p.keyword.value = '   '
  assert.deepEqual(Array.from(p.filteredCourses.value, item => item.courseId), [1, 2, 3])
  assert.equal(p.totalCredit.value, 9)
  assert.equal(p.totalHours.value, 144)
  assert.deepEqual(Array.from(p.courses.value, item => item.courseId), [1, 2, 3])
  assert.equal(p.requests, 1)
})

test('搜索结果仍可按原课程进入成绩页，空列表与无匹配有不同提示', async () => {
  const p = page(courses)
  await p.mounted()
  p.keyword.value = 'Web开发'
  p.enterScore(p.filteredCourses.value[0])
  assert.deepEqual(JSON.parse(JSON.stringify(p.routes[0])),
    { path: '/teacher/score', query: { course: 'Web开发' } })
  assert.match(source, /v-for="course in displayCourses"/)
  assert.match(source, /匹配 \{\{ filteredCourses\.length \}\} 门课程/)
  assert.match(source, /description="暂无授课课程/)
  assert.match(source, /description="没有匹配的课程"/)
  assert.match(source, /path: '\/teacher\/score\/batch'/)
})

test('课程名称与学分按升降序排列，数值学分和同分次级顺序稳定', async () => {
  const items = [
    { courseId: 1, courseName: '数学', courseCredit: '10' },
    { courseId: 2, courseName: '英语', courseCredit: 2 },
    { courseId: 3, courseName: '计算机', courseCredit: 2 },
    { courseId: 4, courseName: '数学', courseCredit: 2 },
    { courseId: 5, courseName: '异常', courseCredit: null }
  ]
  const p = page(items)
  await p.mounted()
  const ids = () => Array.from(p.displayCourses.value, course => course.courseId)
  assert.deepEqual(ids(), [1, 2, 3, 4, 5])
  p.sortOrder.value = 'nameAsc'
  assert.deepEqual(ids(), [3, 1, 4, 5, 2])
  p.sortOrder.value = 'nameDesc'
  assert.deepEqual(ids(), [2, 5, 1, 4, 3])
  p.sortOrder.value = 'creditAsc'
  assert.deepEqual(ids(), [3, 4, 2, 1, 5])
  p.sortOrder.value = 'creditDesc'
  assert.deepEqual(ids(), [1, 3, 4, 2, 5])
  assert.deepEqual(Array.from(p.courses.value, course => course.courseId), [1, 2, 3, 4, 5])
})

test('日期升降序均将缺失和无效日期放末尾，同日期按名称和原索引排序', async () => {
  const p = page([
    { courseId: 1, courseName: '乙', courseDate: '2026-02-01' },
    { courseId: 2, courseName: '甲', courseDate: '2025-12-31' },
    { courseId: 3, courseName: '乙', courseDate: '2025-12-31' },
    { courseId: 4, courseName: '甲', courseDate: '2026-02-30' },
    { courseId: 5, courseName: '甲', courseDate: null },
    { courseId: 6, courseName: '乙', courseDate: '2025-12-31' }
  ])
  await p.mounted()
  const ids = () => Array.from(p.displayCourses.value, course => course.courseId)
  p.sortOrder.value = 'dateAsc'
  assert.deepEqual(ids(), [2, 3, 6, 1, 4, 5])
  p.sortOrder.value = 'dateDesc'
  assert.deepEqual(ids(), [1, 2, 3, 6, 4, 5])
  assert.match(source, /value="dateAsc"/)
  assert.match(source, /value="dateDesc"/)
})

test('搜索与排序叠加只改变卡片顺序，不发起新请求或更改总计', async () => {
  const p = page(courses)
  await p.mounted()
  p.keyword.value = 'web'
  p.sortOrder.value = 'creditAsc'
  assert.deepEqual(Array.from(p.displayCourses.value, course => course.courseId), [3, 2])
  assert.equal(p.totalCredit.value, 9)
  assert.equal(p.totalHours.value, 144)
  p.keyword.value = '不存在'
  assert.equal(p.displayCourses.value.length, 0)
  p.keyword.value = ''
  p.sortOrder.value = 'default'
  assert.deepEqual(Array.from(p.displayCourses.value, course => course.courseId), [1, 2, 3])
  assert.equal(p.requests, 1)
})

test('空列表与单门课程切换所有排序选项都能正常展示', async () => {
  for (const items of [[], [{ courseId: 7, courseName: '单门课程', courseCredit: 3, courseDate: '2026-12-16' }]]) {
    const p = page(items)
    await p.mounted()
    for (const order of ['default', 'nameAsc', 'nameDesc', 'creditAsc', 'creditDesc', 'dateAsc', 'dateDesc']) {
      p.sortOrder.value = order
      assert.deepEqual(Array.from(p.displayCourses.value, course => course.courseId), items.map(course => course.courseId))
    }
    assert.equal(p.requests, 1)
  }
})
