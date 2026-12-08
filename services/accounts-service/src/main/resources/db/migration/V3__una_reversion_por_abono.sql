CREATE UNIQUE INDEX uq_ledger_one_reversal
    ON ledger_entries (original_movement_id) WHERE original_movement_id IS NOT NULL;
