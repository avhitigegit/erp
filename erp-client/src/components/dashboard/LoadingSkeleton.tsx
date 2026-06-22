interface Props {
  lines?: number
  height?: string
}

export default function LoadingSkeleton({ lines = 3, height = 'h-4' }: Props) {
  return (
    <div className="animate-pulse space-y-2">
      {Array.from({ length: lines }).map((_, i) => (
        <div key={i} className={`${height} bg-gray-200 rounded ${i === lines - 1 ? 'w-3/4' : 'w-full'}`} />
      ))}
    </div>
  )
}
