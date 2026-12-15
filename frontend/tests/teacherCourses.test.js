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
    courses, keyword, filteredCourses, totalCredit, totalHours, loading, enterScore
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
  assert.match(source, /v-for="course in filteredCourses"/)
  assert.match(source, /匹配 \{\{ filteredCourses\.length \}\} 门课程/)
  assert.match(source, /description="暂无授课课程/)
  assert.match(source, /description="没有匹配的课程"/)
  assert.match(source, /path: '\/teacher\/score\/batch'/)
})
