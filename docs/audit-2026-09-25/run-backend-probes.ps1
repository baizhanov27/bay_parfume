$ErrorActionPreference = 'Stop'
$repoPath = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$reportPath = Join-Path $repoPath 'target/surefire-reports/TEST-kz.bay.parfume.modules.identity.application.AuthServiceTest.xml'
if (-not (Test-Path -LiteralPath $reportPath)) { throw 'Run mvnw.cmd test first.' }
[xml]$testReport = Get-Content -LiteralPath $reportPath
$testClasspath = ($testReport.testsuite.properties.property | Where-Object name -eq 'java.class.path').value
& java --class-path $testClasspath (Join-Path $PSScriptRoot 'BackendProbes.java')
if ($LASTEXITCODE -ne 0) { throw 'Audit probes failed.' }
