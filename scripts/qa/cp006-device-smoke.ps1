param(
 [Parameter(Mandatory=$true)][string]$AdbPath,
 [Parameter(Mandatory=$true)][string]$Serial,
 [Parameter(Mandatory=$true)][string]$OutputDir,
 [int]$AdbPort=5047,
 [switch]$ConnectionsOnly
)
$ErrorActionPreference='Continue'
New-Item -ItemType Directory -Force $OutputDir | Out-Null
$results=New-Object System.Collections.Generic.List[string]
function Adb { & $AdbPath -P $AdbPort -s $Serial @args }
function Ui {
 Adb shell uiautomator dump /sdcard/cp006-window.xml | Out-Null
 [xml]((Adb shell cat /sdcard/cp006-window.xml) -join '')
}
function Tap([string]$text) {
 $doc=Ui
 $node=$doc.SelectNodes('//node') | Where-Object {$_.text -eq $text} | Select-Object -First 1
 if($null -eq $node){return $false}
 $n=[regex]::Matches($node.bounds,'\d+') | ForEach-Object {[int]$_.Value}
 Adb shell input tap ([int](($n[0]+$n[2])/2)) ([int](($n[1]+$n[3])/2)) | Out-Null
 Start-Sleep -Milliseconds 400
 return $true
}
function Capture([string]$name) {
 Adb shell screencap -p /sdcard/cp006-window.png
 Adb pull /sdcard/cp006-window.png (Join-Path $OutputDir ($name+'.png')) 2>$null | Out-Null
 Adb pull /sdcard/cp006-window.xml (Join-Path $OutputDir ($name+'.xml')) 2>$null | Out-Null
}
function Garage {
 Adb shell am start -f 0x04000000 -n win.fantest.autodiag/com.fr3ts0n.ecu.gui.androbd.GarageActivity | Out-Null
 Start-Sleep -Milliseconds 500
}
function Route([string]$label,[string]$prefix) {
 Garage
 if(!(Tap $label)) {
  if(!(Tap 'More') -or !(Tap $label)) {
   $results.Add($prefix+' '+$label+': FAIL navigation button missing')
   return
  }
 }
 $doc=Ui
 $texts=@($doc.SelectNodes('//node') | Where-Object {$_.text -ne ''} | ForEach-Object {$_.text})
 $results.Add($prefix+' '+$label+': opened | '+($texts -join ' | '))
 Capture ($prefix+'-'+$label.Replace(' ','-'))
}
Adb shell input keyevent KEYCODE_WAKEUP | Out-Null
$originalRotation=((Adb shell wm user-rotation) -join '').Trim()
$originalRotation | Set-Content (Join-Path $OutputDir 'original-rotation.txt')
try {
 if(!$ConnectionsOnly) { foreach($label in @('Garage','Scan','Live data','Fault codes','Reports','Connection','Resources','About')) { Route $label 'portrait' } }
 Adb shell am start -n win.fantest.autodiag/com.fr3ts0n.ecu.gui.androbd.MainActivity | Out-Null
 Start-Sleep -Milliseconds 700
 $doc=Ui
 $results.Add('Scanner offline: '+(($doc.SelectNodes('//node') | Where-Object {$_.text -ne ''} | ForEach-Object {$_.text}) -join ' | '))
 Capture 'scanner-offline'
 $results.Add('Scanner Connection tools action: '+(Tap 'Connection tools'))
 $doc=Ui; Capture 'bluetooth-connection'
 $results.Add('Classic route action: '+(Tap 'Choose Bluetooth Classic adapter'))
 Start-Sleep -Seconds 17
 $doc=Ui
 $status=$doc.SelectNodes('//node') | Where-Object {$_.text -match 'Discovery complete|Discovery timed out|Searching|Bluetooth Classic adapters'} | ForEach-Object {$_.text}
 $results.Add('Classic discovery: '+($status -join ' | '))
 Capture 'classic-discovery'
 Adb shell input keyevent KEYCODE_BACK | Out-Null
 $results.Add('Return to Bluetooth tools action: '+(Tap 'Connection tools'))
 $results.Add('BLE route action: '+(Tap 'Find Bluetooth LE adapter'))
 Start-Sleep -Seconds 23
 $doc=Ui
 $status=$doc.SelectNodes('//node') | Where-Object {$_.text -match '^BLE scan|^BLE discovery|^Bluetooth LE adapters'} | ForEach-Object {$_.text}
 $rows=@($doc.SelectNodes('//node') | Where-Object {$_.text -match 'serial service (not )?advertised'})
 $known=@($rows | Where-Object {$_.text -match 'known serial service advertised'})
 $results.Add('BLE discovery: '+($status -join ' | ')+'; visible peripherals='+$rows.Count+'; visible known serial profiles='+$known.Count)
 Capture 'ble-discovery-private'
 Adb shell input keyevent KEYCODE_BACK | Out-Null
 if(!$ConnectionsOnly -and $originalRotation -match '^(free|lock [0-3])$') {
  Adb shell wm user-rotation lock 1 | Out-Null
  Start-Sleep -Seconds 1
  foreach($label in @('Garage','Scan','Reports','Connection')) { Route $label 'landscape' }
 }
 Adb shell dumpsys gfxinfo win.fantest.autodiag | Set-Content (Join-Path $OutputDir 'gfxinfo.txt')
 $appPid=((Adb shell pidof win.fantest.autodiag) -join '').Trim()
 if($appPid -match '^\d+$') { Adb logcat -d --pid=$appPid -t 3000 | Set-Content (Join-Path $OutputDir 'app-logcat.txt') }
 Adb shell dumpsys package win.fantest.autodiag | Set-Content (Join-Path $OutputDir 'package.txt')
} finally {
 if($originalRotation -eq 'free') { Adb shell wm user-rotation free | Out-Null }
 elseif($originalRotation -match '^lock ([0-3])$') { Adb shell wm user-rotation lock $Matches[1] | Out-Null }
 Garage
 $results | Set-Content (Join-Path $OutputDir 'device-validation.txt') -Encoding utf8
}
$results | ForEach-Object {$_}
Write-Output ('RESTORED_ROTATION='+((Adb shell wm user-rotation) -join ''))