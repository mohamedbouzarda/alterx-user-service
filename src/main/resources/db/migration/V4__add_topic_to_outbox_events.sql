-- =============================================================================
-- V4 — Add topic column to outbox_events
-- =============================================================================
-- The Kafka topic is now stored alongside the event payload so that the polling
-- publisher (KafkaOutboxPublisher) can read it directly without maintaining a
-- second event-type switch. This eliminates the OCP violation where both
-- OutboxEventPublisher and KafkaOutboxPublisher had to be updated whenever a new
-- event type was introduced.
-- =============================================================================

ALTER TABLE outbox_events ADD COLUMN topic VARCHAR(255) NOT NULL DEFAULT '';
