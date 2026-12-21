# Generates the release changelog sections from the commits between two refs.
# Writes NEW_LOGS / IMPROVE_LOGS / FIX_LOGS / OTHER_LOGS to $GITHUB_OUTPUT when running in Actions.
param(
    [Parameter(Mandatory = $true)][string]$From,
    [Parameter(Mandatory = $true)][string]$To,
    [string]$Repository = "thehardysaint/Mihori",
    [string]$Token = $env:GITHUB_TOKEN
)

$ErrorActionPreference = "Stop"
if ($PSVersionTable.PSVersion.Major -lt 6) {
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
}

$headers = @{
    Accept     = "application/vnd.github.v3+json"
    UserAgent  = "Mihori-Changelog"
}
if ($Token) { $headers.Authorization = "Bearer $Token" }

$uri = "https://api.github.com/repos/$Repository/compare/$From...$To"
$compare = Invoke-RestMethod -Uri $uri -Headers $headers

$entries = foreach ($commit in $compare.commits) {
    $firstLine = ($commit.commit.message -split "`n")[0].Trim()
    $author = if ($commit.author) { $commit.author.login } else { $commit.commit.author.name }
    $match = [regex]::Match($firstLine, '^(?<type>[A-Za-z]+)(\((?<scope>[^)]+)\))?!?:\s*(?<text>.+)$')
    if ($match.Success) {
        [pscustomobject]@{
            Type   = $match.Groups['type'].Value.ToLowerInvariant()
            Scope  = $match.Groups['scope'].Value
            Text   = $match.Groups['text'].Value
            Author = $author
        }
    } else {
        [pscustomobject]@{ Type = 'other'; Scope = ''; Text = $firstLine; Author = $author }
    }
}

$newTypes = @('feat')
$improveTypes = @('perf', 'refactor', 'improve', 'style', 'build', 'ci')
$fixTypes = @('fix')

function Format-Section($items) {
    if ($null -eq $items) { return "" }
    ($items | ForEach-Object {
        $prefix = if ($_.Scope) { "**$($_.Scope)**: " } else { "" }
        "- $prefix$($_.Text) (@$($_.Author))"
    }) -join "`n"
}

$sections = [ordered]@{
    NEW_LOGS     = Format-Section ($entries | Where-Object { $_.Type -in $newTypes })
    IMPROVE_LOGS = Format-Section ($entries | Where-Object { $_.Type -in $improveTypes })
    FIX_LOGS     = Format-Section ($entries | Where-Object { $_.Type -in $fixTypes })
    OTHER_LOGS   = Format-Section (
        $entries | Where-Object { $_.Type -notin ($newTypes + $improveTypes + $fixTypes) }
    )
}

if ($env:GITHUB_OUTPUT) {
    foreach ($key in $sections.Keys) {
        $delimiter = "EOF_$([guid]::NewGuid().ToString('N'))"
        "$key<<$delimiter`n$($sections[$key])`n$delimiter" | Out-File -FilePath $env:GITHUB_OUTPUT -Append -Encoding utf8
    }
} else {
    foreach ($key in $sections.Keys) {
        "===== $key ====="
        $sections[$key]
        ""
    }
}
