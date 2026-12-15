import ExcelJS from 'exceljs'

const headings = ['学号', '姓名', '班级', '课程', '成绩']

export async function workbookBytes(rows, template = false) {
  const book = new ExcelJS.Workbook()
  const sheet = book.addWorksheet(template ? '成绩录入' : '学生成绩', { views: [{ state: 'frozen', ySplit: 1 }] })
  sheet.columns = headings.map((header, i) => ({ header, width: [22, 18, 24, 36, 15][i] }))
  sheet.getColumn(1).numFmt = '@'
  sheet.getRow(1).height = 24
  sheet.getRow(1).eachCell(cell => {
    cell.font = { bold: true, color: { argb: 'FFFFFFFF' } }
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF294984' } }
    cell.alignment = { vertical: 'middle', horizontal: 'center' }
  })
  sheet.autoFilter = 'A1:E1'
  for (const item of rows) {
    const row = sheet.addRow([String(item.stuNum), item.stuName, item.stuClass, item.courseName, template ? null : item.scoreGrade])
    if (template) {
      const grade = row.getCell(5)
      grade.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFEAF3FF' } }
      grade.dataValidation = { type: 'decimal', operator: 'between', formulae: [0, 100], allowBlank: true,
        showErrorMessage: true, errorTitle: '成绩无效', error: '请输入 0–100 分，最多两位小数' }
    }
  }
  return book.xlsx.writeBuffer()
}

export async function downloadScores(rows, name, template = false) {
  const bytes = await workbookBytes(rows, template)
  const url = URL.createObjectURL(new Blob([bytes], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }))
  const link = document.createElement('a')
  link.href = url
  link.download = name.replace(/[\\/:*?"<>|]/g, '_') + '.xlsx'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 30000)
}

export async function readScores(bytes, roster, course, clazz) {
  const book = new ExcelJS.Workbook()
  try {
    await book.xlsx.load(bytes)
  } catch {
    throw new Error('无法读取文件，请使用未加密的 .xlsx 模板')
  }
  const [sheet] = book.worksheets
  if (!sheet || book.worksheets.length !== 1 || headings.some((h, i) => sheet.getCell(1, i + 1).value !== h)) {
    throw new Error('请使用单个工作表，第一行依次为：学号、姓名、班级、课程、成绩')
  }
  const students = new Map(roster.map(s => [s.stuNum, s.stuName]))
  const grades = new Map()
  sheet.eachRow((row, line) => {
    if (line === 1) return
    const fail = message => { throw new Error(`第 ${line} 行：${message}`) }
    function text(index) {
      const value = row.getCell(index).value
      if (value == null) return ''
      if (!['number', 'string'].includes(typeof value)) fail('请使用纯文本或数字，不支持公式')
      return String(value).trim()
    }
    const grade = text(5)
    if (!grade) return
    const num = text(1)
    if (text(3) !== clazz || text(4) !== course) fail('班级或课程与当前选择不符')
    if (!students.has(num) || students.get(num) !== text(2)) fail('学号或姓名与名单不符，请保留学号前导零')
    if (grades.has(num)) fail(`学号 ${num} 重复`)
    if (!/^\d+(\.\d{1,2})?$/.test(grade) || Number(grade) > 100) fail('成绩应为 0–100 分，最多两位小数')
    grades.set(num, grade)
  })
  if (!grades.size) throw new Error('没有可导入的成绩，请填写成绩列')
  return grades
}

export async function collectScores(fetchPage, filters) {
  const rows = []
  const ids = new Set()
  let total
  for (let page = 1; ; page++) {
    const data = await fetchPage({ ...filters, page, size: 100 })
    total ??= data.total
    for (const row of data.records) {
      rows.push(row)
      ids.add(row.scoreId)
    }
    if (total !== data.total || ids.size !== rows.length || rows.length > total || (!data.records.length && rows.length < total)) {
      throw new Error('成绩列表已变动，请刷新后重新导出')
    }
    if (rows.length === total) return rows
  }
}
