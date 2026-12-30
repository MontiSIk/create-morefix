param(
    [string]$Version = '0.5.22',
    [string]$Meta = (Join-Path $env:APPDATA 'ModrinthApp/meta'),
    [string]$Profile = (Join-Path $env:APPDATA 'ModrinthApp/profiles/Kriate'),
    [string]$Encased = (Join-Path $Profile 'mods/Create Encased-1.21.1-1.9.0-ht2.jar'),
    [switch]$CreateOnly,
    [switch]$WithCopycats
)
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot -Parent
$jdk=Split-Path (Split-Path (Get-Command javac.exe).Source)
$mod=Join-Path $root "dist/create-more-fix-$Version-mc1.21.1.jar"
$scratch=Join-Path $root ('build/casing/'+[DateTime]::Now.ToString('yyyyMMdd-HHmmss-fff'))
$runDir=Join-Path $scratch 'run'
Write-Output $runDir
New-Item -ItemType Directory -Force "$runDir/mods","$scratch/classes/META-INF","$scratch/natives" | Out-Null
$cp=(Get-Content "$env:TEMP/kriate-catwalk-compile/javac.args")[6].Trim('"')+';'+$mod
$compile=@('--release','21','-proc:none','-encoding','UTF-8','-classpath',('"'+$cp.Replace('\','/')+'"'),'-d',('"'+$scratch.Replace('\','/')+'/classes"'),('"'+$root.Replace('\','/')+'/qa/src/dev/kriate/catwalk/qa/CasingQa.java"'))
[IO.File]::WriteAllLines("$scratch/qa.args",$compile,[Text.UTF8Encoding]::new($false))
& "$jdk/bin/javac.exe" "@$scratch/qa.args"
if($LASTEXITCODE){throw 'QA compile error'}
Set-Content "$scratch/classes/META-INF/neoforge.mods.toml" 'modLoader="javafml"
loaderVersion="[4,)"
license="MIT"
[[mods]]
modId="casing_qa"
version="1.0"
displayName="MoreFix casing tests"'
& "$jdk/bin/jar.exe" --create --file "$runDir/mods/casing-qa.jar" -C "$scratch/classes" .
if($LASTEXITCODE){throw 'QA packaging error'}
Copy-Item -LiteralPath $mod,"$Profile/mods/create-1.21.1-6.0.10.jar" -Destination "$runDir/mods"
if(!$CreateOnly){Copy-Item -LiteralPath $Encased -Destination "$runDir/mods"}
if($WithCopycats){Copy-Item -LiteralPath "$Profile/mods/copycats-3.0.4+mc.1.21.1-neoforge.jar","$Profile/mods/createdeco-2.1.3.jar" -Destination "$runDir/mods"}
foreach($native in Get-ChildItem "$Meta/natives/1.21.1-21.1.228" -File){$target=Join-Path "$scratch/natives" $native.Name;if(!(Test-Path $target)){Copy-Item -LiteralPath $native.FullName -Destination $target}}
$version='1.21.1-21.1.228'
$v=Get-Content -LiteralPath "$Meta/versions/$version/$version.json" -Raw | ConvertFrom-Json
$libraries="$Meta/libraries"
$jars=@()
foreach($lib in $v.libraries){
    $allowed=$true
    if($lib.rules){$allowed=$false;foreach($rule in $lib.rules){if(($null -eq $rule.os -or ($rule.os.name -eq 'windows' -and ($null -eq $rule.os.arch -or $rule.os.arch -ne 'x86')))){$allowed=$rule.action -eq 'allow'}}}
    if(!$allowed -or $lib.include_in_classpath -eq $false){continue}
    $path=$lib.downloads.artifact.path
    if(!$path){$parts=$lib.name.Split(':');$base=$parts[1]+'-'+$parts[2];if($parts.Count -gt 3){$base+='-'+$parts[3]};$path=$parts[0].Replace('.','/')+'/'+$parts[1]+'/'+$parts[2]+'/'+$base+'.jar'}
    $full=Join-Path $libraries $path
    if(!(Test-Path -LiteralPath $full)){throw "Missing library: $full"}
    $jars+=$full
}
$jars+="$Meta/versions/$version/$version.jar"
$classpath=($jars -join ';').Replace('\','/')
$variables=@{
    natives_directory="$scratch/natives";launcher_name='CatwalkQA';launcher_version='1';classpath=$classpath;
    library_directory=$libraries;classpath_separator=';';version_name=$version;auth_player_name='CatwalkQA';
    game_directory='.';assets_root="$Meta/assets";assets_index_name='17';auth_uuid='00000000000000000000000000000001';
    auth_access_token='0';clientid='0';auth_xuid='0';user_type='legacy';version_type='release'
}
$argsOut=@('-Xmx3G','-Dfile.encoding=UTF-8')
$argsOut+=@($v.arguments.jvm | Where-Object {$_ -is [string]})
$argsOut+=$v.mainClass
$argsOut+=@($v.arguments.game | Where-Object {$_ -is [string]})
$argsOut+=@('--width','854','--height','480')
$expanded=@()
foreach($arg in $argsOut){foreach($key in $variables.Keys){$arg=$arg.Replace('${'+$key+'}',[string]$variables[$key])};$expanded+='"'+$arg.Replace('\','/')+'"'}
[IO.File]::WriteAllLines("$scratch/launch-qa.args",$expanded,[Text.UTF8Encoding]::new($false))
Set-Content "$runDir/options.txt" @('version:3955','onboardAccessibility:false','pauseOnLostFocus:false','renderDistance:5','simulationDistance:5','soundCategory_master:0.0')
$p=Start-Process "$jdk/bin/java.exe" -ArgumentList ('"@'+$scratch+'/launch-qa.args"') -WorkingDirectory $runDir -WindowStyle Hidden -RedirectStandardOutput "$runDir/stdout.log" -RedirectStandardError "$runDir/stderr.log" -PassThru
if(!$p.WaitForExit(150000)){$p.Kill();throw "Timeout in $runDir"}
if(!(Test-Path "$runDir/results.txt")){Get-Content "$runDir/stderr.log" -Tail 10;throw "No QA result in $runDir"}
Get-Content "$runDir/results.txt"
if(!(Select-String -Quiet -Path "$runDir/results.txt" -Pattern '^PASS ')){throw 'Casing regression'}
