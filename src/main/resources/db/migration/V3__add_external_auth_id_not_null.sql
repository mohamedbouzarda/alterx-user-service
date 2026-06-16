-- =============================================================================
-- V3 — Add NOT NULL constraint on users.external_auth_id
-- =============================================================================
-- externalAuthId is assigned by the identity provider before the User aggregate
-- is first saved. The column was originally nullable to support a now-removed
-- two-step flow. The NOT NULL constraint enforces the domain invariant at the
-- database level.
-- =============================================================================

ALTER TABLE users ALTER COLUMN external_auth_id SET NOT NULL;
