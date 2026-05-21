-- Replace the global unique constraint on account_number with a per-user composite constraint.
-- Two users can now use the same account number string (e.g., both have "1001"),
-- but a single user cannot have duplicate account numbers.
ALTER TABLE accounts DROP CONSTRAINT accounts_account_number_key;
ALTER TABLE accounts ADD CONSTRAINT accounts_owner_account_number_unique UNIQUE (owner_id, account_number);
