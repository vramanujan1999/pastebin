CREATE TABLE abuse_flag (
    id UUID PRIMARY KEY,
    paste_id UUID NOT NULL,
    reporter_user_id UUID NOT NULL;
    reason VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_abuse_flag_paste FOREIGN KEY (paste_id) REFERENCES paste(id)
);

CREATE INDEX idx_paste_id_abuse ON abuse_flag (paste_id);