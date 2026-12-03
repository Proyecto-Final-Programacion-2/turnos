ALTER TABLE reservation_process
    ADD COLUMN recovery_attempts INTEGER NOT NULL DEFAULT 0;

ALTER TABLE reservation_process
    ADD COLUMN reconciled_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_reservation_process_recovery
    ON reservation_process (status, expires_at);
