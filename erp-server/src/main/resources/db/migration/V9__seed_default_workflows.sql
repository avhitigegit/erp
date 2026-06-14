-- Add amount tracking to approval instances
ALTER TABLE platform.approval_instance
    ADD COLUMN amount NUMERIC(15,2);

-- ── Seed: Procurement Manager role ────────────────────────────────────────────
INSERT INTO platform.role (id, company_id, name, description)
VALUES ('00000000-0000-0000-0000-000000000011',
        '00000000-0000-0000-0000-000000000001',
        'Procurement Manager',
        'Manages procurement activities and approvals');

INSERT INTO platform.role_permission (role_id, permission_id)
SELECT '00000000-0000-0000-0000-000000000011', id
FROM platform.permission
WHERE module = 'procurement';

-- ── Seed: Finance Manager role ─────────────────────────────────────────────────
INSERT INTO platform.role (id, company_id, name, description)
VALUES ('00000000-0000-0000-0000-000000000012',
        '00000000-0000-0000-0000-000000000001',
        'Finance Manager',
        'Manages finance activities and approvals');

INSERT INTO platform.role_permission (role_id, permission_id)
SELECT '00000000-0000-0000-0000-000000000012', id
FROM platform.permission
WHERE module = 'finance';

-- ── Seed: Purchase Requisition approval workflow ───────────────────────────────
INSERT INTO platform.approval_workflow (id, company_id, document_type, name, is_active)
VALUES ('00000000-0000-0000-0000-000000000020',
        '00000000-0000-0000-0000-000000000001',
        'PURCHASE_REQUISITION',
        'Purchase Requisition Approval',
        true);

-- Step 1: Procurement Manager approves PRs up to 500,000
INSERT INTO platform.approval_step (workflow_id, step_order, label, approver_role_id, max_amount)
VALUES ('00000000-0000-0000-0000-000000000020', 1,
        'Procurement Manager Approval',
        '00000000-0000-0000-0000-000000000011',
        500000.00);

-- Step 2: System Admin approves PRs above 500,000
INSERT INTO platform.approval_step (workflow_id, step_order, label, approver_role_id, min_amount)
VALUES ('00000000-0000-0000-0000-000000000020', 2,
        'System Admin Approval',
        '00000000-0000-0000-0000-000000000010',
        500001.00);

-- ── Seed: Petty Cash Voucher approval workflow ─────────────────────────────────
INSERT INTO platform.approval_workflow (id, company_id, document_type, name, is_active)
VALUES ('00000000-0000-0000-0000-000000000021',
        '00000000-0000-0000-0000-000000000001',
        'PETTY_CASH_VOUCHER',
        'Petty Cash Voucher Approval',
        true);

INSERT INTO platform.approval_step (workflow_id, step_order, label, approver_role_id)
VALUES ('00000000-0000-0000-0000-000000000021', 1,
        'Finance Manager Approval',
        '00000000-0000-0000-0000-000000000012');
