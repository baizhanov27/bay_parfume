# Production fixes patch report

## Baseline

- Archive: `BAY-parfume-v2-architecture(48).zip`
- Branch: `main`
- Commit: `3b2ba2cbe65f3808130e495e15ec71fe49675a5b`
- The supplied archive contains 149 pre-existing modified tracked files, largely caused by line-ending conversion. The patch is generated from a separate snapshot of the extracted archive and therefore contains only the changes described here.

## Audit findings coverage

| # | Finding | Priority | Status | Patch files | Verification |
|---|---|---|---|---|---|
| 1 | Secrets are present in local `.env` files and archive history | Critical | External rotation is still required; release-time tracked-file checks added | `scripts/verify-no-secrets.sh`, `scripts/create-release-archive.sh` | Run `scripts/verify-no-secrets.sh` |
| 2 | Telegram endpoints may run without secrets outside production | High | Already guarded in production by startup validation | `TelegramSecurityStartupValidator.java` (existing) | `TelegramSecurityStartupValidatorTest` |
| 3 | Password recovery is absent | High | Open: requires a separately approved user-identity recovery policy | — | — |
| 4 | Refresh token is stored in localStorage | High | Open: changing to HttpOnly cookies changes the authentication and deployment contract | — | — |
| 5 | Image Data URLs accept active or malformed content | High | Fixed for JPEG/PNG/WebP with decoded 5 MiB limit | `ImageDataUrlValidator.java`, perfume/bottle services | `ImageDataUrlValidatorTest` |
| 6 | Images are stored in PostgreSQL | High | External object storage is required; not falsely marked complete | — | — |
| 7 | Frontend is a large monolith | Medium | Open: broad refactoring is not safe in this cumulative hot-fix patch | — | Frontend regression suite required before refactor |
| 8 | Frontend tests are shallow | High | Critical sale idempotency smoke coverage added; full browser suite remains open | frontend smoke test | `npm test` |
| 9 | Sale creation is not idempotent | High | Fixed end to end | controller, service, entity, repository, frontend, migration 016 | backend unit tests and frontend test |
| 10 | Basic production HTTP hardening is incomplete | Medium | Fixed | `frontend/nginx.conf`, `application.yml`, env examples | Nginx/Compose runtime check |
| 11 | Docker containers have broad default privileges | Medium | Reduced | `docker-compose.server.yml` | `docker compose config`, runtime health checks |
| 12 | Reports aggregate large result sets in memory | Medium | Open: requires query/API performance work and production-size data | — | Load test required |
| 13 | Monitoring, backup, TLS and alerting are absent | High | External infrastructure work remains | — | Deployment acceptance test |

## External actions

Before production deployment:

1. Revoke and replace every Telegram, JWT, database and user credential exposed in the supplied archive and Git history.
2. Remove leaked values from remote Git history and invalidate all old sessions.
3. Configure HTTPS, DNS, firewall rules and trusted reverse-proxy addresses.
4. Provide object storage before removing image Data URLs from PostgreSQL.
5. Configure encrypted backups and perform a restore drill.
6. Configure monitoring, centralized logs and alerts.
7. Decide and approve the identity-verification policy for password recovery.
