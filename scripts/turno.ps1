# Cambia de "turno" en el ordenador compartido: autor de los commits, cuenta que hace push y coautores.
# Uso (desde la raíz del repo):  .\scripts\turno.ps1 saul
param([Parameter(Mandatory)][ValidateSet("dan", "saul", "iker")][string]$quien)

# Rellenad con vuestros datos. El email debe ser uno verificado en la cuenta de GitHub
# (o el noreply: Settings > Emails > "ID+usuario@users.noreply.github.com").
$equipo = [ordered]@{
    dan  = @{ nombre = "Dan Vergara"; email = "EMAIL_DAN";  github = "USUARIO_GITHUB_DAN" }
    saul = @{ nombre = "Saul ...";    email = "EMAIL_SAUL"; github = "USUARIO_GITHUB_SAUL" }
    iker = @{ nombre = "Iker ...";    email = "EMAIL_IKER"; github = "USUARIO_GITHUB_IKER" }
}

$yo = $equipo[$quien]

# 1. Autor de los commits (solo en este repositorio, no cambia la config global)
git config user.name  $yo.nombre
git config user.email $yo.email

# 2. Cuenta de GitHub que hace el push
gh auth switch --user $yo.github
if ($LASTEXITCODE -ne 0) { Write-Warning "Haz antes 'gh auth login' con la cuenta de $($yo.nombre)"; exit 1 }

# 3. Los otros dos quedan como coautores en cada commit (lo añade el hook prepare-commit-msg)
$gitDir = git rev-parse --git-dir
$coautores = foreach ($k in $equipo.Keys) {
    if ($k -ne $quien) { "$($equipo[$k].nombre) <$($equipo[$k].email)>" }
}
[IO.File]::WriteAllText((Join-Path $gitDir "coautores.txt"), ($coautores -join "`n") + "`n")

Write-Host "Turno de $($yo.nombre) (push como @$($yo.github)). Coautores: $($coautores -join ', ')"
Write-Host "Para trabajar sin coautores (alguien solo): borra $gitDir\coautores.txt"
