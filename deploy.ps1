param(
  [string]$VpsHost = "104.225.157.108",
  [string]$VpsUser = "deploy",
  [string]$KeyPath = "$env:USERPROFILE\.ssh\id_ed25519",
  [string]$RemoteDir = "/opt/apps/toolworkshop",
  [string]$SiteUrl = "https://toolworkshop.net",
  [switch]$FrontendOnly,
  [switch]$NoBuild,
  [switch]$SkipOnlineCheck
)

$ErrorActionPreference = "Stop"

$ProjectRoot = $PSScriptRoot
$LocalBackend = Join-Path $ProjectRoot "backend"
$LocalFrontend = Join-Path $ProjectRoot "frontend"
$LocalCompose = Join-Path $ProjectRoot "docker-compose.yml"
$LocalCaddyfile = Join-Path $ProjectRoot "Caddyfile"
$Target = "${VpsUser}@${VpsHost}"
$DeployStamp = Get-Date -Format "yyyyMMddHHmmss"
$RemoteFrontendNext = "${RemoteDir}/frontend.next-${DeployStamp}"

function Assert-PathExists {
  param(
    [string]$Path,
    [string]$Name
  )

  if (!(Test-Path $Path)) {
    throw "Cannot find $Name`: $Path"
  }
}

function Invoke-Native {
  param(
    [Parameter(Mandatory = $true)]
    [string]$FilePath,

    [string[]]$Arguments = @(),

    [string]$Description = ""
  )

  if ($Description) {
    Write-Host $Description
  }

  & $FilePath @Arguments
  if ($LASTEXITCODE -ne 0) {
    if ($Description) {
      throw "$Description failed with exit code $LASTEXITCODE"
    }
    throw "$FilePath failed with exit code $LASTEXITCODE"
  }
}

function Invoke-Remote {
  param(
    [Parameter(Mandatory = $true)]
    [string]$Command
  )

  Invoke-Native -FilePath "ssh" -Arguments @("-i", $KeyPath, $Target, $Command) -Description "Remote command: $Command"
}

function Copy-ToRemote {
  param(
    [Parameter(Mandatory = $true)]
    [string[]]$Sources,

    [Parameter(Mandatory = $true)]
    [string]$Destination,

    [switch]$Recursive
  )

  $Arguments = @("-i", $KeyPath)
  if ($Recursive) {
    $Arguments += "-r"
  }
  $Arguments += $Sources
  $Arguments += $Destination
  Invoke-Native -FilePath "scp" -Arguments $Arguments
}

function Test-OnlineUrl {
  param(
    [Parameter(Mandatory = $true)]
    [string]$Url,

    [switch]$WarnOnly
  )

  Write-Host "Checking $Url"
  $Status = & curl.exe -k -L -s -o NUL -w "%{http_code}" $Url
  if ($LASTEXITCODE -ne 0) {
    $Message = "curl.exe failed for $Url with exit code $LASTEXITCODE"
    if ($WarnOnly) {
      Write-Warning $Message
      return
    }
    throw $Message
  }
  if ($Status -lt 200 -or $Status -ge 400) {
    $Message = "Online check failed: $Url returned HTTP $Status"
    if ($WarnOnly) {
      Write-Warning $Message
      return
    }
    throw $Message
  }
  Write-Host "OK $Status $Url"
}

Assert-PathExists $KeyPath "SSH key"
Assert-PathExists $LocalFrontend "frontend directory"
Assert-PathExists $LocalCompose "docker-compose.yml"
Assert-PathExists $LocalCaddyfile "Caddyfile"

if (!$FrontendOnly) {
  Assert-PathExists $LocalBackend "backend directory"
}

Write-Host "== Deploy target =="
Write-Host "Host:   $Target"
Write-Host "Remote: $RemoteDir"
Write-Host ""

Write-Host "== 1) Prepare remote directories =="
Invoke-Remote "mkdir -p '$RemoteDir'"

if (!$FrontendOnly) {
  Write-Host ""
  Write-Host "== 2) Upload backend directory =="
  Invoke-Remote "rm -rf '$RemoteDir/backend.next' && mkdir -p '$RemoteDir/backend.next'"
  Copy-ToRemote -Recursive -Sources @($LocalBackend) -Destination "${Target}:${RemoteDir}/backend.next/"
  Invoke-Remote "rm -rf '$RemoteDir/backend' && mv '$RemoteDir/backend.next/backend' '$RemoteDir/backend' && rm -rf '$RemoteDir/backend.next'"
} else {
  Write-Host ""
  Write-Host "== 2) Skip backend upload: FrontendOnly =="
}

Write-Host ""
Write-Host "== 3) Upload frontend contents to staging directory =="
$FrontendItems = Get-ChildItem -LiteralPath $LocalFrontend -Force
if ($FrontendItems.Count -eq 0) {
  throw "Frontend directory is empty: $LocalFrontend"
}

Invoke-Remote "rm -rf '$RemoteFrontendNext' && mkdir -p '$RemoteFrontendNext'"
Copy-ToRemote -Recursive -Sources @($FrontendItems.FullName) -Destination "${Target}:${RemoteFrontendNext}/"
Invoke-Remote "test -f '$RemoteFrontendNext/index.html' && test -f '$RemoteFrontendNext/run.html' && test -f '$RemoteFrontendNext/result.html' && test -f '$RemoteFrontendNext/assets/css/style.css' && test -f '$RemoteFrontendNext/assets/js/lang-switcher.js'"
Invoke-Remote "rm -rf '$RemoteDir/frontend.prev' && if [ -d '$RemoteDir/frontend' ]; then cp -a '$RemoteDir/frontend' '$RemoteDir/frontend.prev'; else mkdir -p '$RemoteDir/frontend'; fi && find '$RemoteDir/frontend' -mindepth 1 -maxdepth 1 -exec rm -rf {} + && cp -a '$RemoteFrontendNext/.' '$RemoteDir/frontend/' && rm -rf '$RemoteFrontendNext'"
Invoke-Remote "test -f '$RemoteDir/frontend/index.html' && test -f '$RemoteDir/frontend/run.html' && test -f '$RemoteDir/frontend/result.html' && test -f '$RemoteDir/frontend/assets/css/style.css' && test -f '$RemoteDir/frontend/assets/js/lang-switcher.js'"

Write-Host ""
Write-Host "== 4) Upload compose and Caddyfile =="
Copy-ToRemote -Sources @($LocalCompose, $LocalCaddyfile) -Destination "${Target}:${RemoteDir}/"

if ($FrontendOnly) {
  Write-Host ""
  Write-Host "== 5) Refresh Caddy container without backend rebuild =="
  Invoke-Remote "cd '$RemoteDir' && docker compose --env-file .env up -d --no-build --force-recreate caddy && docker compose ps"
} elseif ($NoBuild) {
  Write-Host ""
  Write-Host "== 5) Skip remote build: NoBuild =="
} else {
  Write-Host ""
  Write-Host "== 5) Build and restart on VPS =="
  Invoke-Remote "cd '$RemoteDir' && docker compose --env-file .env up -d --build && docker compose ps"
}

if ($SkipOnlineCheck) {
  Write-Host ""
  Write-Host "== 6) Skip online check: SkipOnlineCheck =="
} else {
  Write-Host ""
  Write-Host "== 6) Online check =="
  $BaseUrl = $SiteUrl.TrimEnd("/")
  Test-OnlineUrl "${BaseUrl}/?v=$DeployStamp" -WarnOnly
  Test-OnlineUrl "${BaseUrl}/run.html?v=$DeployStamp" -WarnOnly
  Test-OnlineUrl "${BaseUrl}/result.html?v=$DeployStamp" -WarnOnly
  Test-OnlineUrl "${BaseUrl}/assets/css/style.css?v=$DeployStamp" -WarnOnly
}

Write-Host ""
Write-Host "Deploy done. Open $SiteUrl/?v=$DeployStamp and press Ctrl+F5 if the old page is cached."
