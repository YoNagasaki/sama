import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import asyncValidator from 'async-validator'
import { formatDate, localDate } from '../src/utils/format.js'

const Schema = asyncValidator.default
const source = readFileSync(new URL('../src/views/admin/CourseManage.vue', import.meta.url), 'utf8')

function mount(calls, date = localDate) {
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    onMounted() {},
    ElMessage: { success() {} },
    ElMessageBox: { confirm: async () => {} },
    pageCourses: async () => ({ records: [], total: 0 }),
    createCourse: async data => { calls.push({ kind: 'create', data }) },
    updateCourse: async (id, data) => { calls.push({ kind: 'update', id, data }) },
    deleteCourse: async () => {},
    listTeachers: async () => [],
    formatDate,
    localDate: date
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { form, rules, formRef, editing, openCreate, openEdit, submit }`, context)
  context.page.formRef.value = { validate: () => new Schema(context.page.rules).validate(context.page.form) }
  return context.page
}

function validForm(page) {
  Object.assign(page.form, {
    courseName: '测试课程', courseCredit: 3, courseHours: 60,
    courseTeacher: '测试教师', courseDate: '2026-12-16'
  })
}

test('本地凌晨的日期按本地日历计算，新增表单使用该日期', () => {
  const originalTimezone = process.env.TZ
  process.env.TZ = 'Asia/Shanghai'
  try {
    const instant = new Date('2026-12-15T16:30:00Z')
    assert.equal(instant.toISOString().slice(0, 10), '2026-12-15')
    assert.equal(localDate(instant), '2026-12-16')
    const page = mount([], () => localDate(instant))
    page.openCreate()
    assert.equal(page.form.courseDate, '2026-12-16')
    assert.equal(page.form.courseCredit, 3)
    assert.equal(page.form.courseHours, 60)
  } finally {
    if (originalTimezone === undefined) delete process.env.TZ
    else process.env.TZ = originalTimezone
  }
})

test('有效课程可新增和修改，编辑时保留原开课日期', async () => {
  const calls = []
  const page = mount(calls)
  page.openCreate()
  validForm(page)
  await page.submit()

  page.openEdit({ courseId: 7, ...page.form, courseDate: '2024-04-03T00:00:00' })
  assert.equal(page.form.courseDate, '2024-04-03')
  page.form.courseName = '修改后的课程'
  await page.submit()

  assert.equal(calls.length, 2)
  assert.equal(calls[0].kind, 'create')
  assert.equal(calls[0].data.courseDate, '2026-12-16')
  assert.equal(calls[1].kind, 'update')
  assert.equal(calls[1].id, 7)
  assert.equal(calls[1].data.courseDate, '2024-04-03')
  assert.equal(calls[1].data.courseName, '修改后的课程')
})

test('空白、过长和越界字段在表单项被拒绝且不发保存请求', async () => {
  const calls = []
  const page = mount(calls)
  const invalid = [
    ['courseName', ''], ['courseName', '   '], ['courseName', '课'.repeat(51)],
    ['courseCredit', 0], ['courseCredit', 21], ['courseCredit', 1.5], ['courseCredit', null],
    ['courseHours', 0], ['courseHours', 501], ['courseHours', 1.5], ['courseHours', null],
    ['courseTeacher', ''], ['courseTeacher', '  '], ['courseTeacher', '师'.repeat(31)],
    ['courseDate', ''], ['courseDate', '2026-02-30'], ['courseDate', '2026-2-3'],
    ['courseDate', 'not-a-date']
  ]
  for (const [field, value] of invalid) {
    validForm(page)
    page.form[field] = value
    await assert.rejects(new Schema(page.rules).validate(page.form), error => Boolean(error.fields?.[field]), `${field}=${value}`)
    await page.submit()
  }
  assert.equal(calls.length, 0)
})

test('字段边界和有效闰年日期可保存', async () => {
  const calls = []
  const page = mount(calls)
  page.openCreate()
  Object.assign(page.form, {
    courseName: '课'.repeat(50), courseCredit: 20, courseHours: 500,
    courseTeacher: '师'.repeat(30), courseDate: '2024-02-29'
  })
  await page.submit()
  assert.equal(calls.length, 1)
  assert.equal(calls[0].data.courseDate, '2024-02-29')
})
