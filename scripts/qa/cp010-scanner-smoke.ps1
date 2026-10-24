param([Parameter(Mandatory=$true)][string]$AdbPath,[Parameter(Mandatory=$true)][string]$Serial,[Parameter(Mandatory=$true)][string]$OutputDir,[int]$AdbPort=5047,[switch]$StartSimulation)
$ErrorActionPreference='Stop'
New-Item -ItemType Directory -Force $OutputDir|Out-Null
$results=New-Object System.Collections.Generic.List[string]
function Adb { & $AdbPath -P $AdbPort -s $Serial @args }
function AssertFocus {
 $focus=(Adb shell dumpsys window|Select-String 'mCurrentFocus=')-join ''
 if($focus -notmatch 'win.fantest.autodiag/'){throw 'Foreground changed; no further taps or captures'}
}
function Ui {
 AssertFocus
 Adb shell rm -f /sdcard/Download/cp010-qa.xml|Out-Null
 $dump=(Adb shell uiautomator dump --compressed /sdcard/Download/cp010-qa.xml)-join ''
 if($LASTEXITCODE -ne 0 -or $dump -match 'ERROR'){throw 'Fresh UI dump unavailable; no stale coordinates will be used'}
 [xml]((Adb shell cat /sdcard/Download/cp010-qa.xml)-join '')
}
function Tap([string]$text) {
 $doc=Ui
 $node=$doc.SelectNodes('//node')|Where-Object {($_.text -eq $text -or $_.'content-desc' -eq $text) -and $_.enabled -ne 'false'}|Select-Object -First 1
 if($null -eq $node){throw ('Missing enabled action: '+$text)}
 $n=[regex]::Matches($node.bounds,'\d+')|ForEach-Object{[int]$_.Value}
 if($n.Count -ne 4 -or $n[2]-le $n[0] -or $n[3]-le $n[1]){throw 'Action has no visible bounds'}
 Adb shell input tap ([int](($n[0]+$n[2])/2)) ([int](($n[1]+$n[3])/2))|Out-Null
 Start-Sleep -Milliseconds 250
 $results.Add('Tapped: '+$text)
}
function Capture([string]$name) {
 $doc=Ui
 Adb pull /sdcard/Download/cp010-qa.xml (Join-Path $OutputDir ($name+'.xml'))|Out-Null
 AssertFocus
 Adb shell screencap -p /sdcard/Download/cp010-qa.png
 Adb pull /sdcard/Download/cp010-qa.png (Join-Path $OutputDir ($name+'.png'))|Out-Null
 $texts=@($doc.SelectNodes('//node')|Where-Object{$_.text}|ForEach-Object{$_.text})
 $results.Add($name+': '+($texts -join ' | '))
 return $doc
}
try {
 Adb shell am start -W -n win.fantest.autodiag/com.fr3ts0n.ecu.gui.androbd.MainActivity|Out-Null
 $doc=Capture 'scanner-offline'
 $session=$doc.SelectNodes('//node')|Where-Object{$_.text -eq 'Session'}|Select-Object -First 1
 $session.bounds|Set-Content (Join-Path $OutputDir 'session-button-bounds.txt')
 foreach($view in @('Live data','Vehicle info','Fault codes','Freeze frame','Live data')){Tap $view;$null=Capture ($view.Replace(' ','-').ToLower())}
 Tap 'All readings';$null=Capture 'all-readings'
 Tap 'Dashboard';$null=Capture 'dashboard'
 if($StartSimulation){
  Tap 'Session';Tap 'Start simulated session';$null=Capture 'simulation-confirmation';Tap 'Start simulation'
  Start-Sleep -Seconds 3
  AssertFocus
  Adb shell screencap -p /sdcard/Download/cp010-sim.png
  Adb pull /sdcard/Download/cp010-sim.png (Join-Path $OutputDir 'simulated-dashboard.png')|Out-Null
  $results.Add('Explicit simulation started. Inspect screenshot; no adapter selected.')
 }
} finally {
 $results|Set-Content (Join-Path $OutputDir 'results.txt')
 $results|ForEach-Object{$_}
}
