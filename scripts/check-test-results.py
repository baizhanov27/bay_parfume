from pathlib import Path
import xml.etree.ElementTree as ET
files=list(Path('target/surefire-reports').glob('TEST-*.xml'))
assert files, 'No test reports'
for file in files:
    suite=ET.parse(file).getroot()
    assert all(int(suite.get(k,0)) == 0 for k in ('failures','errors','skipped')), f'Failed or skipped tests: {file}'
print(f'PASS: {len(files)} suites, no failures/errors/skips')
