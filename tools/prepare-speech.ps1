# Run from PowerShell before first Gradle sync. No network work happens inside the APK.
$ErrorActionPreference = 'Stop'
$cache = Join-Path (Split-Path $PSScriptRoot -Parent) '.speech'
$assets = Join-Path $cache 'assets'
New-Item -ItemType Directory -Path $assets -Force | Out-Null

function Get-VerifiedSpeechFile([string]$Url, [string]$OutputPath, [string]$Expected) {
    if ((Test-Path -LiteralPath $OutputPath) -and
        (Get-FileHash $OutputPath -Algorithm SHA256).Hash -eq $Expected) { return }
    $pending = "$OutputPath.partial"
    curl.exe --fail --silent --show-error --location --retry 3 $Url --output $pending
    if ($LASTEXITCODE -ne 0 -or (Get-FileHash $pending -Algorithm SHA256).Hash -ne $Expected) {
        throw "Unable to verify $OutputPath"
    }
    Move-Item -LiteralPath $pending -Destination $OutputPath -Force
}

$archive = Join-Path $cache 'source.tar.gz'
Get-VerifiedSpeechFile 'https://codeload.github.com/ggml-org/whisper.cpp/tar.gz/refs/tags/v1.9.6' $archive '7ab15dc88022d2425ad94dcffd8abbf1b6d7018089b4e48d6b40780738e0b445'
tar.exe -xf $archive -C $cache
if ($LASTEXITCODE -ne 0) { throw 'Whisper extraction failed' }
Get-VerifiedSpeechFile 'https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1/ggml-tiny-q5_1.bin?download=true' (Join-Path $assets 'ggml-tiny-q5_1.bin') '818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7'
Write-Output 'Verified whisper.cpp 1.9.6 and multilingual Whisper Tiny Q5_1.'
