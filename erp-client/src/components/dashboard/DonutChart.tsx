import { useState } from 'react'
import { PieChart, Pie, Cell, Tooltip, Legend, ResponsiveContainer } from 'recharts'
import LoadingSkeleton from './LoadingSkeleton'
import DrillDownModal from './DrillDownModal'

const COLORS = ['#6366f1','#22c55e','#f59e0b','#ef4444','#3b82f6','#8b5cf6','#14b8a6','#f97316']

interface DataItem {
  name: string
  value: number
}

interface Props {
  title: string
  data: DataItem[]
  loading?: boolean
  valuePrefix?: string
  formatValue?: (v: number) => string
}

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 0 })
}

export default function DonutChart({ title, data, loading, valuePrefix = '', formatValue }: Props) {
  const [drillItem, setDrillItem] = useState<DataItem | null>(null)
  const formatter = formatValue ?? ((v: number) => `${valuePrefix}${fmt(v)}`)

  return (
    <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
      <h3 className="text-sm font-semibold text-gray-700 mb-3">{title}</h3>
      {loading ? (
        <div className="h-52 flex items-center justify-center">
          <LoadingSkeleton lines={4} height="h-3" />
        </div>
      ) : data.length === 0 ? (
        <div className="h-52 flex items-center justify-center text-sm text-gray-400">No data</div>
      ) : (
        <ResponsiveContainer width="100%" height={200}>
          <PieChart>
            <Pie
              data={data}
              cx="50%"
              cy="50%"
              innerRadius={55}
              outerRadius={80}
              paddingAngle={3}
              dataKey="value"
              onClick={(entry) => setDrillItem(entry as DataItem)}
              cursor="pointer"
            >
              {data.map((_, i) => (
                <Cell key={i} fill={COLORS[i % COLORS.length]} />
              ))}
            </Pie>
            <Tooltip formatter={(value) => formatter(Number(value ?? 0))} />
            <Legend iconSize={10} formatter={(value) => <span className="text-xs text-gray-600">{value}</span>} />
          </PieChart>
        </ResponsiveContainer>
      )}

      {drillItem && (
        <DrillDownModal
          title={`${title} — ${drillItem.name}`}
          rows={[drillItem]}
          columns={[
            { header: 'Category', accessor: 'name' },
            { header: 'Value', accessor: 'value', align: 'right', format: (v) => formatter(v as number) },
          ]}
          onClose={() => setDrillItem(null)}
        />
      )}
    </div>
  )
}
