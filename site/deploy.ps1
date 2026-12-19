param([switch]$LocalOnly)

$ErrorActionPreference = 'Stop'
$siteDir = Join-Path $PSScriptRoot '269278'
$srcDir = Join-Path $siteDir 'homepage-src'
$outDir = Join-Path $env:TEMP 'tocomic-269278-build'
$key = Join-Path $env:USERPROFILE '.ssh\gptvoice_id_ed25519'
$server = 'root@101.37.21.166'
$webroot = '/www/wwwroot/269278.xyz'

$oldEntry = '{title:`deepseek用量分析`,description:`导入 usage_data 压缩包，本地分析 token、费用和自定义模型成本对比。`,href:`./analysis/index.html`}'
$newEntry = '{title:`toComic`,description:`逛展行程规划：展台清单、时间备注、CPP 链接导入、场馆地图与云同步。`,href:`./tocomic/index.html`}'

$utf8 = New-Object System.Text.UTF8Encoding($false)
$js = [System.IO.File]::ReadAllText((Join-Path $srcDir 'assets\index-RevJYoYw.js'), [System.Text.Encoding]::UTF8)
if ($js.IndexOf($oldEntry) -lt 0) { throw 'homepage entry not found' }
$newJs = $js.Replace($oldEntry, $newEntry)
$sha = [System.Security.Cryptography.SHA256]::Create().ComputeHash([System.Text.Encoding]::UTF8.GetBytes($newJs))
$hash = -join ($sha[0..3] | ForEach-Object { $_.ToString('x2') })
$assetName = "index-$hash.js"

if (Test-Path $outDir) { Remove-Item $outDir -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$outDir\assets" | Out-Null
[System.IO.File]::WriteAllText("$outDir\assets\$assetName", $newJs, $utf8)
$html = [System.IO.File]::ReadAllText((Join-Path $srcDir 'index.html'), [System.Text.Encoding]::UTF8)
$newHtml = $html.Replace('assets/index-RevJYoYw.js', "assets/$assetName")
[System.IO.File]::WriteAllText("$outDir\index.html", $newHtml, $utf8)
Write-Host "[build] homepage -> $assetName"

if ($LocalOnly) { exit 0 }

$backup = ssh -i $key -o BatchMode=yes -o StrictHostKeyChecking=accept-new $server "ts=`$(date +%Y%m%d-%H%M%S); mkdir -p /root/269278-backup-`$ts; cp $webroot/index.html /root/269278-backup-`$ts/index.html; cp $webroot/assets/index-RevJYoYw.js /root/269278-backup-`$ts/index-RevJYoYw.js; echo /root/269278-backup-`$ts"
if ($LASTEXITCODE -ne 0) { throw 'backup failed' }
Write-Host "[backup] $backup"
ssh -i $key -o BatchMode=yes $server "mkdir -p $webroot/tocomic"

scp -i $key -o BatchMode=yes "$siteDir\tocomic\index.html" "${server}:$webroot/tocomic/index.html"
if ($LASTEXITCODE -ne 0) { throw 'scp tocomic index failed' }
scp -i $key -o BatchMode=yes "$siteDir\tocomic\style.css" "${server}:$webroot/tocomic/style.css"
if ($LASTEXITCODE -ne 0) { throw 'scp tocomic css failed' }
scp -i $key -o BatchMode=yes "$siteDir\tocomic\favicon.svg" "${server}:$webroot/tocomic/favicon.svg"
if ($LASTEXITCODE -ne 0) { throw 'scp tocomic favicon failed' }
scp -i $key -o BatchMode=yes "$outDir\assets\$assetName" "${server}:$webroot/assets/$assetName"
if ($LASTEXITCODE -ne 0) { throw 'scp homepage js failed' }
scp -i $key -o BatchMode=yes "$outDir\index.html" "${server}:$webroot/index.html"
if ($LASTEXITCODE -ne 0) { throw 'scp homepage index failed' }

ssh -i $key -o BatchMode=yes $server "chown -R www:www $webroot/tocomic $webroot/assets/$assetName $webroot/index.html && ls -l $webroot/index.html $webroot/assets/$assetName $webroot/tocomic/"
if ($LASTEXITCODE -ne 0) { throw 'chown failed' }
Write-Host '[ok] deployed https://269278.xyz/tocomic/'
