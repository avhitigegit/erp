import LoadingSkeleton from './LoadingSkeleton'

interface Props {
  label: string
  value: string | number | null | undefined
  sub?: string
  accent?: string   // Tailwind border-l colour class, e.g. 'border-blue-500'
  loading?: boolean
  onClick?: () => void
}

export default function StatCard({ label, value, sub, accent = 'border-indigo-500', loading, onClick }: Props) {
  return (
    <div
      className={`bg-white rounded-xl border border-gray-200 border-l-4 ${accent} p-5 shadow-sm flex flex-col gap-1 ${onClick ? 'cursor-pointer hover:shadow-md transition-shadow' : ''}`}
      onClick={onClick}
    >
      <span className="text-xs text-gray-500 font-medium uppercase tracking-wide">{label}</span>
      {loading ? (
        <LoadingSkeleton lines={1} height="h-8" />
      ) : (
        <span className="text-2xl font-bold text-gray-900">{value ?? '—'}</span>
      )}
      {sub && <span className="text-xs text-gray-400">{sub}</span>}
    </div>
  )
}
