-- Test accounts for BackendContractTest. LOCAL THROWAWAY DATABASE ONLY.
--
-- Google sign-in cannot run in a unit test, so this creates accounts that already have a session.
-- Their refresh tokens are the plain texts contract-1 … contract-4. Run it again before each test
-- run: refresh tokens work once, and the tests delete their accounts.
BEGIN;
DELETE FROM users WHERE email LIKE 'contract-%@example.com';
WITH u AS (
    INSERT INTO users (email, email_verified, google_name)
    SELECT 'contract-' || n || '@example.com', true, 'Contract Test' FROM generate_series(1, 4) n
    RETURNING id, email
), p AS (
    INSERT INTO publisher_profiles (user_id, display_name) SELECT id, 'Contract Test' FROM u
), s AS (
    INSERT INTO sessions (user_id, kind, user_agent, ip, expires_at)
    SELECT id, 'api', 'contract test', '127.0.0.1', now() + interval '1 day' FROM u
    RETURNING id, user_id
)
INSERT INTO refresh_tokens (session_id, token_hash, expires_at)
SELECT s.id, sha256(convert_to(split_part(u.email, '@', 1), 'UTF8')), now() + interval '1 day'
FROM s JOIN u ON u.id = s.user_id;
COMMIT;
