param([Parameter(Mandatory=$true)][string]$AdbPath,[Parameter(Mandatory=$true)][string]$Serial,[Parameter(Mandatory=$true)][string]$OutputDir,[int]$AdbPort=5047)
$ErrorActionPreference='Continue'
New-Item -ItemType Directory -Force $OutputDir | Out-Null
$results=New-Object System.Collections.Generic.List[string]
function Adb { & $AdbPath -P $AdbPort -s $Serial @args }
function Ui {
 $focus=(Adb shell dumpsys window | Select-String 'mCurrentFocus=') -join ''
 if($focus -notmatch 'win.fantest.autodiag/'){throw 'Foreground changed; UI automation stopped to preserve user activity'}
 Adb shell rm -f /sdcard/Download/cp009-window.xml | Out-Null
 $dump=(Adb shell uiautomator dump /sdcard/Download/cp009-window.xml) -join ''
 if($LASTEXITCODE -ne 0 -or $dump -match 'ERROR'){throw 'Fresh UI dump failed; refusing stale coordinates'}
 [xml]((Adb shell cat /sdcard/Download/cp009-window.xml) -join '')
}
function Tap([string]$label) {
 $doc=Ui
 $nodes=@($doc.SelectNodes('//node')|Where-Object {$_.'content-desc' -eq $label -or $_.text -eq $label})
 foreach($node in $nodes){
  $n=[regex]::Matches($node.bounds,'\d+')|ForEach-Object{[int]$_.Value}
  if($n.Count -eq 4 -and $n[2]-gt $n[0] -and $n[3]-gt $n[1]){
   Adb shell input tap ([int](($n[0]+$n[2])/2)) ([int](($n[1]+$n[3])/2))|Out-Null
   Start-Sleep -Milliseconds 250
   return $true
  }
 }
 return $false
}
function Capture([string]$name) {
 $doc=Ui
 Adb shell screencap -p /sdcard/Download/cp009-window.png
 Adb pull /sdcard/Download/cp009-window.png (Join-Path $OutputDir ($name+'.png')) 2>$null|Out-Null
 Adb pull /sdcard/Download/cp009-window.xml (Join-Path $OutputDir ($name+'.xml')) 2>$null|Out-Null
 $texts=@($doc.SelectNodes('//node')|Where-Object {$_.text}|ForEach-Object{$_.text})
 $results.Add($name+': '+($texts -join ' | '))
 return $doc
}
Adb shell am start -n win.fantest.autodiag/com.fr3ts0n.ecu.gui.androbd.GarageActivity|Out-Null
Start-Sleep -Milliseconds 350
foreach($route in @('Garage','Scan','Live data','Reports')) {
 $results.Add('Navigation '+$route+': '+(Tap $route))
 $null=Capture ($route.Replace(' ','-').ToLower())
}
$results.Add('Settings action: '+(Tap 'Settings'))
$null=Capture 'settings'
$results.Add('Connection route: '+(Tap 'Connection'))
$null=Capture 'connection'
Adb shell input keyevent KEYCODE_BACK|Out-Null
$results.Add('Back returned to Garage: '+(Tap 'Garage'))
$results.Add('Live data action: '+(Tap 'Live data'))
$doc=Ui
$bounds=[regex]::Matches($doc.hierarchy.node.bounds,'\d+')|ForEach-Object{[int]$_.Value}
$demoOpened=Tap 'Preview demo layout'
for($scroll=0; !$demoOpened -and $bounds.Count -eq 4 -and $scroll -lt 5; $scroll++) {
 Adb shell input swipe ([int]($bounds[2]*.5)) ([int]($bounds[3]*.75)) ([int]($bounds[2]*.5)) ([int]($bounds[3]*.25)) 350|Out-Null
 $demoOpened=Tap 'Preview demo layout'
}
$results.Add('Explicit demo preview: '+$demoOpened)
if($demoOpened) {
 $doc=Capture 'live-demo'
 $results.Add('Demo provenance visible: '+(($doc.OuterXml -match 'DEMO DATA') -or ($doc.OuterXml -match 'DEMO')))
 $results.Add('End demo: '+(Tap 'End demo'))
 $null=Capture 'live-after-demo'
}
$null=Tap 'Garage'
$appPid=((Adb shell pidof win.fantest.autodiag)-join '').Trim()
if($appPid -match '^\d+$'){Adb logcat -d --pid=$appPid -t 1000|Set-Content (Join-Path $OutputDir 'app-log.txt')}
Adb shell dumpsys gfxinfo win.fantest.autodiag|Set-Content (Join-Path $OutputDir 'gfxinfo.txt')
$results|Set-Content (Join-Path $OutputDir 'results.txt')
$results|ForEach-Object{$_}
