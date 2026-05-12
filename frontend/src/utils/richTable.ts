export type RichTableAlign = 'left' | 'center' | 'right'
export type RichTableVerticalAlign = 'top' | 'middle' | 'bottom'
export type RichTableBorderStyle = 'solid' | 'dashed' | 'dotted' | 'none'

export type RichTableCell = {
  id: string
  row: number
  col: number
  rowspan: number
  colspan: number
  text: string
  placeholder?: string
  header?: boolean
  readOnly?: boolean
  align?: RichTableAlign
  verticalAlign?: RichTableVerticalAlign
  borderStyle?: RichTableBorderStyle
  borderColor?: string
  backgroundColor?: string
  color?: string
  fontSize?: number
  bold?: boolean
  minHeight?: number
}

export type RichTableTemplate = {
  version: number
  rowCount: number
  colCount: number
  cells: RichTableCell[]
}

export type RichTableSelection = {
  startRow: number
  endRow: number
  startCol: number
  endCol: number
}

type RichTableGridItem = {
  anchor: RichTableCell
  isAnchor: boolean
}

const DEFAULT_ROW_COUNT = 4
const DEFAULT_COL_COUNT = 4
const MAX_SIZE = 24

const toInteger = (value: unknown, fallback: number) => {
  const numberValue = Number(value)
  return Number.isFinite(numberValue) ? Math.trunc(numberValue) : fallback
}

const clamp = (value: number, min: number, max: number) => Math.min(Math.max(value, min), max)

const normalizeAlign = (value: unknown): RichTableAlign => {
  const next = String(value || '').toLowerCase()
  if (next === 'center' || next === 'right') {
    return next
  }
  return 'left'
}

const normalizeVerticalAlign = (value: unknown): RichTableVerticalAlign => {
  const next = String(value || '').toLowerCase()
  if (next === 'middle' || next === 'bottom') {
    return next
  }
  return 'top'
}

const normalizeBorderStyle = (value: unknown): RichTableBorderStyle => {
  const next = String(value || '').toLowerCase()
  if (next === 'dashed' || next === 'dotted' || next === 'none') {
    return next
  }
  return 'solid'
}

const safeText = (value: unknown) => value === null || value === undefined ? '' : String(value)

const cellId = (row: number, col: number) => `cell_${row}_${col}`

export const createRichTableCell = (row: number, col: number): RichTableCell => ({
  id: cellId(row, col),
  row,
  col,
  rowspan: 1,
  colspan: 1,
  text: '',
  placeholder: '',
  header: row === 1,
  readOnly: false,
  align: 'left',
  verticalAlign: 'top',
  borderStyle: 'solid',
  borderColor: '#d6dde8',
  backgroundColor: row === 1 ? '#f5f8fc' : '#ffffff',
  color: '#1f2937',
  fontSize: 14,
  bold: row === 1,
  minHeight: row === 1 ? 44 : 68
})

const cloneCell = (cell: RichTableCell): RichTableCell => ({
  ...cell
})

export const createRichTableTemplate = (rowCount = DEFAULT_ROW_COUNT, colCount = DEFAULT_COL_COUNT): RichTableTemplate => {
  const safeRowCount = clamp(toInteger(rowCount, DEFAULT_ROW_COUNT), 1, MAX_SIZE)
  const safeColCount = clamp(toInteger(colCount, DEFAULT_COL_COUNT), 1, MAX_SIZE)
  const cells: RichTableCell[] = []

  for (let row = 1; row <= safeRowCount; row += 1) {
    for (let col = 1; col <= safeColCount; col += 1) {
      cells.push(createRichTableCell(row, col))
    }
  }

  return {
    version: 1,
    rowCount: safeRowCount,
    colCount: safeColCount,
    cells
  }
}

export const cloneRichTableTemplate = (template?: Partial<RichTableTemplate> | null) =>
  normalizeRichTableTemplate(template)

export const normalizeRichTableSelection = (
  startRow: number,
  startCol: number,
  endRow: number,
  endCol: number
): RichTableSelection => ({
  startRow: Math.min(startRow, endRow),
  endRow: Math.max(startRow, endRow),
  startCol: Math.min(startCol, endCol),
  endCol: Math.max(startCol, endCol)
})

const selectionContains = (selection: RichTableSelection | null | undefined, row: number, col: number) => {
  if (!selection) {
    return false
  }
  return row >= selection.startRow && row <= selection.endRow && col >= selection.startCol && col <= selection.endCol
}

const normalizeRawCell = (
  raw: Partial<RichTableCell> | null | undefined,
  rowCount: number,
  colCount: number
): RichTableCell | null => {
  if (!raw) {
    return null
  }
  const row = clamp(toInteger(raw.row, 1), 1, rowCount)
  const col = clamp(toInteger(raw.col, 1), 1, colCount)
  const maxRowspan = rowCount - row + 1
  const maxColspan = colCount - col + 1
  return {
    id: safeText(raw.id) || cellId(row, col),
    row,
    col,
    rowspan: clamp(toInteger(raw.rowspan, 1), 1, maxRowspan),
    colspan: clamp(toInteger(raw.colspan, 1), 1, maxColspan),
    text: safeText(raw.text),
    placeholder: safeText(raw.placeholder),
    header: raw.header === true,
    readOnly: raw.readOnly === true,
    align: normalizeAlign(raw.align),
    verticalAlign: normalizeVerticalAlign(raw.verticalAlign),
    borderStyle: normalizeBorderStyle(raw.borderStyle),
    borderColor: safeText(raw.borderColor) || '#d6dde8',
    backgroundColor: safeText(raw.backgroundColor) || (row === 1 ? '#f5f8fc' : '#ffffff'),
    color: safeText(raw.color) || '#1f2937',
    fontSize: clamp(toInteger(raw.fontSize, 14), 12, 28),
    bold: raw.bold === true || row === 1,
    minHeight: clamp(toInteger(raw.minHeight, row === 1 ? 44 : 68), 32, 220)
  }
}

export const normalizeRichTableTemplate = (raw?: Partial<RichTableTemplate> | null): RichTableTemplate => {
  const rowCount = clamp(toInteger(raw?.rowCount, DEFAULT_ROW_COUNT), 1, MAX_SIZE)
  const colCount = clamp(toInteger(raw?.colCount, DEFAULT_COL_COUNT), 1, MAX_SIZE)
  const sourceCells = Array.isArray(raw?.cells) ? raw.cells : []
  const occupied = new Set<string>()
  const cells: RichTableCell[] = []

  sourceCells
    .map(item => normalizeRawCell(item, rowCount, colCount))
    .filter((item): item is RichTableCell => Boolean(item))
    .sort((left, right) => left.row - right.row || left.col - right.col)
    .forEach(cell => {
      const points: string[] = []
      for (let row = cell.row; row < cell.row + cell.rowspan; row += 1) {
        for (let col = cell.col; col < cell.col + cell.colspan; col += 1) {
          points.push(`${row}:${col}`)
        }
      }
      if (points.some(point => occupied.has(point))) {
        return
      }
      points.forEach(point => occupied.add(point))
      cells.push(cell)
    })

  for (let row = 1; row <= rowCount; row += 1) {
    for (let col = 1; col <= colCount; col += 1) {
      const point = `${row}:${col}`
      if (!occupied.has(point)) {
        const cell = createRichTableCell(row, col)
        cells.push(cell)
        occupied.add(point)
      }
    }
  }

  return {
    version: 1,
    rowCount,
    colCount,
    cells: cells.sort((left, right) => left.row - right.row || left.col - right.col).map(cloneCell)
  }
}

export const findRichTableCell = (
  template: Partial<RichTableTemplate> | null | undefined,
  row: number,
  col: number
): RichTableCell | null => {
  const normalized = normalizeRichTableTemplate(template)
  return normalized.cells.find(cell =>
    row >= cell.row &&
    row < cell.row + cell.rowspan &&
    col >= cell.col &&
    col < cell.col + cell.colspan
  ) || null
}

export const buildRichTableGrid = (template?: Partial<RichTableTemplate> | null) => {
  const normalized = normalizeRichTableTemplate(template)
  const grid: RichTableGridItem[][] = []

  for (let row = 1; row <= normalized.rowCount; row += 1) {
    const rowItems: RichTableGridItem[] = []
    for (let col = 1; col <= normalized.colCount; col += 1) {
      const anchor = normalized.cells.find(item =>
        row >= item.row &&
        row < item.row + item.rowspan &&
        col >= item.col &&
        col < item.col + item.colspan
      ) || createRichTableCell(row, col)
      rowItems.push({
        anchor,
        isAnchor: anchor.row === row && anchor.col === col
      })
    }
    grid.push(rowItems)
  }

  return {
    ...normalized,
    grid
  }
}

export const buildRichTableRows = (template?: Partial<RichTableTemplate> | null) => {
  const normalized = normalizeRichTableTemplate(template)
  const rows: RichTableCell[][] = []

  for (let row = 1; row <= normalized.rowCount; row += 1) {
    const rowCells: RichTableCell[] = []
    for (let col = 1; col <= normalized.colCount; col += 1) {
      const cell = findRichTableCell(normalized, row, col)
      if (cell && cell.row === row && cell.col === col) {
        rowCells.push(cell)
      }
    }
    rows.push(rowCells)
  }

  return rows
}

const cloneEditableValue = (template: RichTableTemplate, value?: Partial<RichTableTemplate> | null) => {
  const source = normalizeRichTableTemplate(value || template)
  return {
    ...template,
    cells: template.cells.map(cell => {
      const sourceCell = source.cells.find(item => item.row === cell.row && item.col === cell.col)
      if (!sourceCell) {
        return cloneCell(cell)
      }
      return {
        ...cloneCell(cell),
        text: safeText(sourceCell.text),
        placeholder: safeText(sourceCell.placeholder) || safeText(cell.placeholder),
        readOnly: sourceCell.readOnly === true || cell.readOnly === true
      }
    })
  }
}

export const normalizeRichTableValue = (
  templateConfig?: Partial<RichTableTemplate> | null,
  value?: Partial<RichTableTemplate> | null
) => {
  const template = normalizeRichTableTemplate(templateConfig)
  return cloneEditableValue(template, value)
}

export const patchRichTableCell = (
  template: Partial<RichTableTemplate> | null | undefined,
  row: number,
  col: number,
  payload: Partial<RichTableCell>
) => {
  const normalized = normalizeRichTableTemplate(template)
  return {
    ...normalized,
    cells: normalized.cells.map(cell =>
      cell.row === row && cell.col === col
        ? normalizeRawCell({ ...cell, ...payload }, normalized.rowCount, normalized.colCount) || cell
        : cell
    )
  }
}

const hasMergedCellsInsideSelection = (template: RichTableTemplate, selection: RichTableSelection) => {
  const cellCount = (selection.endRow - selection.startRow + 1) * (selection.endCol - selection.startCol + 1)
  const uniqueCells = new Map<string, RichTableCell>()

  for (let row = selection.startRow; row <= selection.endRow; row += 1) {
    for (let col = selection.startCol; col <= selection.endCol; col += 1) {
      const cell = findRichTableCell(template, row, col)
      if (!cell) {
        return true
      }
      uniqueCells.set(`${cell.row}:${cell.col}`, cell)
    }
  }

  if (uniqueCells.size !== cellCount) {
    return true
  }

  return Array.from(uniqueCells.values()).some(cell => cell.rowspan > 1 || cell.colspan > 1)
}

export const mergeRichTableSelection = (
  template: Partial<RichTableTemplate> | null | undefined,
  selection: RichTableSelection | null | undefined
) => {
  if (!selection) {
    return normalizeRichTableTemplate(template)
  }
  const normalized = normalizeRichTableTemplate(template)
  const area = (selection.endRow - selection.startRow + 1) * (selection.endCol - selection.startCol + 1)
  if (area <= 1 || hasMergedCellsInsideSelection(normalized, selection)) {
    return normalized
  }

  const cells = normalized.cells.filter(cell =>
    !selectionContains(selection, cell.row, cell.col)
  )
  const firstCell = findRichTableCell(normalized, selection.startRow, selection.startCol) || createRichTableCell(selection.startRow, selection.startCol)
  cells.push({
    ...cloneCell(firstCell),
    row: selection.startRow,
    col: selection.startCol,
    rowspan: selection.endRow - selection.startRow + 1,
    colspan: selection.endCol - selection.startCol + 1
  })

  return normalizeRichTableTemplate({
    ...normalized,
    cells
  })
}

export const splitRichTableCell = (
  template: Partial<RichTableTemplate> | null | undefined,
  row: number,
  col: number
) => {
  const normalized = normalizeRichTableTemplate(template)
  const target = normalized.cells.find(cell => cell.row === row && cell.col === col)
  if (!target || (target.rowspan === 1 && target.colspan === 1)) {
    return normalized
  }

  const cells = normalized.cells.filter(cell => !(cell.row === row && cell.col === col))
  for (let nextRow = row; nextRow < row + target.rowspan; nextRow += 1) {
    for (let nextCol = col; nextCol < col + target.colspan; nextCol += 1) {
      cells.push({
        ...cloneCell(target),
        id: cellId(nextRow, nextCol),
        row: nextRow,
        col: nextCol,
        rowspan: 1,
        colspan: 1,
        text: nextRow === row && nextCol === col ? target.text : ''
      })
    }
  }

  return normalizeRichTableTemplate({
    ...normalized,
    cells
  })
}

export const appendRichTableRow = (template?: Partial<RichTableTemplate> | null) => {
  const normalized = normalizeRichTableTemplate(template)
  const next = normalizeRichTableTemplate({
    ...normalized,
    rowCount: normalized.rowCount + 1,
    cells: [
      ...normalized.cells.map(cloneCell),
      ...Array.from({ length: normalized.colCount }, (_, index) => createRichTableCell(normalized.rowCount + 1, index + 1))
    ]
  })
  return next
}

export const appendRichTableColumn = (template?: Partial<RichTableTemplate> | null) => {
  const normalized = normalizeRichTableTemplate(template)
  const cells = normalized.cells.map(cloneCell)
  for (let row = 1; row <= normalized.rowCount; row += 1) {
    cells.push(createRichTableCell(row, normalized.colCount + 1))
  }
  return normalizeRichTableTemplate({
    ...normalized,
    colCount: normalized.colCount + 1,
    cells
  })
}

export const resetRichTableTemplate = () => createRichTableTemplate()

export const richTableFilledCount = (value?: Partial<RichTableTemplate> | null) =>
  normalizeRichTableTemplate(value).cells.filter(cell => !cell.readOnly && safeText(cell.text).trim()).length

export const richTableEditableCount = (value?: Partial<RichTableTemplate> | null) =>
  normalizeRichTableTemplate(value).cells.filter(cell => !cell.readOnly).length

export const hasRichTableContent = (value?: Partial<RichTableTemplate> | null) =>
  normalizeRichTableTemplate(value).cells.some(cell => !cell.readOnly && safeText(cell.text).trim())

export const summarizeRichTable = (value?: Partial<RichTableTemplate> | null) => {
  const filled = richTableFilledCount(value)
  const editable = richTableEditableCount(value)
  if (!editable) {
    return '表格已配置'
  }
  return filled ? `已填写 ${filled}/${editable} 格` : `待填写 ${editable} 格`
}
