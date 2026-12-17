-- Journal is committed before dispatch. Never persist a browser token or Moodle handle.
ALTER TABLE academic_operation ADD COLUMN request_hash CHAR(64);
ALTER TABLE academic_operation ADD COLUMN category_id BIGINT;
CREATE INDEX idx_academic_operation_actor_created ON academic_operation(actor_reference, created_at DESC);
