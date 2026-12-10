[CmdletBinding()]
param(
    [ValidateRange(1, 65535)] [int]$WebPort = 8090,
    [ValidateRange(1, 65535)] [int]$DatabasePort = 33306,
    [string]$Java = 'C:\Program Files\Java\jdk-25.0.2\bin\java.exe',
    [string]$MySqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'
$runtime = Join-Path $PSScriptRoot '.warehouse-local'
$dataDirectory = Join-Path $runtime 'mysql-data'
$passwordFile = Join-Path $runtime 'mysql-app.txt'
$jwtFile = Join-Path $runtime 'jwt-key.txt'
$jar = Join-Path $PSScriptRoot 'target\warehouse-postgresql.jar'
$mysql = Join-Path $MySqlBin 'mysql.exe'
$mysqld = Join-Path $MySqlBin 'mysqld.exe'
$url = "http://127.0.0.1:$WebPort"

function Test-LocalPort([int]$Port) {
    $client = New-Object Net.Sockets.TcpClient
    try {
        $connection = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (!$connection.AsyncWaitHandle.WaitOne(500)) { return $false }
        $client.EndConnect($connection)
        return $true
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Test-App {
    try {
        $health = Invoke-RestMethod "$url/api/v1/health" -TimeoutSec 2
        return $health.status -eq 'UP'
    } catch {
        return $false
    }
}

try {
    foreach ($file in @($Java, $mysql, $mysqld, $jar, $passwordFile, $jwtFile,
            (Join-Path $dataDirectory 'auto.cnf'))) {
        if (!(Test-Path -LiteralPath $file)) {
            throw "Required local file is missing: $file. Restore the local setup or rebuild the JAR first."
        }
    }

    if (!(Test-LocalPort $DatabasePort)) {
        Write-Host 'Starting local MySQL...'
        $arguments = '--no-defaults --datadir="' + $dataDirectory +
            '" --bind-address=127.0.0.1 --port=' + $DatabasePort +
            ' --mysqlx=OFF --log-error="' + (Join-Path $runtime 'mysql-server.log') + '"'
        $database = Start-Process -FilePath $mysqld -ArgumentList $arguments -WindowStyle Hidden -PassThru
        $deadline = (Get-Date).AddSeconds(60)
        while (!(Test-LocalPort $DatabasePort)) {
            if ($database.HasExited -or (Get-Date) -gt $deadline) {
                throw "MySQL could not start. Read $runtime\mysql-server.log"
            }
            Start-Sleep -Seconds 1
        }
    }

    $dbPassword = [IO.File]::ReadAllText($passwordFile).Trim()
    $previousPassword = $env:MYSQL_PWD
    try {
        $env:MYSQL_PWD = $dbPassword
        & $mysql --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$DatabasePort" --connect-timeout=5 --user=warehouse --database=warehouse_db --execute='SELECT 1 FROM supplier_products LIMIT 1' --silent --skip-column-names | Out-Null
        if ($LASTEXITCODE -ne 0) {
            throw 'Could not access the local warehouse database. Check MySQL credentials and the SQL upgrade.'
        }
    } finally {
        $env:MYSQL_PWD = $previousPassword
    }
    Write-Host 'MySQL is ready.'

    if (!(Test-App)) {
        if (Test-LocalPort $WebPort) { throw "Port $WebPort is occupied by another service." }
        $env:SPRING_PROFILES_ACTIVE = 'dev'
        $env:DB_URL = "jdbc:mysql://127.0.0.1:$DatabasePort/warehouse_db?connectionTimeZone=UTC&allowPublicKeyRetrieval=true"
        $env:DB_USER = 'warehouse'
        $env:DB_PASSWORD = $dbPassword
        $env:JWT_SECRET = [IO.File]::ReadAllText($jwtFile).Trim()
        $env:WAREHOUSE_DEMO = 'false'
        $env:WAREHOUSE_ADMIN_PASSWORD = ''
        Write-Host 'Starting the warehouse application...'
        $arguments = '-jar "' + $jar + '" --server.address=127.0.0.1 --server.port=' + $WebPort
        $application = Start-Process -FilePath $Java -ArgumentList $arguments -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $runtime 'app.log') -RedirectStandardError (Join-Path $runtime 'app-error.log')
        $deadline = (Get-Date).AddSeconds(90)
        while (!(Test-App)) {
            if ($application.HasExited -or (Get-Date) -gt $deadline) {
                throw "Application could not start. Read $runtime\app.log and app-error.log"
            }
            Start-Sleep -Seconds 1
        }
    }

    Write-Host "Application is ready: $url"
    Write-Host 'MySQL and the application keep running in the background.'
    if (!$NoBrowser) { Start-Process $url }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
