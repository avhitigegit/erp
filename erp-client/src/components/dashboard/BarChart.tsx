import { useState } from 'react'
import {
  BarChart as ReBarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Cell,
} from 'recharts'
import LoadingSkeleton from './LoadingSkeleton'
import DrillDownModal from './DrillDownModal'

interface DataItem {
  name: string
  value: number
  [key: string]: unknown
}

interface Props {
  title: string
  data: DataItem[]
  loading?: boolean
  color?: string
  valuePrefix?: string
  formatValue?: (v: number) => string
  /** Show a second bar per item (e.g. Budget vs Actual) */
  secondKey?: string
  secondLabel?: string
  secondColor?: string
}

function fmtK(n: number) {
  if (n >= 1_000_000) return `${(n / 1_000_000).toFixed(1)}M`
  if (n >= 1_000) return `${(n / 1_000).toFixed(0)}K`
  return n.toFixed(0)
}

export default function BarChart({
  title,
  data,
  loading,
  color = '#6366f1',
  valuePrefix = '',
  formatValue,
  secondKey,
  secondLabel,
  secondColor = '#22c55e',
}: Props) {
  const [drillItem, setDrillItem] = useState<DataItem | null>(null)
  const formatter = formatValue ?? ((v: number) => `${valuePrefix}${fmtK(v)}`)

  return (
    <div className="bg-white rounded-xl border border-gray-200 p-4 shadow-sm">
      <h3 className="text-sm font-semibold text-gray-700 mb-3">{title}</h3>
      {loading ? (
        <div className="h-52 flex items-center justify-center">
          <LoadingSkeleton lines={5} height="h-3" />
        </div>
      ) : data.length === 0 ? (
        <div className="h-52 flex items-center justify-center text-sm text-gray-400">No data</div>
      ) : (
        <ResponsiveContainer width="100%" height={200}>
          <ReBarChart data={data} margin={{ top: 4, right: 8, left: 0, bottom: 0 }}>
            <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
            <XAxis dataKey="name" tick={{ fontSize: 11 }} />
            <YAxis tick={{ fontSize: 11 }} tickFormatter={fmtK} width={44} />
            <Tooltip formatter={(value) => formatter(Number(value ?? 0))} />
            <Bar dataKey="value" fill={color} radius={[3, 3, 0, 0]} cursor="pointer"
              onClick={(entry) => setDrillItem(entry as unknown as DataItem)}>
              {data.map((_, i) => <Cell key={i} fill={color} fillOpacity={0.85 + (i % 2) * 0.15} />)}
            </Bar>
            {secondKey && (
              <Bar dataKey={secondKey} name={secondLabel ?? secondKey} fill={secondColor} radius={[3, 3, 0, 0]} />
            )}
          </ReBarChart>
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
