-- Match the stored digest only. Never include the raw credential in a migration.
UPDATE refresh_token
SET revoked_at = CURRENT_TIMESTAMP, revoke_reason = 'Disclosed demo session'
WHERE token_hash = 'f0593af1076d351445d44dbdba3076337d93e44059542329189a2fccb6294b6c'
  AND revoked_at IS NULL;
