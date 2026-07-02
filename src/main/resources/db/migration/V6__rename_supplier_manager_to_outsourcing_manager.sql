-- V6: rename SUPPLIER_MANAGER → OUTSOURCING_MANAGER

UPDATE user_roles
SET role = 'OUTSOURCING_MANAGER'
WHERE role = 'SUPPLIER_MANAGER';

ALTER TABLE user_roles
    DROP CONSTRAINT chk_user_roles_role;

ALTER TABLE user_roles
    ADD CONSTRAINT chk_user_roles_role
        CHECK (role IN (
            'ADMIN',
            'CHANGE_LEAD',
            'TEAM_LEAD',
            'OUTSOURCING_MANAGER',
            'CHANGE_MANAGER',
            'INCIDENT_MANAGER'
        ));
