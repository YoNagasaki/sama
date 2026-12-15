import { test } from 'node:test'
import assert from 'node:assert/strict'
import ExcelJS from 'exceljs'
import { workbookBytes, readScores, collectScores } from '../src/utils/scoreExcel.js'

const roster = ['001', '002', '003'].map((stuNum, i) => ({
  stuNum, stuName: `同学${i}`, courseName: '数学', stuClass: '一班', scoreGrade: [0, 89.75, null][i]
}))
const parse = bytes => readScores(bytes, roster, '数学', '一班')

test('模板成绩为空，保留前导零；填入零分可读回', async () => {
  const book = new ExcelJS.Workbook()
  await book.xlsx.load(await workbookBytes(roster, true))
  const sheet = book.worksheets[0]
  assert.equal(sheet.getCell('A2').value, '001')
  assert.equal(sheet.getCell('E3').value, null)
  sheet.getCell('E2').value = 0
  assert.deepEqual([...await parse(await book.xlsx.writeBuffer())], [['001', '0']])
})

test('单班单课导出可回读，保留小数并跳过空白', async () => {
  assert.deepEqual([...await parse(await workbookBytes(roster))], [['001', '0'], ['002', '89.75']])
})

test('错误行提示行号并拒绝整份导入', async () => {
  for (const patch of [{ stuClass: '二班' }, { courseName: '英语' }, { stuName: '不匹配' }, roster[0],
    { scoreGrade: 101 }, { scoreGrade: 1.234 }, { scoreGrade: { formula: '1+1', result: 2 } }]) {
    const bytes = await workbookBytes([roster[0], { ...roster[1], ...patch }])
    await assert.rejects(parse(bytes), /第 3 行/)
  }
})

test('按筛选条件从第一页导出全部 205 条', async () => {
  const all = Array.from({ length: 205 }, (_, scoreId) => ({ scoreId }))
  const result = await collectScores(async ({ page, size, keyword }) => {
    assert.equal(keyword, '一班')
    return { total: all.length, records: all.slice((page - 1) * size, page * size) }
  }, { keyword: '一班', page: 3, size: 10 })
  assert.deepEqual(result, all)
})
