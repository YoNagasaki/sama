import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import asyncValidator from 'async-validator'

const Schema = asyncValidator.default

const source = readFileSync(new URL('../src/views/admin/TeacherManage.vue', import.meta.url), 'utf8')

function mount(calls) {
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    onMounted() {},
    ElMessage: { success() {} },
    ElMessageBox: { confirm: async () => {} },
    pageTeachers: async () => ({ records: [], total: 0 }),
    createTeacher: async data => { calls.push({ kind: 'create', data }) },
    updateTeacher: async (id, data) => { calls.push({ kind: 'update', id, data }) },
    deleteTeacher: async () => {}
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { form, rules, formRef, editing, openCreate, openEdit, submit }`, context)
  // vm 中的正则属于另一运行域，转换后交给页面实际使用的 async-validator。
  for (const entries of Object.values(context.page.rules)) {
    for (const rule of entries) {
      if (rule.pattern) rule.pattern = new RegExp(rule.pattern.source, rule.pattern.flags)
    }
  }
  context.page.formRef.value = { validate: () => new Schema(context.page.rules).validate(context.page.form) }
  return context.page
}

function validForm(page) {
  Object.assign(page.form, {
    teaNum: 'T100', teaName: '测试教师', teaSex: '男', teaAge: 30,
    teaCourse: '数学', major: '测试专业', department: '测试学院'
  })
}

test('合法资料可新增与修改，编辑时工号保持原值', async () => {
  const calls = []
  const page = mount(calls)
  page.openCreate()
  validForm(page)
  await assert.doesNotReject(new Schema(page.rules).validate(page.form))
  await page.submit()
  page.openEdit({ teaId: 7, ...page.form })
  page.form.teaName = '新教师'
  await page.submit()

  assert.equal(calls.length, 2)
  assert.equal(calls[0].kind, 'create')
  assert.equal(calls[1].kind, 'update')
  assert.equal(calls[1].id, 7)
  assert.equal(calls[1].data.teaNum, 'T100')
  assert.match(source, /v-model="form\.teaNum" :disabled="editing"/)
})

test('空白姓名、非法工号、性别和年龄在表单项被拒绝', async () => {
  const calls = []
  const page = mount(calls)
  const invalid = [
    ['teaName', '  '], ['teaName', ''],
    ['teaNum', 'A12'], ['teaNum', 'T_100'],
    ['teaSex', ''], ['teaSex', '其他'],
    ['teaAge', 0], ['teaAge', 120], ['teaAge', 1.5], ['teaAge', null]
  ]
  for (const [field, value] of invalid) {
    validForm(page)
    page.form[field] = value
    let fieldError = false
    try { await new Schema(page.rules).validate(page.form) } catch (error) { fieldError = Boolean(error.fields?.[field]) }
    assert.equal(fieldError, true, `${field}=${value}`)
    await page.submit()
  }
  assert.equal(calls.length, 0)
})

test('各字段超长时拒绝保存并显示对应字段错误', async () => {
  const calls = []
  const page = mount(calls)
  const invalid = [
    ['teaName', '名'.repeat(31)],
    ['teaCourse', '课'.repeat(51)],
    ['major', '专'.repeat(31)],
    ['department', '院'.repeat(31)]
  ]
  for (const [field, value] of invalid) {
    validForm(page)
    page.form[field] = value
    await assert.rejects(new Schema(page.rules).validate(page.form), error => Boolean(error.fields?.[field]))
    await page.submit()
  }
  assert.equal(calls.length, 0)
})

test('字段与年龄边界值可通过现有表单校验', async () => {
  const calls = []
  const page = mount(calls)
  validForm(page)
  Object.assign(page.form, {
    teaNum: 'A'.repeat(20), teaName: '名'.repeat(30), teaSex: '女', teaAge: 119,
    teaCourse: '课'.repeat(50), major: '专'.repeat(30), department: '院'.repeat(30)
  })

  await page.submit()

  assert.equal(calls.length, 1)
  assert.equal(calls[0].data.teaAge, 119)
  assert.equal(calls[0].data.teaName.length, 30)
})
