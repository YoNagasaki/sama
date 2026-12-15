import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const source = readFileSync(new URL('../src/views/admin/UserManage.vue', import.meta.url), 'utf8')

function mount(pageUsers) {
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    onMounted() {},
    pageUsers,
    ElMessage: { success() {} },
    ElMessageBox: { confirm: async () => {} }
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { query, rows, total, loading, search, resetQuery, handleSizeChange, load }`, context)
  return context.page
}

const nextTick = () => new Promise(resolve => setImmediate(resolve))

test('状态 0 与角色、关键词一起传给后端，并从第一页查询', async () => {
  const calls = []
  const page = mount(async params => {
    calls.push({ ...params })
    return { records: [{ userNum: 'D02IT14', status: 0 }], total: 3 }
  })
  Object.assign(page.query, { page: 4, size: 20, keyword: 'D02IT1', roleId: 1, status: 0 })

  page.search()
  await nextTick()

  assert.deepEqual(calls[0], { page: 1, size: 20, keyword: 'D02IT1', roleId: 1, status: 0 })
  assert.equal(page.rows.value[0].userNum, 'D02IT14')
  assert.equal(page.total.value, 3)
  assert.equal(page.loading.value, false)
})

test('重置恢复全部筛选并保留每页条数', async () => {
  const calls = []
  const page = mount(async params => {
    calls.push({ ...params })
    return { records: [], total: 22 }
  })
  Object.assign(page.query, { page: 3, size: 50, keyword: 'test', roleId: 2, status: 1 })

  page.resetQuery()
  await nextTick()

  assert.deepEqual(calls[0], { page: 1, size: 50, keyword: '', roleId: null, status: null })
  assert.equal(page.total.value, 22)
})

test('切换分页条数后从第一页请求，并保留后端总数', async () => {
  const calls = []
  const page = mount(async params => {
    calls.push({ ...params })
    return { records: [{ userNum: 'D02IT01' }], total: 11 }
  })
  Object.assign(page.query, { page: 2, size: 20, status: 1 })

  page.handleSizeChange()
  await nextTick()

  assert.equal(calls[0].page, 1)
  assert.equal(calls[0].size, 20)
  assert.equal(calls[0].status, 1)
  assert.equal(page.total.value, 11)
})

test('页面提供全部、启用和禁用状态选择，切换即查询', () => {
  assert.match(source, /placeholder="全部状态"[^>]*@change="search"/)
  assert.match(source, /label="正常启用" :value="1"/)
  assert.match(source, /label="已禁用" :value="0"/)
})
