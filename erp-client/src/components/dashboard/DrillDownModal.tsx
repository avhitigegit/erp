interface Column {
  header: string
  accessor: string
  align?: 'left' | 'right' | 'center'
  format?: (v: unknown) => string
}

interface Props {
  title: string
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  rows: any[]
  columns: Column[]
  onClose: () => void
}

export default function DrillDownModal({ title, rows, columns, onClose }: Props) {
  return (
    <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-2xl max-h-[80vh] flex flex-col">
        <div className="flex items-center justify-between px-5 py-4 border-b border-gray-200">
          <h3 className="font-bold text-gray-900">{title}</h3>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600 text-xl leading-none">&times;</button>
        </div>
        <div className="overflow-auto flex-1">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 text-xs text-gray-500 uppercase sticky top-0">
              <tr>
                {columns.map(c => (
                  <th key={c.accessor} className={`py-2 px-3 font-medium text-${c.align ?? 'left'}`}>
                    {c.header}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.length === 0 ? (
                <tr><td colSpan={columns.length} className="py-8 text-center text-gray-400">No data</td></tr>
              ) : rows.map((row, i) => (
                <tr key={i} className="border-t hover:bg-gray-50">
                  {columns.map(c => (
                    <td key={c.accessor} className={`py-2 px-3 text-${c.align ?? 'left'}`}>
                      {c.format ? c.format(row[c.accessor]) : String(row[c.accessor] ?? '—')}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="px-5 py-3 border-t border-gray-200 text-right">
          <button onClick={onClose} className="px-4 py-1.5 border rounded-lg text-sm hover:bg-gray-50">Close</button>
        </div>
      </div>
    </div>
  )
}
