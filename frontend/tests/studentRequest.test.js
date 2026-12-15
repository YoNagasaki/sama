import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const source = readFileSync(new URL('../src/views/admin/StudentManage.vue', import.meta.url), 'utf8')

function deferred() {
  let resolve
  let reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}

function mount({ pageStudents, createStudent = async () => {}, updateStudent = async () => {}, deleteStudent = async () => {} }) {
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    onMounted() {},
    ElMessage: { success() {} },
    ElMessageBox: { confirm: async () => {} },
    pageStudents,
    createStudent,
    updateStudent,
    deleteStudent
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { load, search, resetQuery, handleSizeChange, openCreate, openEdit, submit, handleDelete, query, rows, total, loading, formRef }`, context)
  context.page.formRef.value = { validate: async () => true }
  return context.page
}

const nextTick = () => new Promise(resolve => setImmediate(resolve))

test('普通查询更新学生列表和总数', async () => {
  const page = mount({ pageStudents: async () => ({ records: [{ stuNum: 'S100' }], total: 1 }) })

  await page.load()

  assert.equal(page.rows.value[0].stuNum, 'S100')
  assert.equal(page.total.value, 1)
  assert.equal(page.loading.value, false)
})

test('第二次请求先返回时，第一次结果不能覆盖它', async () => {
  const first = deferred()
  const second = deferred()
  const calls = []
  const page = mount({ pageStudents: params => { calls.push({ ...params }); return calls.length === 1 ? first.promise : second.promise } })

  page.query.stuNum = 'OLD'
  const oldRequest = page.load()
  page.query.stuNum = 'NEW'
  const newRequest = page.load()
  second.resolve({ records: [{ stuNum: 'NEW' }], total: 2 })
  await newRequest
  first.resolve({ records: [{ stuNum: 'OLD' }], total: 99 })
  await oldRequest

  assert.equal(calls[0].stuNum, 'OLD')
  assert.equal(calls[1].stuNum, 'NEW')
  assert.equal(page.rows.value[0].stuNum, 'NEW')
  assert.equal(page.total.value, 2)
  assert.equal(page.loading.value, false)
})

test('旧请求先结束不会提前关闭新请求的加载状态', async () => {
  const first = deferred()
  const second = deferred()
  let count = 0
  const page = mount({ pageStudents: () => ++count === 1 ? first.promise : second.promise })

  const oldRequest = page.load()
  const newRequest = page.load()
  first.resolve({ records: [], total: 0 })
  await oldRequest
  assert.equal(page.loading.value, true)
  second.resolve({ records: [{ stuNum: 'NEW' }], total: 1 })
  await newRequest
  assert.equal(page.loading.value, false)
  assert.equal(page.rows.value[0].stuNum, 'NEW')
})

test('最新请求失败后可以重新查询', async () => {
  let count = 0
  const page = mount({ pageStudents: async () => {
    if (++count === 1) throw new Error('模拟网络失败')
    return { records: [{ stuNum: 'RETRY' }], total: 1 }
  } })

  await page.load()
  assert.equal(page.loading.value, false)
  await page.load()
  assert.equal(page.rows.value[0].stuNum, 'RETRY')
  assert.equal(page.total.value, 1)
})

test('搜索、分页条数和重置继续正确发起查询', async () => {
  const calls = []
  const page = mount({ pageStudents: async params => { calls.push({ ...params }); return { records: [], total: 12 } } })
  Object.assign(page.query, { page: 3, stuNum: 'S100' })

  page.search()
  await nextTick()
  assert.equal(calls[0].page, 1)
  assert.equal(calls[0].stuNum, 'S100')
  page.query.page = 2
  page.query.size = 20
  page.handleSizeChange()
  await nextTick()
  assert.equal(calls[1].page, 1)
  assert.equal(calls[1].size, 20)
  page.resetQuery()
  await nextTick()
  assert.equal(calls[2].stuNum, '')
  assert.equal(calls[2].size, 20)
  assert.equal(page.total.value, 12)
})

test('新增、修改和删除学生后仍刷新列表', async () => {
  let loads = 0
  let creates = 0
  let updates = 0
  let deletes = 0
  const row = { stuId: 1, stuNum: 'S100', stuName: '测试', stuSex: '男', stuAge: 20, stuClass: '一班', major: '测试', department: '测试' }
  const page = mount({
    pageStudents: async () => { loads++; return { records: [row], total: 1 } },
    createStudent: async () => { creates++ },
    updateStudent: async () => { updates++ },
    deleteStudent: async () => { deletes++ }
  })

  page.openCreate()
  await page.submit()
  await nextTick()
  page.openEdit(row)
  await page.submit()
  await nextTick()
  page.query.page = 2
  await page.handleDelete(row)
  await nextTick()

  assert.equal(creates, 1)
  assert.equal(updates, 1)
  assert.equal(deletes, 1)
  assert.equal(loads, 3)
  assert.equal(page.query.page, 1)
})
