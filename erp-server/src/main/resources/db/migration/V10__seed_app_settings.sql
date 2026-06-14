-- Default app settings
INSERT INTO platform.app_setting (id, company_id, key, value, value_type, description)
VALUES
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'epf_employee_rate',          '0.08',  'decimal', 'EPF employee contribution rate'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'epf_employer_rate',          '0.12',  'decimal', 'EPF employer contribution rate'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'etf_rate',                   '0.03',  'decimal', 'ETF contribution rate'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'direct_purchase_threshold',  '25000', 'decimal', 'Amount above which a Purchase Requisition is required'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'petty_cash_float_limit',     '50000', 'decimal', 'Maximum petty cash float per custodian'),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'financial_year_start_month', '1',     'integer', 'Month the financial year starts (1 = January)');

-- Default document sequences
INSERT INTO platform.document_sequence (id, company_id, doc_type, prefix, next_number, year_reset, current_year)
VALUES
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'PURCHASE_REQUISITION', 'PR',  1, true, 2026),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'PETTY_CASH_VOUCHER',   'PCH', 1, true, 2026),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'PURCHASE_ORDER',       'PO',  1, true, 2026),
  (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'GOODS_RECEIPT_NOTE',   'GRN', 1, true, 2026);
