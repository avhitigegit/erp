-- Budgets per category/project-site per year
CREATE TABLE finance.budget (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID         NOT NULL,
    year            INTEGER      NOT NULL,
    category_id     UUID         REFERENCES finance.expense_category(id),
    project_site_id UUID,
    notes           VARCHAR(500)
);

CREATE INDEX idx_budget_company_year ON finance.budget(company_id, year);

-- Monthly allocation lines within a budget
CREATE TABLE finance.budget_line (
    id        UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    budget_id UUID          NOT NULL REFERENCES finance.budget(id),
    month     INTEGER       NOT NULL CHECK (month BETWEEN 1 AND 12),
    amount    NUMERIC(15,2) NOT NULL,
    UNIQUE(budget_id, month)
);

CREATE INDEX idx_budget_line_budget ON finance.budget_line(budget_id);
