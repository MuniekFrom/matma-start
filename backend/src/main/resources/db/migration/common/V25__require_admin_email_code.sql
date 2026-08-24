UPDATE app_users
SET admin_two_factor_enabled = CASE WHEN role = 'ADMIN' THEN TRUE ELSE FALSE END;
