# 2026: the whole course in one command (Windows PowerShell 5.1+ / PowerShell 7).
#
#   .\run.ps1                 the whole course, step by step (database in Docker, reset before the run)
#   .\run.ps1 bpp             one step by name or number: .\run.ps1 7, several: .\run.ps1 ioc bpp
#   .\run.ps1 app             the original ApplicationRunner of 2022
#   .\run.ps1 test            unit + integration tests (mvnw verify)
#   .\run.ps1 reset           recreate the tables and the demo data
#   .\run.ps1 stop            stop the database and delete its volume
#
# Needs: Java 11+ and Docker. Maven is downloaded by mvnw.cmd. $env:DB_PORT = "5439" - another port.
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Args2)

$dbPort = if ($env:DB_PORT) { $env:DB_PORT } else { "5438" }
$env:DB_PORT = $dbPort
$dbUrl = "--spring.datasource.url=jdbc:postgresql://localhost:$dbPort/spring_database"
$jar = "target\spring-course.jar"
$javaOpts = @("-Dstdout.encoding=UTF-8", "-Dsun.stdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dsun.stderr.encoding=UTF-8")
$steps = "ioc context bfpp config profiles properties bpp events jpa"

function Invoke-Step([string]$what, [scriptblock]$block) {
    if ($what) { Write-Host ">>> $what" }
    & $block
    if ($LASTEXITCODE -ne 0) { throw ("failed (exit code $LASTEXITCODE)" + $(if ($what) { ": $what" } else { "" })) }
}

function Start-Db {
    Invoke-Step "database: docker compose up (port $dbPort)" { docker compose up -d --wait | Out-Null }
}

function Reset-Db {
    Invoke-Step "database: recreate tables and demo data (db/01_schema.sql, db/02_data.sql)" {
        docker compose exec -T db psql -q -v ON_ERROR_STOP=1 -U postgres -d spring_database `
            -f /docker-entrypoint-initdb.d/01_schema.sql -f /docker-entrypoint-initdb.d/02_data.sql
    }
}

function Build-Jar {
    Invoke-Step "build: mvnw package" { & .\mvnw.cmd -q -B "-DskipTests" package }
}

Push-Location $PSScriptRoot
try {
    $mode = if ($Args2 -and $Args2.Count -gt 0) { $Args2[0] } else { "course" }
    switch ($mode) {
        "course" {
            Start-Db; Reset-Db; Build-Jar
            Invoke-Step "" { & java @javaOpts -jar $jar $dbUrl }
        }
        "app" {
            Start-Db; Reset-Db; Build-Jar
            Invoke-Step "" { & java @javaOpts "-Dloader.main=spring.ApplicationRunner" -jar $jar $dbUrl }
        }
        "test" {
            Start-Db; Reset-Db
            Invoke-Step "tests: mvnw verify" { & .\mvnw.cmd -B verify "-Dspring.datasource.url=jdbc:postgresql://localhost:$dbPort/spring_database" }
        }
        "reset" { Start-Db; Reset-Db }
        "stop" { Invoke-Step "" { docker compose down -v } }
        { $_ -in "help", "-h", "--help" } {
            Get-Content $PSCommandPath -TotalCount 10 | Select-Object -Skip 1 | ForEach-Object { $_ -replace '^# ?', '' }
            Write-Host "Steps: $steps (or 1-9)"
        }
        default {
            Start-Db; Reset-Db; Build-Jar
            Invoke-Step "" { & java @javaOpts -jar $jar @Args2 $dbUrl }
        }
    }
    exit 0
}
catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
finally {
    Pop-Location
}
