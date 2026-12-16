import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import asyncValidator from 'async-validator'

const Schema = asyncValidator.default
const source = readFileSync(new URL('../src/views/Profile.vue', import.meta.url), 'utf8')
const script = source.match(/<script setup>([\s\S]*?)<\/script>/)?.[1]

function page(roleId) {
  const calls = []
  const store = {
    roleId,
    profile: { userName: '原姓名', userNum: '0001', phone: '', roleName: '测试角色' },
    restore() {},
    async refresh() { calls.push('refresh') }
  }
  const student = { stuNum: '0001', stuName: '学生原名', stuSex: '男', stuAge: 20, stuClass: '一班', major: '数学', department: '理学院' }
  const teacher = { teaNum: '0001', teaName: '教师原名', teaSex: '女', teaAge: 30, teaCourse: '数学', major: '数学', department: '理学院' }
  const context = {
    ref: value => ({ value }), reactive: value => value,
    computed: getter => ({ get value() { return getter() } }), onMounted() {},
    useUserStore: () => store,
    ElMessage: { success: message => calls.push(['success', message]) },
    getMe: async () => ({ ...store.profile }),
    getMyStudent: async () => { calls.push('loadStudent'); return { ...student } },
    getMyTeacher: async () => { calls.push('loadTeacher'); return { ...teacher } },
    updateProfile: async payload => calls.push(['base', payload]),
    updateMyStudent: async payload => calls.push(['student', payload]),
    updateMyTeacher: async payload => calls.push(['teacher', payload]),
    changePassword: async payload => calls.push(['password', payload])
  }
  vm.runInNewContext(`${script.replace(/^import .*$/gm, '')}\nglobalThis.page = {
    baseForm, studentForm, teacherForm, pwdForm, baseRules, studentRules, teacherRules, pwdRules, passwordHint,
    baseFormRef, studentFormRef, teacherFormRef, pwdFormRef,
    savingBase, savingStudent, savingTeacher, savingPwd,
    loadBase, loadRoleInfo, saveBase, saveStudent, saveTeacher, savePassword
  }`, context)
  const result = context.page
  for (const [name, formName, rulesName] of [
    ['baseFormRef', 'baseForm', 'baseRules'],
    ['studentFormRef', 'studentForm', 'studentRules'],
    ['teacherFormRef', 'teacherForm', 'teacherRules']
  ]) result[name].value = { validate: () => new Schema(result[rulesName]).validate(result[formName]) }
  result.pwdFormRef.value = {
    validate: () => new Schema(result.pwdRules).validate(result.pwdForm),
    clearValidate() {}
  }
  return { ...result, calls, store, context }
}

async function accepts(rules, field, value) {
  try {
    await new Schema({ [field]: rules[field] }).validate({ [field]: value })
    return true
  } catch { return false }
}

test('基本资料与学生、教师档案按后端字段规则校验', async () => {
  const p = page(0)
  for (const name of ['', '  ', 'a'.repeat(31)]) assert.equal(await accepts(p.baseRules, 'userName', name), false)
  for (const name of ['张三', ` ${'a'.repeat(30)} `]) assert.equal(await accepts(p.baseRules, 'userName', name), true)
  for (const phone of ['', '  ', '13800138000', ' 13800138000 ']) assert.equal(await accepts(p.baseRules, 'phone', phone), true)
  for (const phone of ['123', '12800138000']) assert.equal(await accepts(p.baseRules, 'phone', phone), false)
  for (const sex of ['男', '女', '未填写']) assert.equal(await accepts(p.studentRules, 'stuSex', sex), true)
  assert.equal(await accepts(p.studentRules, 'stuSex', '未知'), false)
  assert.equal(await accepts(p.teacherRules, 'teaSex', '未填写'), false)
  for (const age of [1, 119]) assert.equal(await accepts(p.studentRules, 'stuAge', age), true)
  for (const age of [0, 120, 20.5, null]) assert.equal(await accepts(p.studentRules, 'stuAge', age), false)
  for (const [rules, field, max] of [
    [p.studentRules, 'stuClass', 20], [p.studentRules, 'major', 30],
    [p.studentRules, 'department', 30], [p.teacherRules, 'teaCourse', 50],
    [p.teacherRules, 'major', 30], [p.teacherRules, 'department', 30]
  ]) {
    assert.equal(await accepts(rules, field, '字'.repeat(max)), true)
    assert.equal(await accepts(rules, field, '字'.repeat(max + 1)), false)
  }
  assert.match(source, /:rules="studentRules"/)
  assert.match(source, /:rules="teacherRules"/)
})

test('学生档案只提交可编辑字段和已保存姓名，保留基本资料草稿', async () => {
  const p = page(0)
  await p.loadBase(); await p.loadRoleInfo()
  p.baseForm.userName = '尚未保存的姓名'
  p.studentForm.stuClass = '二班'
  p.studentForm.stuNum = '伪造学号'
  await p.saveStudent()
  const payload = p.calls.find(call => call[0] === 'student')?.[1]
  assert.deepEqual(Object.keys(payload).sort(), ['stuName', 'stuSex', 'stuAge', 'stuClass', 'major', 'department'].sort())
  assert.equal(payload.stuName, '学生原名')
  assert.equal(payload.stuClass, '二班')
  assert.equal(p.baseForm.userName, '尚未保存的姓名')
  assert.equal(p.savingStudent.value, false)
})

test('教师档案只提交可编辑字段和已保存姓名，非法数据不会提交', async () => {
  const p = page(1)
  await p.loadBase(); await p.loadRoleInfo()
  p.baseForm.userName = '尚未保存的姓名'
  p.teacherForm.teaAge = 120
  await p.saveTeacher()
  assert.equal(p.calls.some(call => call[0] === 'teacher'), false)
  assert.equal(p.savingTeacher.value, false)
  p.teacherForm.teaAge = 31
  p.teacherForm.teaNum = '伪造工号'
  await p.saveTeacher()
  const payload = p.calls.find(call => call[0] === 'teacher')?.[1]
  assert.deepEqual(Object.keys(payload).sort(), ['teaName', 'teaSex', 'teaAge', 'teaCourse', 'major', 'department'].sort())
  assert.equal(payload.teaName, '教师原名')
  assert.equal(p.baseForm.userName, '尚未保存的姓名')
})

test('管理员基本资料提交前加锁，校验失败后可重试', async () => {
  const p = page(2)
  await p.loadBase()
  let release
  let validates = 0
  p.baseFormRef.value = { validate: () => { validates++; return new Promise(resolve => { release = resolve }) } }
  p.baseForm.userName = ' 新姓名 '
  p.baseForm.phone = ' 13800138000 '
  const first = p.saveBase()
  await p.saveBase()
  assert.equal(validates, 1)
  assert.equal(p.savingBase.value, true)
  release(); await first
  assert.deepEqual(JSON.parse(JSON.stringify(p.calls.find(call => call[0] === 'base')?.[1])),
    { userName: '新姓名', phone: '13800138000' })
  assert.equal(p.savingBase.value, false)
  p.baseFormRef.value = { validate: () => new Schema(p.baseRules).validate(p.baseForm) }
  p.baseForm.userName = ' '
  await p.saveBase()
  assert.equal(p.calls.filter(call => call[0] === 'base').length, 1)
  assert.equal(p.savingBase.value, false)
  p.baseForm.userName = '可重试'
  await p.saveBase()
  assert.equal(p.calls.filter(call => call[0] === 'base').length, 2)
})

test('新密码实时显示强度，空值无提示，长度与纯空白有明确提示', () => {
  const p = page(2)
  const cases = [
    ['', null], ['abc', '密码长度需为 6-20 位'], [' '.repeat(6), '密码不能全为空白字符'],
    ['abcdef', '强度：弱'], ['abcdef12', '强度：中'], ['Abcdef1234!@', '强度：强'],
    ['a'.repeat(21), '密码长度需为 6-20 位']
  ]
  for (const [password, expected] of cases) {
    p.pwdForm.newPassword = password
    assert.equal(p.passwordHint.value?.text ?? null, expected)
  }
  assert.match(source, /v-if="passwordHint"/)
})

test('密码校验拒绝空白和确认不一致，合法弱密码可提交且原样发送', async () => {
  const p = page(2)
  p.pwdForm.oldPassword = 'old123'
  for (const password of [' ', ' '.repeat(6), 'abc', 'a'.repeat(21)]) {
    p.pwdForm.newPassword = password
    p.pwdForm.confirmPassword = password
    await p.savePassword()
  }
  assert.equal(p.calls.some(call => call[0] === 'password'), false)
  p.pwdForm.newPassword = 'abcdef'
  p.pwdForm.confirmPassword = 'xxxxxx'
  await p.savePassword()
  assert.equal(p.calls.some(call => call[0] === 'password'), false)
  p.pwdForm.confirmPassword = 'abcdef'
  await p.savePassword()
  assert.equal(p.calls.find(call => call[0] === 'password')?.[1].newPassword, 'abcdef')
  assert.equal(p.pwdForm.newPassword, '')
  assert.equal(p.passwordHint.value, null)

  p.pwdForm.oldPassword = 'old123'
  p.pwdForm.newPassword = ' Abc123! '
  p.pwdForm.confirmPassword = ' Abc123! '
  await p.savePassword()
  assert.equal(p.calls.filter(call => call[0] === 'password')[1][1].newPassword, ' Abc123! ')
})

test('服务端拒绝相同密码后保留输入并允许重试，校验等待期间防重复提交', async () => {
  const p = page(2)
  p.pwdForm.oldPassword = 'same123'
  p.pwdForm.newPassword = 'same123'
  p.pwdForm.confirmPassword = 'same123'
  p.context.changePassword = async payload => {
    p.calls.push(['password', payload])
    if (payload.oldPassword === payload.newPassword) throw new Error('新密码不能与原密码相同')
  }
  await p.savePassword()
  assert.equal(p.pwdForm.newPassword, 'same123')
  assert.equal(p.savingPwd.value, false)
  let release
  let validations = 0
  p.pwdFormRef.value.validate = () => { validations++; return new Promise(resolve => { release = resolve }) }
  p.pwdForm.newPassword = 'different123'
  p.pwdForm.confirmPassword = 'different123'
  const first = p.savePassword()
  await p.savePassword()
  assert.equal(validations, 1)
  assert.equal(p.savingPwd.value, true)
  release(); await first
  assert.equal(p.calls.filter(call => call[0] === 'password').length, 2)
  assert.equal(p.pwdForm.newPassword, '')
  assert.equal(p.savingPwd.value, false)
})

test('三类角色只加载对应档案，基本资料非法时不提交，修正后可保存', async () => {
  for (const roleId of [0, 1, 2]) {
    const p = page(roleId)
    await p.loadBase(); await p.loadRoleInfo()
    assert.equal(p.calls.includes('loadStudent'), roleId === 0)
    assert.equal(p.calls.includes('loadTeacher'), roleId === 1)
    p.baseForm.phone = '123'
    await p.saveBase()
    assert.equal(p.calls.some(call => call[0] === 'base'), false)
    assert.equal(p.savingBase.value, false)
    p.baseForm.phone = '13800138000'
    p.baseForm.userId = 999
    p.baseForm.roleId = 2
    await p.saveBase()
    assert.deepEqual(Object.keys(p.calls.find(call => call[0] === 'base')[1]).sort(), ['phone', 'userName'])
  }
  assert.match(source, /v-if="store\.roleId === 0 && studentInfo"/)
  assert.match(source, /v-if="store\.roleId === 1 && teacherInfo"/)
})

test('学生与教师档案在异步校验期间防重复保存，接口失败后可重试', async () => {
  for (const [roleId, saveName, refName, kind] of [
    [0, 'saveStudent', 'studentFormRef', 'student'],
    [1, 'saveTeacher', 'teacherFormRef', 'teacher']
  ]) {
    const p = page(roleId)
    await p.loadRoleInfo()
    let release
    let validations = 0
    p[refName].value.validate = () => { validations++; return new Promise(resolve => { release = resolve }) }
    p.context[roleId === 0 ? 'updateMyStudent' : 'updateMyTeacher'] = async () => {
      throw new Error('模拟接口失败')
    }
    const first = p[saveName]()
    await p[saveName]()
    assert.equal(validations, 1)
    release(); await first
    assert.equal(p[roleId === 0 ? 'savingStudent' : 'savingTeacher'].value, false)
    p[refName].value.validate = async () => { validations++ }
    p.context[roleId === 0 ? 'updateMyStudent' : 'updateMyTeacher'] = async payload => p.calls.push([kind, payload])
    await p[saveName]()
    assert.equal(p.calls.filter(call => call[0] === kind).length, 1)
    assert.equal(validations, 2)
  }
})
