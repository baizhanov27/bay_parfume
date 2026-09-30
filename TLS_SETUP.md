# Production HTTPS

1. Point your public DNS name to the server. Obtain a trusted certificate for this name using your certificate provider. Store `fullchain.pem` and `privkey.pem` in a protected directory outside this repository. If using symlinks, their targets must also be available inside the mounted directory.
2. Set `TLS_CERT_DIR` in `.env.server` to that absolute directory. Set `FRONTEND_ORIGIN` and `CORS_ALLOWED_ORIGINS` to `https://YOUR_DOMAIN` (without a trailing slash). Replace all example passwords and the JWT secret. Do not use an IP/HTTP URL for login or password setup.
3. Open TCP ports 80 and 443. Run `docker compose --env-file .env.server -f docker-compose.server.yml up -d --build`. Missing certificates prevent nginx from starting; HTTP is not a fallback.
4. Verify from a different machine: `curl -I http://YOUR_DOMAIN/` returns 308 and an HTTPS Location; `curl -I https://YOUR_DOMAIN/` succeeds without `-k`; `curl https://YOUR_DOMAIN/api/health` succeeds. Check login and a newly issued setup link in a browser. Do not submit real credentials to HTTP during testing.
5. Renew certificates before expiry and reload nginx with `docker compose --env-file .env.server -f docker-compose.server.yml exec frontend nginx -s reload`. Use the same protected directory so the renewed files stay visible to the container.

The production nginx configuration terminates TLS, sends HSTS, and replaces client-supplied forwarding headers. Backend port 8081 is not published. Tomcat trusts only the configured frontend address (`172.30.27.10` by default). If the Docker subnet overlaps another network, change `APP_NETWORK_SUBNET`, `FRONTEND_PROXY_IP`, and the exact-IP regex `TRUSTED_PROXY_PATTERN` together. Do not set a wildcard trust regex. Outside production compose, proxy trust defaults to empty: rate limits then use the direct peer address.

This configuration assumes nginx is the public edge. An additional load balancer requires a reviewed trust chain. The in-memory rate limiter is per backend instance; multiple replicas require a shared limiter.

Security upgrade notes: migration 018 revokes existing refresh tokens, so users must sign in again. Passwords must fit within 72 UTF-8 bytes; old longer passwords are rejected and require an administrative recovery procedure. No password is silently truncated. Access JWTs already issued remain valid until expiry unless the user is disabled. Migration and external HTTPS acceptance must pass before release.
