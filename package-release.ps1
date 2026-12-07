param([string]$Version = '0.1.0')
Set-Location $PSScriptRoot
$ErrorActionPreference = 'Stop'

$name   = 'CampusLib'
$inDir  = 'target\jpackage-input'
$dist   = 'target\dist'
$zip    = "target\$name-win-v$Version.zip"
$modules = 'java.base,java.logging,java.sql,java.naming,java.xml,java.desktop,java.management,java.instrument,java.prefs,java.scripting,java.compiler,java.rmi,java.net.http,java.security.jgss,jdk.unsupported,jdk.xml.dom'

if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) { throw 'jpackage not found on PATH (needs a JDK).' }

& .\mvnw.cmd -B -ntp -DskipTests clean package
if ($LASTEXITCODE -ne 0) { throw 'Maven package failed.' }

& .\mvnw.cmd -B -ntp dependency:copy-dependencies "-DoutputDirectory=$inDir" -DincludeScope=runtime
if ($LASTEXITCODE -ne 0) { throw 'Copying dependencies failed.' }

$jar = Get-ChildItem 'target\campuslib-javafx-*.jar' | Where-Object { $_.Name -notmatch 'sources|javadoc' } | Select-Object -First 1
if (-not $jar) { throw 'Application jar not found in target.' }
Copy-Item $jar.FullName $inDir -Force

if (Test-Path "$dist\$name") { Remove-Item "$dist\$name" -Recurse -Force }

& jpackage --type app-image --name $name --app-version $Version `
  --input $inDir --main-jar $jar.Name --main-class com.team.campuslib.Launcher `
  --dest $dist --win-console --add-modules $modules --java-options '-Dfile.encoding=UTF-8'
if ($LASTEXITCODE -ne 0) { throw 'jpackage failed.' }

$readme = @"
CampusLib - live test build v$Version

1. Unzip the WHOLE folder (do not run from inside the zip).
2. Open the CampusLib folder and double-click CampusLib.exe.
3. Windows may show "Windows protected your PC" because the app is unsigned:
   click "More info" and then "Run anyway".
4. A console window opens next to the app. Keep it open while testing;
   if something goes wrong, send a screenshot of it.
5. Your data is stored locally in a campuslib.db file. Deleting that file resets the app.
"@
[IO.File]::WriteAllText((Join-Path $dist "$name\README.txt"), $readme)

Compress-Archive -Path "$dist\$name" -DestinationPath $zip -Force
"{0}  ({1:N1} MB)" -f $zip, ((Get-Item $zip).Length / 1MB)