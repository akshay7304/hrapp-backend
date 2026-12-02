-- Equal installment recovery for newly approved advances.
-- Legacy advances keep installment_count NULL and continue one-shot recovery.

ALTER TABLE advances
    ADD COLUMN IF NOT EXISTS installment_count INTEGER,
    ADD COLUMN IF NOT EXISTS remaining_amount NUMERIC(10, 2);

CREATE TABLE IF NOT EXISTS advance_installments (
    id                 BIGSERIAL PRIMARY KEY,
    advance_id         BIGINT NOT NULL,
    installment_no     INTEGER NOT NULL,
    month              INTEGER NOT NULL,
    year               INTEGER NOT NULL,
    amount             NUMERIC(10, 2) NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    salary_payment_id  BIGINT,
    deducted_at        TIMESTAMP,
    CONSTRAINT fk_adv_inst_advance FOREIGN KEY (advance_id)
        REFERENCES advances (id) ON DELETE CASCADE,
    CONSTRAINT fk_adv_inst_salary_payment FOREIGN KEY (salary_payment_id)
        REFERENCES salary_payments (id) ON DELETE SET NULL,
    CONSTRAINT uq_adv_inst_no UNIQUE (advance_id, installment_no),
    CONSTRAINT uq_adv_inst_month UNIQUE (advance_id, year, month),
    CONSTRAINT chk_adv_inst_month CHECK (month BETWEEN 1 AND 12),
    CONSTRAINT chk_adv_inst_no CHECK (installment_no >= 1)
);

CREATE INDEX IF NOT EXISTS idx_adv_inst_advance_id ON advance_installments (advance_id);
CREATE INDEX IF NOT EXISTS idx_adv_inst_user_month
    ON advance_installments (status, year, month, advance_id);
CREATE INDEX IF NOT EXISTS idx_adv_inst_salary_payment_id
    ON advance_installments (salary_payment_id);
