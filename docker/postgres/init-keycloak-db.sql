-- ============================================================
--  Create a dedicated database for Keycloak on the shared
--  PostgreSQL instance.  The main application database
--  (userservice) is already created via POSTGRES_DB env var.
-- ============================================================
CREATE DATABASE keycloak;
