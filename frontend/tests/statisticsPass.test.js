import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const source = readFileSync(new URL('../src/views/admin/Statistics.vue', import.meta.url), 'utf8')
const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]

function page() {
  const context = {
    ref: value => ({ value }), reactive: value => value,
    onMounted() {}, onBeforeUnmount() {}, nextTick: async () => {},
    useUserStore: () => ({ roleId: 2 }),
    echarts: { init: () => ({}) },
    getStatistics: async () => {}, listClasses: async () => [], listCourses: async () => [], listMyCourses: async () => []
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { allPassed }`, context)
  return context.page
}

test('平均分高但有不及格不能标记全部及格，空数据和零分也不能', () => {
  const { allPassed } = page()
  assert.equal(allPassed({ avgScore: 70, minScore: 50, courseCount: 2 }), false)
  assert.equal(allPassed({ avgScore: 80, minScore: 60, courseCount: 2 }), true)
  assert.equal(allPassed({ avgScore: 0, minScore: 0, courseCount: 1 }), false)
  assert.equal(allPassed({ avgScore: 90, minScore: 90, courseCount: 0 }), false)
  assert.match(source, /同分按学号升序，展示前 100 名/)
  assert.match(source, /当前范围已录入成绩全部及格/)
})
