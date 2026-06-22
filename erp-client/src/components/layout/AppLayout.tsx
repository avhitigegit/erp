import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuthStore } from '../../store/authStore'
import { useAuth } from '../../hooks/useAuth'

// ── Inline SVG icon helper ─────────────────────────────────────────────────────
function Icon({ d, cls = 'w-5 h-5' }: { d: string; cls?: string }) {
  return (
    <svg className={cls} fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={1.5}>
      <path strokeLinecap="round" strokeLinejoin="round" d={d} />
    </svg>
  )
}

const P = {
  home:     'M2.25 12l8.954-8.955c.44-.439 1.152-.439 1.591 0L21.75 12M4.5 9.75v10.125c0 .621.504 1.125 1.125 1.125H9.75v-4.875c0-.621.504-1.125 1.125-1.125h2.25c.621 0 1.125.504 1.125 1.125V21h4.125c.621 0 1.125-.504 1.125-1.125V9.75M8.25 21h8.25',
  cart:     'M2.25 3h1.386c.51 0 .955.343 1.087.835l.383 1.437M7.5 14.25a3 3 0 00-3 3h15.75m-12.75-3h11.218c1.121-2.3 2.1-4.684 2.924-7.138a60.114 60.114 0 00-16.536-1.84M7.5 14.25L5.106 5.272M6 20.25a.75.75 0 11-1.5 0 .75.75 0 011.5 0zm12.75 0a.75.75 0 11-1.5 0 .75.75 0 011.5 0z',
  cube:     'M21 7.5l-9-5.25L3 7.5m18 0l-9 5.25m9-5.25v9l-9 5.25M3 7.5l9 5.25M3 7.5v9l9 5.25m0-9v9',
  money:    'M12 6v12m-3-2.818l.879.659c1.171.879 3.07.879 4.242 0 1.172-.879 1.172-2.303 0-3.182C13.536 12.219 12.768 12 12 12c-.725 0-1.45-.22-2.003-.659-1.106-.879-1.106-2.303 0-3.182s2.9-.879 4.006 0l.415.33M21 12a9 9 0 11-18 0 9 9 0 0118 0z',
  users:    'M15 19.128a9.38 9.38 0 002.625.372 9.337 9.337 0 004.121-.952 4.125 4.125 0 00-7.533-2.493M15 19.128v-.003c0-1.113-.285-2.16-.786-3.07M15 19.128v.106A12.318 12.318 0 018.624 21c-2.331 0-4.512-.645-6.374-1.766l-.001-.109a6.375 6.375 0 0111.964-3.07M12 6.375a3.375 3.375 0 11-6.75 0 3.375 3.375 0 016.75 0zm8.25 2.25a2.625 2.625 0 11-5.25 0 2.625 2.625 0 015.25 0z',
  cog:      'M10.343 3.94c.09-.542.56-.94 1.11-.94h1.093c.55 0 1.02.398 1.11.94l.149.894c.07.424.384.764.78.93.398.164.855.142 1.205-.108l.737-.527a1.125 1.125 0 011.45.12l.773.774c.39.389.44 1.002.12 1.45l-.527.737c-.25.35-.272.806-.107 1.204.165.397.505.71.93.78l.893.15c.543.09.94.56.94 1.109v1.094c0 .55-.397 1.02-.94 1.11l-.893.149c-.425.07-.765.383-.93.78-.165.398-.143.854.107 1.204l.527.738c.32.447.269 1.06-.12 1.45l-.774.773a1.125 1.125 0 01-1.449.12l-.738-.527c-.35-.25-.806-.272-1.203-.107-.397.165-.71.505-.781.929l-.149.894c-.09.542-.56.94-1.11.94h-1.094c-.55 0-1.019-.398-1.11-.94l-.148-.894c-.071-.424-.384-.764-.781-.93-.398-.164-.854-.142-1.204.108l-.738.527c-.447.32-1.06.269-1.45-.12l-.773-.774a1.125 1.125 0 01-.12-1.45l.527-.737c.25-.35.273-.806.108-1.204-.165-.397-.505-.71-.93-.78l-.894-.15c-.542-.09-.94-.56-.94-1.109v-1.094c0-.55.398-1.02.94-1.11l.894-.149c.424-.07.765-.383.93-.78.165-.398.143-.854-.107-1.204l-.527-.738a1.125 1.125 0 01.12-1.45l.773-.773a1.125 1.125 0 011.45-.12l.737.527c.35.25.807.272 1.204.107.397-.165.71-.505.78-.929l.15-.894z M15 12a3 3 0 11-6 0 3 3 0 016 0z',
  bell:     'M14.857 17.082a23.848 23.848 0 005.454-1.31A8.967 8.967 0 0118 9.75v-.7V9A6 6 0 006 9v.75a8.967 8.967 0 01-2.312 6.022c1.733.64 3.56 1.085 5.455 1.31m5.714 0a24.255 24.255 0 01-5.714 0m5.714 0a3 3 0 11-5.714 0',
  logout:   'M15.75 9V5.25A2.25 2.25 0 0013.5 3h-6a2.25 2.25 0 00-2.25 2.25v13.5A2.25 2.25 0 007.5 21h6a2.25 2.25 0 002.25-2.25V15M12 9l-3 3m0 0l3 3m-3-3h12.75',
  menu:     'M3.75 6.75h16.5M3.75 12h16.5m-16.5 5.25h16.5',
  close:    'M6 18L18 6M6 6l12 12',
}

// ── Nav structure ──────────────────────────────────────────────────────────────
type NavItem = { label: string; path: string }
type NavGroup = { id: string; label: string; iconPath: string; permission?: string; items: NavItem[] }

const NAV_GROUPS: NavGroup[] = [
  {
    id: 'dashboard',
    label: 'Dashboard',
    iconPath: P.home,
    items: [{ label: 'Overview', path: '/dashboard' }],
  },
  {
    id: 'procurement',
    label: 'Procurement',
    iconPath: P.cart,
    permission: 'procurement:create_requisition',
    items: [
      { label: 'Requisitions', path: '/procurement/requisitions' },
      { label: 'Purchase Orders', path: '/procurement/purchase-orders' },
      { label: 'Suppliers', path: '/procurement/suppliers' },
      { label: 'Quotations', path: '/procurement/quotations' },
    ],
  },
  {
    id: 'inventory',
    label: 'Inventory',
    iconPath: P.cube,
    permission: 'inventory:manage_grn',
    items: [
      { label: 'Items', path: '/inventory/items' },
      { label: 'Stores', path: '/inventory/stores' },
      { label: 'GRNs', path: '/inventory/grns' },
      { label: 'Issue Notes', path: '/inventory/issue-notes' },
      { label: 'Stock Balance', path: '/inventory/stock' },
    ],
  },
  {
    id: 'finance',
    label: 'Finance',
    iconPath: P.money,
    permission: 'finance:view_ledger',
    items: [
      { label: 'Petty Cash', path: '/finance/petty-cash' },
      { label: 'Payables', path: '/finance/payables' },
      { label: 'Payments', path: '/finance/payments' },
      { label: 'Bank', path: '/finance/bank' },
      { label: 'Budgets', path: '/finance/budgets' },
    ],
  },
  {
    id: 'hr',
    label: 'Human Resources',
    iconPath: P.users,
    permission: 'hr:manage_employees',
    items: [
      { label: 'Employees', path: '/hr/employees' },
      { label: 'Attendance', path: '/hr/attendance' },
      { label: 'Leave', path: '/hr/leave' },
      { label: 'Payroll', path: '/hr/payroll' },
    ],
  },
  {
    id: 'admin',
    label: 'Administration',
    iconPath: P.cog,
    permission: 'platform:admin',
    items: [
      { label: 'Users', path: '/admin/users' },
      { label: 'Roles', path: '/admin/roles' },
      { label: 'Settings', path: '/admin/settings' },
      { label: 'Workflows', path: '/admin/workflows' },
    ],
  },
]

// ── Sidebar content ────────────────────────────────────────────────────────────
function SidebarContent({
  canSee,
  onClose,
}: {
  canSee: (perm?: string) => boolean
  onClose: () => void
}) {
  return (
    <>
      {/* Logo header */}
      <div className="flex h-16 flex-shrink-0 items-center gap-3 border-b border-gray-200 px-5">
        <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-600">
          <span className="text-sm font-bold text-white">E</span>
        </div>
        <div className="min-w-0">
          <p className="truncate text-sm font-bold text-gray-900">ERP System</p>
          <p className="truncate text-xs text-gray-500">R&amp;M (Pvt) Ltd</p>
        </div>
        <button
          className="ml-auto p-1 rounded-md hover:bg-gray-100 md:hidden"
          onClick={onClose}
          aria-label="Close menu"
        >
          <Icon d={P.close} cls="w-4 h-4 text-gray-500" />
        </button>
      </div>

      {/* Navigation */}
      <nav className="flex-1 overflow-y-auto px-3 py-4">
        {NAV_GROUPS.filter((g) => canSee(g.permission)).map((group) => (
          <div key={group.id} className="mb-6">
            <p className="mb-1 flex items-center gap-2 px-2 text-xs font-semibold uppercase tracking-wider text-gray-400">
              <Icon d={group.iconPath} cls="w-4 h-4" />
              {group.label}
            </p>
            <ul className="space-y-0.5">
              {group.items.map((item) => (
                <li key={item.path}>
                  <NavLink
                    to={item.path}
                    onClick={onClose}
                    className={({ isActive }) =>
                      `block rounded-lg px-3 py-2 text-sm transition-colors ${
                        isActive
                          ? 'bg-blue-50 font-medium text-blue-700'
                          : 'text-gray-700 hover:bg-gray-100 hover:text-gray-900'
                      }`
                    }
                  >
                    {item.label}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
    </>
  )
}

// ── App Layout ─────────────────────────────────────────────────────────────────
export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const { user, hasPermission } = useAuth()
  const logout = useAuthStore((s) => s.logout)
  const navigate = useNavigate()

  const canSee = (perm?: string) => !perm || hasPermission(perm)

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  const initials = user?.username?.[0]?.toUpperCase() ?? 'U'

  return (
    <div className="flex h-screen overflow-hidden bg-gray-50">
      {/* Mobile overlay */}
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-20 bg-black/50 md:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-30 flex w-64 flex-col bg-white shadow-sm transition-transform duration-200 ease-in-out md:static md:translate-x-0 md:shadow-none md:border-r md:border-gray-200 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <SidebarContent canSee={canSee} onClose={() => setSidebarOpen(false)} />
      </aside>

      {/* Main area */}
      <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
        {/* Top bar */}
        <header className="flex h-16 flex-shrink-0 items-center gap-3 border-b border-gray-200 bg-white px-4">
          {/* Hamburger (mobile only) */}
          <button
            className="rounded-lg p-2 hover:bg-gray-100 md:hidden"
            onClick={() => setSidebarOpen(true)}
            aria-label="Open menu"
          >
            <Icon d={P.menu} cls="w-5 h-5 text-gray-600" />
          </button>

          <div className="flex-1" />

          {/* Notifications */}
          <button className="rounded-lg p-2 hover:bg-gray-100" aria-label="Notifications">
            <Icon d={P.bell} cls="w-5 h-5 text-gray-600" />
          </button>

          {/* User avatar + name */}
          <div className="hidden items-center gap-2 sm:flex">
            <div className="text-right">
              <p className="text-sm font-medium text-gray-900">{user?.username}</p>
              <p className="text-xs text-gray-500">ERP User</p>
            </div>
            <div className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-600 text-sm font-semibold text-white">
              {initials}
            </div>
          </div>

          {/* Logout */}
          <button
            onClick={handleLogout}
            className="rounded-lg p-2 text-gray-500 hover:bg-gray-100 hover:text-red-600"
            aria-label="Logout"
            title="Logout"
          >
            <Icon d={P.logout} cls="w-5 h-5" />
          </button>
        </header>

        {/* Page content */}
        <main className="flex-1 overflow-auto p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
