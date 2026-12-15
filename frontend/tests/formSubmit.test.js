import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

function deferred() {
  let resolve
  let reject
  const promise = new Promise((yes, no) => { resolve = yes; reject = no })
  return { promise, resolve, reject }
}

function sourceOf(view) {
  return readFileSync(new URL(`../src/views/${view}.vue`, import.meta.url), 'utf8')
}

// 直接运行页面中的 script setup，用可控 Promise 代替表单、接口和路由。
function mount(view, { validate, login, register, replace, query = {} }) {
  const source = sourceOf(view)
  const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]
  assert.ok(script, `${view} 缺少 script setup`)
  const context = {
    ref: value => ({ value }),
    reactive: value => value,
    onMounted: callback => callback(),
    useRoute: () => ({ query }),
    useRouter: () => ({ replace }),
    useUserStore: () => ({ login }),
    register,
    ElMessage: { success() {} }
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = { submit, form, formRef, loading }`, context)
  context.page.formRef.value = { validate }
  return context.page
}

for (const view of ['Login', 'Register']) {
  test(`${view}：连续点击或回车只提交一次`, async () => {
    const validation = deferred()
    let validates = 0
    let requests = 0
    const destinations = []
    const page = mount(view, {
      validate: () => { validates++; return validation.promise },
      login: async () => { requests++; return { roleId: 2 } },
      register: async () => { requests++ },
      replace: async target => { destinations.push(target) }
    })
    page.form.username = ' admin '
    page.form.stuNum = 'S100'

    const first = page.submit()
    const second = page.submit()
    assert.equal(page.loading.value, true)
    assert.equal(validates, 1)
    validation.resolve(true)
    await Promise.all([first, second])

    assert.equal(requests, 1)
    assert.equal(destinations.length, 1)
    assert.equal(view === 'Login' ? destinations[0] : destinations[0].query.account,
      view === 'Login' ? '/admin/statistics' : 'S100')
    assert.equal(page.loading.value, false)
    assert.match(sourceOf(view), /@keyup\.enter="submit"/)
    assert.match(sourceOf(view), /@submit\.prevent/)
  })

  test(`${view}：校验失败后可重新提交`, async () => {
    let validates = 0
    let requests = 0
    const page = mount(view, {
      validate: () => ++validates === 1 ? Promise.reject(new Error('表单校验失败')) : Promise.resolve(true),
      login: async () => { requests++; return { roleId: 2 } },
      register: async () => { requests++ },
      replace: async () => {}
    })

    await page.submit()
    assert.equal(page.loading.value, false)
    assert.equal(requests, 0)
    await page.submit()
    assert.equal(requests, 1)
    assert.equal(page.loading.value, false)
  })

  test(`${view}：接口失败后可重新提交`, async () => {
    let requests = 0
    const request = async () => {
      if (++requests === 1) throw new Error('模拟网络失败')
      return { roleId: 2 }
    }
    const page = mount(view, {
      validate: async () => true,
      login: request,
      register: request,
      replace: async () => {}
    })

    await page.submit()
    assert.equal(page.loading.value, false)
    await page.submit()
    assert.equal(requests, 2)
    assert.equal(page.loading.value, false)
  })

  test(`${view}：跳转完成前仍保持提交锁`, async () => {
    const navigation = deferred()
    let requests = 0
    let navigations = 0
    const page = mount(view, {
      validate: async () => true,
      login: async () => { requests++; return { roleId: 2 } },
      register: async () => { requests++ },
      replace: () => { navigations++; return navigation.promise }
    })

    const first = page.submit()
    await new Promise(resolve => setImmediate(resolve))
    assert.equal(navigations, 1)
    await page.submit()
    assert.equal(requests, 1)
    assert.equal(page.loading.value, true)
    navigation.resolve()
    await first
    assert.equal(page.loading.value, false)
  })
}
