-- The User Service now uses the same annotation-driven outbox model as Change Service.
-- Topic routing is resolved by the Kafka relay from event_type, not persisted per row.
ALTER TABLE outbox_events
    ALTER COLUMN aggregate_id TYPE UUID USING aggregate_id::UUID,
    ALTER COLUMN payload TYPE JSONB USING payload::jsonb;

ALTER TABLE outbox_events
    DROP COLUMN topic;
