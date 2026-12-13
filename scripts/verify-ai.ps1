# 処理の意図: Gradleの軽量ビルド(compileKotlin等)を実行し、失敗時はAIのコンテキストを汚染しないようエラー要旨のみを抽出して返す
param(
    [switch]$IncludeDataGen # DataGen(:runData)の検証まで含めるかどうかのフラグ
)

$ErrorActionPreference = "Continue"

# オフラインモード・プレーン出力で余計な装飾とネットワーク待機を排除
$gradleArgs = @("compileKotlin", "--offline", "--console=plain", "--stacktrace")
if ($IncludeDataGen) {
    # ADDED: レシピや言語ファイルのRegistryObject欠落などを検知したい場合のみrunDataを追加
    $gradleArgs = @("compileKotlin", "runData", "--offline", "--console=plain", "--stacktrace")
}

# Gradleを実行し標準出力・標準エラーを結合してキャプチャ
$rawOutput = & .\gradlew.bat @gradleArgs 2>&1 | Out-String
$exitCode = $LASTEXITCODE

if ($exitCode -eq 0) {
    Write-Output "VERIFY_OK: compileKotlin succeeded with 0 errors."
    exit 0
}

# 失敗時: 生ログはファイルに退避(人間確認用)し、AIには圧縮ログのみ渡す
$logDir = "build/ai-harness"
if (-not (Test-Path $logDir)) { New-Item -ItemType Directory -Path $logDir | Out-Null }
$rawLogPath = "$logDir/last-error.log"
$rawOutput | Out-File -FilePath $rawLogPath -Encoding utf8

# 圧縮抽出ロジック: Kotlinエラー行(e:)・FAILUREブロック・Caused byの直下のみを拾う
$lines = $rawOutput -split "`r?`n"
$compressed = New-Object System.Collections.Generic.List[string]
$maxCapturedLines = 40 # コンテキスト圧迫を防ぐための最大出力行数制限

for ($i = 0; $i -lt $lines.Count; $i++) {
    $line = $lines[$i]

    # 1. Kotlin / Java コンパイラの直接エラー行
    if ($line -match "^e:\s+" -or $line -match "error:\s+") {
        $compressed.Add($line)
    }
    # 2. GradleのFAILURE概要と直後のWhat went wrongブロック
    elseif ($line -match "^FAILURE:" -or $line -match "^\*\s+What went wrong:") {
        $compressed.Add($line)
        for ($j = 1; $j -le 4 -and ($i + $j) -lt $lines.Count; $j++) {
            $compressed.Add($lines[$i + $j])
        }
    }
    # 3. 実行時例外(runData等でのRegistryObject未登録など)の根本原因
    elseif ($line -match "^Caused by:") {
        $compressed.Add($line)
        # スタックトレースのうち自MODパッケージを含む行だけを最大2行拾う
        $traceCount = 0
        for ($j = 1; $j -le 15 -and ($i + $j) -lt $lines.Count; $j++) {
            if ($lines[$i + $j] -match "expandedmekanism|ModLanguageProvider|ModRecipeProvider") {
                $compressed.Add($lines[$i + $j])
                $traceCount++
                if ($traceCount -ge 2) { break }
            }
        }
    }

    if ($compressed.Count -ge $maxCapturedLines) { break }
}

Write-Output "VERIFY_FAILED (ExitCode: $exitCode). Full log saved to $rawLogPath"
Write-Output "--- COMPRESSED ERROR SUMMARY ---"
if ($compressed.Count -gt 0) {
    $compressed -join "`n"
} else {
    # パターンに一致しない特殊エラー時は末尾25行だけをフォールバック出力
    ($lines | Select-Object -Last 25) -join "`n"
}
exit 1