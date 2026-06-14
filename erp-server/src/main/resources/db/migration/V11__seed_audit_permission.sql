-- Add audit log permission
INSERT INTO platform.permission (module, action, description)
VALUES ('platform', 'view_audit_log', 'View the system audit log');

-- Grant to System Admin role
INSERT INTO platform.role_permission (role_id, permission_id)
SELECT '00000000-0000-0000-0000-000000000010', id
FROM platform.permission
WHERE module = 'platform' AND action = 'view_audit_log';
