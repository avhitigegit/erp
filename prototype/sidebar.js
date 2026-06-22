// sidebar.js — shared navigation for all prototype pages
// Usage: <div id="sidebar-container"></div>
//        <script src="../sidebar.js"></script>          (for subdir pages)
//        <script src="sidebar.js"></script>             (for root pages)
//        <script>initSidebar('page-id', '../');</script>

(function () {
  var NAV = [
    { section: 'main',  label: 'Main' },
    { id: 'dashboard',          label: 'Dashboard',               icon: '⊞',  path: 'dashboard.html' },
    { id: 'approvals',          label: 'Pending Approvals',        icon: '✅', path: 'approvals.html', badge: '7' },

    { section: 'procurement',  label: 'Procurement' },
    { id: 'suppliers',          label: 'Suppliers',                icon: '🏢', path: 'procurement/suppliers.html' },
    { id: 'requisitions',       label: 'Purchase Requisitions',    icon: '📋', path: 'procurement/requisitions.html' },
    { id: 'quotations',         label: 'Quotations (RFQ)',         icon: '💬', path: 'procurement/quotations.html' },
    { id: 'purchase-orders',    label: 'Purchase Orders',          icon: '📄', path: 'procurement/purchase-orders.html' },

    { section: 'inventory',    label: 'Inventory' },
    { id: 'items',              label: 'Items & Categories',       icon: '📦', path: 'inventory/items.html' },
    { id: 'stores',             label: 'Stores',                   icon: '🏪', path: 'inventory/stores.html' },
    { id: 'grn',                label: 'Goods Receipt (GRN)',      icon: '🚛', path: 'inventory/grn-new.html' },
    { id: 'issue',              label: 'Issue Notes',              icon: '🏗️', path: 'inventory/issue-note-new.html' },
    { id: 'transfers',          label: 'Stock Transfers',          icon: '🔄', path: 'inventory/stock-transfers.html' },
    { id: 'adjustments',        label: 'Stock Adjustments',        icon: '⚖️', path: 'inventory/stock-adjustments.html' },
    { id: 'stock-balance',      label: 'Stock Balance',            icon: '📊', path: 'inventory/stock-balance.html' },

    { section: 'finance',      label: 'Finance' },
    { id: 'chart-of-accounts',  label: 'Chart of Accounts',        icon: '📒', path: 'finance/chart-of-accounts.html' },
    { id: 'journals',           label: 'Journals & Trial Balance', icon: '📑', path: 'finance/journals.html' },
    { id: 'petty-cash',         label: 'Petty Cash',               icon: '💰', path: 'finance/petty-cash.html' },
    { id: 'payables',           label: 'Payables',                 icon: '💳', path: 'finance/payables.html' },
    { id: 'bank',               label: 'Cash & Bank Book',         icon: '🏦', path: 'finance/bank.html' },
    { id: 'budgets',            label: 'Budgets',                  icon: '📈', path: 'finance/budgets.html' },
    { id: 'periods',            label: 'Financial Periods',        icon: '🗓️', path: 'finance/periods.html' },
    { id: 'expense-categories', label: 'Expense Categories',       icon: '🏷️', path: 'finance/expense-categories.html' },

    { section: 'hr',           label: 'HR & Payroll' },
    { id: 'employees',          label: 'Employees',                icon: '👥', path: 'hr/employees.html' },
    { id: 'attendance',         label: 'Attendance',               icon: '🗓️', path: 'hr/attendance.html' },
    { id: 'leave',              label: 'Leave',                    icon: '🏖️', path: 'hr/leave.html' },
    { id: 'advances',           label: 'Salary Advances',          icon: '💵', path: 'hr/advances.html' },
    { id: 'payroll',            label: 'Payroll',                  icon: '💰', path: 'hr/payroll.html' },

    { section: 'admin',        label: 'Administration' },
    { id: 'users',              label: 'Users',                    icon: '👤', path: 'admin/users.html' },
    { id: 'roles',              label: 'Roles & Permissions',      icon: '🔐', path: 'admin/roles.html' },
    { id: 'sites',              label: 'Project Sites',            icon: '📍', path: 'admin/sites.html' },
    { id: 'settings',           label: 'System Settings',          icon: '⚙️', path: 'admin/settings.html' },
  ];

  // Which section key contains the given page id?
  function findSection(pageId) {
    var currentSection = null;
    for (var i = 0; i < NAV.length; i++) {
      if (NAV[i].section) { currentSection = NAV[i].section; }
      else if (NAV[i].id === pageId) { return currentSection; }
    }
    return null;
  }

  function initSidebar(activePage, prefix) {
    prefix = prefix || '';
    var activeSection = findSection(activePage);

    var el = document.getElementById('sidebar-container');
    if (!el) return;

    // ── Sidebar shell ──────────────────────────────────────────────────────
    var html = '<aside style="width:240px;height:100vh;background:#23272E;position:fixed;top:0;left:0;z-index:40;display:flex;flex-direction:column;overflow:hidden;">'

      // Logo / brand
      + '<div style="padding:18px 18px 10px;border-bottom:1px solid #2f3540;flex-shrink:0;">'
      +   '<div style="display:flex;align-items:center;gap:10px;">'
      +     '<div style="width:36px;height:36px;background:#B8732F;border-radius:9px;display:flex;align-items:center;justify-content:center;flex-shrink:0;">'
      +       '<svg width="20" height="20" fill="none" stroke="#fff" stroke-width="2" viewBox="0 0 24 24"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/></svg>'
      +     '</div>'
      +     '<div>'
      +       '<div style="color:#f1f5f9;font-size:13px;font-weight:700;line-height:1.2;">R&amp;M ERP</div>'
      +       '<div style="color:#6b7280;font-size:11px;">Resources &amp; Mining</div>'
      +     '</div>'
      +   '</div>'
      + '</div>'

      // Scrollable nav
      + '<nav style="flex:1;overflow-y:auto;padding:6px 0;">';

    // ── Nav items ──────────────────────────────────────────────────────────
    var inSection = false;

    NAV.forEach(function (item) {
      if (item.section) {
        // Close previous section wrapper
        if (inSection) html += '</div>';

        var secId   = 'sbsec-' + item.section;
        // Active page's section starts open; all others start open too (user can collapse)
        var isOpen  = true; // start all expanded
        var chevron = isOpen ? '▾' : '▸';

        // Section header (clickable)
        html += '<div onclick="sidebarToggle(\'' + secId + '\')" '
          + 'style="display:flex;align-items:center;justify-content:space-between;'
          + 'color:#6b7280;font-size:10px;font-weight:700;letter-spacing:.1em;text-transform:uppercase;'
          + 'padding:12px 18px 4px;cursor:pointer;user-select:none;" '
          + 'onmouseover="this.style.color=\'#9ca3af\'" onmouseout="this.style.color=\'#6b7280\'">'
          + '<span>' + item.label + '</span>'
          + '<span id="ico-' + secId + '" style="font-size:12px;letter-spacing:0;text-transform:none;">' + chevron + '</span>'
          + '</div>';

        // Section items container
        html += '<div id="' + secId + '" style="display:' + (isOpen ? 'block' : 'none') + ';">';
        inSection = true;

      } else {
        var isActive = item.id === activePage;
        var bg       = isActive ? '#B8732F' : 'transparent';
        var color    = isActive ? '#fff'    : '#9ca3af';
        var badge    = item.badge
          ? '<span style="background:#ef4444;color:#fff;border-radius:9999px;padding:1px 7px;font-size:10px;margin-left:auto;">' + item.badge + '</span>'
          : '';

        html += '<a href="' + prefix + item.path + '" '
          + 'style="display:flex;align-items:center;gap:10px;padding:9px 18px;color:' + color + ';background:' + bg + ';'
          + 'font-size:13px;text-decoration:none;border-radius:6px;margin:1px 8px;transition:all .12s;" '
          + 'onmouseover="if(this.style.background!==\'#B8732F\')this.style.background=\'#2f3540\'" '
          + 'onmouseout="if(this.style.background!==\'#B8732F\')this.style.background=\'transparent\'">'
          + '<span>' + item.icon + '</span>'
          + '<span style="flex:1;">' + item.label + '</span>'
          + badge
          + '</a>';
      }
    });

    if (inSection) html += '</div>'; // close last section wrapper

    // ── Footer ─────────────────────────────────────────────────────────────
    html += '</nav>'
      + '<div style="padding:12px 18px;border-top:1px solid #2f3540;flex-shrink:0;background:#23272E;">'
      +   '<div style="display:flex;align-items:center;gap:8px;">'
      +     '<div style="width:30px;height:30px;background:#B8732F;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:700;color:#fff;">A</div>'
      +     '<div>'
      +       '<div style="color:#f1f5f9;font-size:12px;font-weight:600;">Admin User</div>'
      +       '<div style="color:#6b7280;font-size:11px;">System Administrator</div>'
      +     '</div>'
      +   '</div>'
      +   '<a href="' + prefix + 'login.html" style="display:block;margin-top:8px;padding:6px;background:#2f3540;color:#9ca3af;border-radius:6px;font-size:12px;text-align:center;text-decoration:none;">Sign Out</a>'
      + '</div>'
      + '</aside>';

    el.innerHTML = html;

    // Push main content right of sidebar
    var main = document.getElementById('main-content');
    if (main) main.style.marginLeft = '240px';
  }

  // ── Toggle handler (global so onclick= can reach it) ────────────────────
  window.sidebarToggle = function (secId) {
    var panel = document.getElementById(secId);
    var icon  = document.getElementById('ico-' + secId);
    if (!panel) return;
    if (panel.style.display === 'none') {
      panel.style.display = 'block';
      if (icon) icon.textContent = '▾';
    } else {
      panel.style.display = 'none';
      if (icon) icon.textContent = '▸';
    }
  };

  window.initSidebar = initSidebar;
})();
