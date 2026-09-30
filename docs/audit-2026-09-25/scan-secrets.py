"""Read-only, redacted high-confidence scan of tracked text and reachable Git history."""
import json
import pathlib
import re
import subprocess

root = pathlib.Path(__file__).resolve().parents[2]
def git(*args):
    return subprocess.check_output(['git', *args], cwd=root)
patterns = {
    'telegram-bot-token': re.compile(rb'\b[0-9]{8,12}:AA[A-Za-z0-9_-]{30,}'),
    'private-key': re.compile(rb'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----'),
    'github-token': re.compile(rb'\bgh[pousr]_[A-Za-z0-9]{30,}'),
    'aws-access-id': re.compile(rb'\bAKIA[A-Z0-9]{16}\b'),
}
findings = []
seen = set()
commits = git('rev-list', 'HEAD').decode().splitlines()
for commit in commits:
    for row in git('ls-tree', '-r', commit).splitlines():
        metadata, raw_path = row.split(b'\t', 1)
        mode, kind, oid = metadata.split()
        if kind != b'blob' or oid in seen:
            continue
        seen.add(oid)
        data = git('cat-file', 'blob', oid.decode())
        if b'\0' in data[:8192]:
            continue
        path = raw_path.decode('utf-8', errors='replace')
        for name, pattern in patterns.items():
            for match in pattern.finditer(data):
                findings.append({'commit': commit[:12], 'path': path,
                                 'line': data[:match.start()].count(b'\n') + 1, 'type': name})

env_summary = []
for path in [root/'.env', root/'.env.server', root/'frontend/.env']:
    if not path.exists():
        continue
    values = {}
    for line in path.read_text(encoding='utf-8-sig').splitlines():
        if '=' in line and not line.lstrip().startswith('#'):
            key, value = line.split('=', 1)
            values[key.strip()] = value.strip()
    env_summary.append({'path': str(path.relative_to(root)), 'keys': sorted(values),
        'tracked': subprocess.run(['git','ls-files','--error-unmatch',str(path.relative_to(root))], cwd=root,
                                  stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL).returncode == 0,
        'productionMode': values.get('APP_PRODUCTION_MODE', 'not-set'),
        'testSeedEnabled': values.get('APP_SEED_TEST_DATA', 'not-set'),
        'jwtEqualsKnownPlaceholder': values.get('JWT_SECRET','') in {
            'replace-with-long-random-secret-for-dev-only', 'replace_with_long_random_secret_at_least_64_characters'},
        'telegramTokenPresent': bool(values.get('TELEGRAM_BOT_TOKEN'))})
    env_summary[-1].update({
        'registrationSecretPresent': bool(values.get('TELEGRAM_REGISTRATION_SECRET')),
        'webhookSecretPresent': bool(values.get('TELEGRAM_WEBHOOK_SECRET')),
        'registrationSecretRequired': values.get('TELEGRAM_REGISTRATION_SECRET_REQUIRED', 'not-set'),
        'webhookSecretRequired': values.get('TELEGRAM_WEBHOOK_SECRET_REQUIRED', 'not-set')})
result = {'reachableCommits':len(commits), 'uniqueBlobsScanned':len(seen),
          'highConfidenceMatches':findings, 'localEnvRedacted':env_summary,
          'limitation':'Pattern scan is not proof of absence of arbitrary secrets; remote/deleted unreachable history not scanned.'}
(root/'docs/audit-2026-09-25/secret-scan.json').write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
print(json.dumps(result, ensure_ascii=False, indent=2))
