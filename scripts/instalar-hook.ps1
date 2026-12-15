# Instala el hook en este repositorio. Ejecutar una vez:  .\scripts\instalar-hook.ps1
$hooks = Join-Path (git rev-parse --git-dir) "hooks"
Copy-Item "$PSScriptRoot\prepare-commit-msg" (Join-Path $hooks "prepare-commit-msg") -Force
Write-Host "Hook instalado en $hooks"
