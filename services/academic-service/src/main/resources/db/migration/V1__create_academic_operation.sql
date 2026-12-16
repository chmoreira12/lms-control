-- Local operation journal foundation. No Moodle master data is stored here.
-- Writers, lifecycle transitions and reconciliation are implemented with the relevant use cases.
CREATE TABLE academic_operation (
    operation_id UUID PRIMARY KEY,
    correlation_id UUID NOT NULL,
    operation_type VARCHAR(80) NOT NULL,
    actor_reference VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN (
        'PENDING', 'SUCCEEDED', 'REJECTED', 'PARTIALLY_SUCCEEDED', 'UNKNOWN'
    )),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_academic_operation_correlation ON academic_operation (correlation_id);
