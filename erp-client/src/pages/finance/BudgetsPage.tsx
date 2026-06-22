import { useState } from 'react'
import { useForm, useFieldArray } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import type { Budget, BudgetLine } from '../../types/finance'
import {
  useBudgets,
  useCreateBudget,
  useUpdateBudget,
  useExpenseCategories,
  useFinanceDashboard,
} from '../../hooks/finance'
import { useProjectSites } from '../../hooks/procurement'

const MONTH_NAMES = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const CURRENT_YEAR = new Date().getFullYear()
const YEARS = [CURRENT_YEAR - 1, CURRENT_YEAR, CURRENT_YEAR + 1]

const monthLineSchema = z.object({ amount: z.string() })
const budgetFormSchema = z.object({
  categoryId: z.string(),
  projectSiteId: z.string(),
  months: z.array(monthLineSchema).length(12),
})
type BudgetForm = z.infer<typeof budgetFormSchema>

function fmt(n: number) {
  return n.toLocaleString('en-LK', { minimumFractionDigits: 2 })
}

function budgetTotal(lines: BudgetLine[]) {
  return lines.reduce((s, l) => s + l.amount, 0)
}

function budgetMonth(lines: BudgetLine[], month: number) {
  return lines.find(l => l.month === month)?.amount ?? 0
}

function emptyMonths() {
  return Array.from({ length: 12 }, () => ({ amount: '' }))
}

function BudgetModal({
  mode,
  budget,
  categories,
  sites,
  year,
  onClose,
}: {
  mode: 'create' | 'edit'
  budget?: Budget
  categories: Array<{ id: string; name: string }>
  sites: Array<{ id: string; name: string }>
  year: number
  onClose: () => void
}) {
  const createBudget = useCreateBudget()
  const updateBudget = useUpdateBudget()

  const defaultMonths = budget
    ? MONTH_NAMES.map((_, i) => ({ amount: String(budgetMonth(budget.lines, i + 1) || '') }))
    : emptyMonths()

  const { register, handleSubmit, control, formState: { errors } } = useForm<BudgetForm>({
    resolver: zodResolver(budgetFormSchema),
    defaultValues: {
      categoryId: budget?.categoryId ?? '',
      projectSiteId: budget?.projectSiteId ?? '',
      months: defaultMonths,
    },
  })
  const { fields } = useFieldArray({ control, name: 'months' })

  function onSubmit(values: BudgetForm) {
    const lines: BudgetLine[] = values.months
      .map((m, i) => ({ month: i + 1, amount: Number(m.amount) || 0 }))

    if (mode === 'create') {
      createBudget.mutate({
        year,
        categoryId: values.categoryId || undefined,
        projectSiteId: values.projectSiteId || undefined,
        lines,
      }, { onSuccess: onClose })
    } else if (budget) {
      updateBudget.mutate({
        id: budget.id,
        data: { year, categoryId: values.categoryId || undefined, projectSiteId: values.projectSiteId || undefined, lines },
      }, { onSuccess: onClose })
    }
  }

  const isPending = createBudget.isPending || updateBudget.isPending

  return (
    <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50">
      <div className="bg-white rounded-2xl p-6 w-full max-w-3xl shadow-xl max-h-[90vh] overflow-y-auto">
        <h2 className="text-lg font-bold mb-4">{mode === 'create' ? 'Add Budget' : 'Edit Budget'} — {year}</h2>
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium mb-1">Expense Category</label>
              <select
                {...register('categoryId')}
                disabled={mode === 'edit'}
                className="w-full border rounded-lg px-3 py-2 text-sm disabled:bg-gray-50"
              >
                <option value="">— none —</option>
                {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-sm font-medium mb-1">Project Site</label>
              <select
                {...register('projectSiteId')}
                disabled={mode === 'edit'}
                className="w-full border rounded-lg px-3 py-2 text-sm disabled:bg-gray-50"
              >
                <option value="">— none —</option>
                {sites.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
              </select>
            </div>
          </div>

          {errors.months && <p className="text-xs text-red-500">{errors.months.message}</p>}

          <div>
            <label className="block text-sm font-medium mb-2">Monthly Budgets (LKR)</label>
            <div className="grid grid-cols-4 gap-2">
              {fields.map((f, i) => (
                <div key={f.id}>
                  <label className="block text-xs text-gray-500 mb-1">{MONTH_NAMES[i]}</label>
                  <input
                    type="number"
                    step="0.01"
                    {...register(`months.${i}.amount`)}
                    placeholder="0.00"
                    className="w-full border rounded px-2 py-1.5 text-sm text-right"
                  />
                </div>
              ))}
            </div>
          </div>

          <div className="flex gap-3 pt-2">
            <button type="submit" disabled={isPending} className="flex-1 bg-amber-600 text-white rounded-lg py-2 font-medium hover:bg-amber-700 disabled:opacity-50">
              {isPending ? 'Saving…' : mode === 'create' ? 'Add Budget' : 'Save Changes'}
            </button>
            <button type="button" onClick={onClose} className="flex-1 border rounded-lg py-2 font-medium hover:bg-gray-50">
              Cancel
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

export default function BudgetsPage() {
  const [year, setYear] = useState(CURRENT_YEAR)
  const [showAdd, setShowAdd] = useState(false)
  const [editTarget, setEditTarget] = useState<Budget | null>(null)

  const { data: budgets = [], isLoading } = useBudgets(year)
  const { data: categories = [] } = useExpenseCategories()
  const { data: sites = [] } = useProjectSites()
  const { data: dashboard } = useFinanceDashboard()

  const actualsMap = new Map<string, number>(
    (dashboard?.expenseBreakdown ?? []).map(e => [e.categoryName, e.actualAmount])
  )

  return (
    <div className="p-6 max-w-7xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Budgets</h1>
        <div className="flex gap-3">
          <select
            value={year}
            onChange={e => setYear(Number(e.target.value))}
            className="border rounded-lg px-3 py-2 text-sm"
          >
            {YEARS.map(y => <option key={y} value={y}>{y}</option>)}
          </select>
          <button
            onClick={() => setShowAdd(true)}
            className="px-4 py-2 bg-amber-600 text-white rounded-lg text-sm font-medium hover:bg-amber-700"
          >
            + Add Budget
          </button>
        </div>
      </div>

      {isLoading ? (
        <div className="text-gray-500">Loading budgets…</div>
      ) : budgets.length === 0 ? (
        <div className="bg-white rounded-xl border border-dashed border-gray-300 p-12 text-center text-gray-400">
          No budgets for {year}. Click "+ Add Budget" to create one.
        </div>
      ) : (
        <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-gray-50 text-xs text-gray-500 uppercase">
                <tr>
                  <th className="py-2 px-3 text-left sticky left-0 bg-gray-50 min-w-40">Category / Site</th>
                  {MONTH_NAMES.map(m => <th key={m} className="py-2 px-2 text-right min-w-20">{m}</th>)}
                  <th className="py-2 px-3 text-right min-w-24">Total Budget</th>
                  <th className="py-2 px-3 text-right min-w-24">Actual</th>
                  <th className="py-2 px-3 text-right min-w-24">Variance</th>
                  <th className="py-2 px-3 min-w-16" />
                </tr>
              </thead>
              <tbody>
                {budgets.map(b => {
                  const label = b.categoryName
                    ? b.categoryName
                    : b.projectSiteName
                    ? b.projectSiteName
                    : 'General'
                  const total = budgetTotal(b.lines)
                  const actual = actualsMap.get(b.categoryName ?? '') ?? 0
                  const variance = total - actual
                  return (
                    <tr key={b.id} className="border-b hover:bg-gray-50">
                      <td className="py-2 px-3 font-medium sticky left-0 bg-white">{label}</td>
                      {MONTH_NAMES.map((_, i) => (
                        <td key={i} className="py-2 px-2 text-right tabular-nums">
                          {budgetMonth(b.lines, i + 1) ? fmt(budgetMonth(b.lines, i + 1)) : '—'}
                        </td>
                      ))}
                      <td className="py-2 px-3 text-right font-semibold tabular-nums">{fmt(total)}</td>
                      <td className="py-2 px-3 text-right tabular-nums">{actual ? fmt(actual) : '—'}</td>
                      <td className={`py-2 px-3 text-right tabular-nums font-medium ${variance >= 0 ? 'text-green-700' : 'text-red-700'}`}>
                        {actual ? (variance >= 0 ? '+' : '') + fmt(variance) : '—'}
                      </td>
                      <td className="py-2 px-3">
                        <button
                          onClick={() => setEditTarget(b)}
                          className="text-xs text-amber-700 hover:underline"
                        >
                          Edit
                        </button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
              <tfoot className="bg-gray-50 font-semibold text-sm">
                <tr>
                  <td className="py-2 px-3 sticky left-0 bg-gray-50">Totals</td>
                  {MONTH_NAMES.map((_, i) => (
                    <td key={i} className="py-2 px-2 text-right tabular-nums">
                      {fmt(budgets.reduce((s, b) => s + budgetMonth(b.lines, i + 1), 0))}
                    </td>
                  ))}
                  <td className="py-2 px-3 text-right tabular-nums">
                    {fmt(budgets.reduce((s, b) => s + budgetTotal(b.lines), 0))}
                  </td>
                  <td className="py-2 px-3 text-right tabular-nums">
                    {fmt(budgets.reduce((s, b) => s + (actualsMap.get(b.categoryName ?? '') ?? 0), 0))}
                  </td>
                  <td colSpan={2} />
                </tr>
              </tfoot>
            </table>
          </div>
        </div>
      )}

      {showAdd && (
        <BudgetModal
          mode="create"
          categories={categories}
          sites={sites}
          year={year}
          onClose={() => setShowAdd(false)}
        />
      )}

      {editTarget && (
        <BudgetModal
          mode="edit"
          budget={editTarget}
          categories={categories}
          sites={sites}
          year={year}
          onClose={() => setEditTarget(null)}
        />
      )}
    </div>
  )
}
