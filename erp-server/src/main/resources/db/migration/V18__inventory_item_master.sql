CREATE TABLE inventory.item_category (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id  UUID         NOT NULL,
    parent_id   UUID         REFERENCES inventory.item_category(id),
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(20)  NOT NULL DEFAULT 'active',
    UNIQUE(company_id, code)
);

CREATE INDEX idx_item_category_company   ON inventory.item_category(company_id);
CREATE INDEX idx_item_category_parent    ON inventory.item_category(parent_id);

CREATE TABLE inventory.item (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id      UUID          NOT NULL,
    code            VARCHAR(50)   NOT NULL,
    name            VARCHAR(255)  NOT NULL,
    category_id     UUID          REFERENCES inventory.item_category(id),
    unit_of_measure VARCHAR(50)   NOT NULL,
    reorder_level   NUMERIC(15,3),
    average_cost    NUMERIC(15,2) NOT NULL DEFAULT 0,
    status          VARCHAR(20)   NOT NULL DEFAULT 'active',
    created_by      UUID,
    created_at      TIMESTAMPTZ,
    updated_by      UUID,
    updated_at      TIMESTAMPTZ,
    deleted         BOOLEAN       NOT NULL DEFAULT false,
    UNIQUE(company_id, code)
);

CREATE INDEX idx_item_company  ON inventory.item(company_id);
CREATE INDEX idx_item_category ON inventory.item(category_id);
CREATE INDEX idx_item_status   ON inventory.item(status);

-- Seed 5 root item categories for Resources and Mining (Pvt) Ltd
INSERT INTO inventory.item_category (id, company_id, code, name, description) VALUES
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'CONS', 'Consumables',  'Day-to-day consumable items'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'TOOL', 'Tools',         'Hand tools and equipment'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'FUEL', 'Fuel',          'Fuel and lubricants'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'SAFE', 'Safety Gear',   'Personal protective equipment'),
    (gen_random_uuid(), '00000000-0000-0000-0000-000000000001', 'SPAR', 'Spare Parts',   'Machinery and vehicle spare parts');
