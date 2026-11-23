# Privacy and account lifecycle

Threadkeeper uses OIDC authentication and account-scoped PostgreSQL ownership. Task, schedule, focus, insight and reward records are personal account data. Authenticated exports remain subject to ownership checks and quotas. Browser data is scoped to the authenticated account; language and appearance preferences may remain on the device. Same-origin scripts and people with access to the browser profile can access local data.

Logout revokes the current session; all-device revocation is available through the protected authentication endpoint. Account deletion is an operator-mediated process using deploy/scripts/delete-account.sql only after verified ownership and explicit consent. It removes sessions and account-owned records transactionally. Never run it against real accounts as a test. Identity-provider account deletion is a separate operator action. Recovery depends on the identity provider; the application has no password reset or identity bypass.

Run deploy/scripts/cleanup.sql through the maintenance service to remove expired operational records. Retain active product data until account deletion. Keep encrypted backups for at most 30 days as the initial operating policy, restrict access and maintain a separate deletion ledger: restored data must have deletions reapplied before traffic resumes. Deletion from an active database does not immediately erase historical backups.

Operators must publish their actual controller identity, contact, hosting region, subprocessors and retention policy before release. This document is an implementation policy draft, not a published privacy notice. Do not use personal records or images as demo fixtures. No Personal database or backup is authorized for deployment testing.
