ALTER TABLE reservation_process
    ADD COLUMN request_event_id VARCHAR(200);

CREATE TABLE processed_turnos_event (
    event_id VARCHAR(200) PRIMARY KEY,
    reservation_process_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_processed_turnos_event_process
    ON processed_turnos_event (reservation_process_id);
