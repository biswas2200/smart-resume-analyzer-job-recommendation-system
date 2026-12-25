-- One account per email address, whatever its case: the app now stores and looks up emails in
-- lower case. If two accounts already differ only by case, stop here: which one is genuine (and
-- whether the other became ADMIN through APP_ADMIN_EMAILS) is for the operator to decide.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM users GROUP BY lower(trim(email)) HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Some accounts have the same email in different case. Remove or rename the extra ones, then restart. To list them: SELECT id, email, role, created_at FROM users WHERE lower(trim(email)) IN (SELECT lower(trim(email)) FROM users GROUP BY 1 HAVING count(*) > 1)';
    END IF;
END $$;
UPDATE users SET email = lower(trim(email)) WHERE email <> lower(trim(email));
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
