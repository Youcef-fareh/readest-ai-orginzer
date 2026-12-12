$registryRoot = Join-Path $env:USERPROFILE '.cargo\registry\src'
$crate = Get-ChildItem -Path $registryRoot -Directory -Recurse -Filter 'espeak-rs-sys-0.2.0' |
  Select-Object -First 1

if (-not $crate) {
  throw 'Cargo did not fetch espeak-rs-sys 0.2.0.'
}

$encoding = New-Object System.Text.UTF8Encoding $false
# MSVC lacks this Clang/GCC include probe; zero makes eSpeak use its Windows fallback.
$compatDirectory = Join-Path $crate.FullName 'espeak-ng\src\include\compat'
$headers = Get-ChildItem -Path $compatDirectory -Filter '*.h' -File -Recurse |
  Where-Object { [System.IO.File]::ReadAllText($_.FullName).Contains('__has_include_next(') }

if (-not $headers) {
  throw 'No eSpeak headers using __has_include_next were found.'
}

foreach ($header in $headers) {
  $content = [System.IO.File]::ReadAllText($header.FullName)
  $macro = '#define __has_include_next(header) 0'
  if ($content.Contains($macro)) {
    continue
  }

  $newline = if ($content.Contains("`r`n")) { "`r`n" } else { "`n" }
  $fallback = @(
    '#if defined(_MSC_VER) && !defined(__has_include_next)'
    $macro
    '#endif'
    ''
  ) -join $newline
  [System.IO.File]::WriteAllText($header.FullName, $fallback + $content, $encoding)
}
