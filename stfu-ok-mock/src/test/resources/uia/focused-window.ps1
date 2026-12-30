# CS7b (MockWindowsSmokeIT, ControlSmokeIT): what UI Automation, and so a screen reader, gets for the window in front.
# Polls up to 10 s until the window of the focused element is named $Expected, then prints its name ("window=..."),
# the focused element's name and type ("focused=...", "type=...").
param([string]$Expected)

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes
$A = [System.Windows.Automation.AutomationElement]
$walker = [System.Windows.Automation.TreeWalker]::ControlViewWalker
$windowType = [System.Windows.Automation.ControlType]::Window
$deadline = (Get-Date).AddSeconds(10)
$window = ''
$focused = ''
$type = ''
do {
    try {
        $e = $A::FocusedElement
        $focused = $e.Current.Name
        $type = $e.Current.ControlType.ProgrammaticName
        $w = $e
        while ($w -ne $null -and $w.Current.ControlType -ne $windowType) { $w = $walker.GetParent($w) }
        if ($w -ne $null) { $window = $w.Current.Name } else { $window = '' }
    } catch {
        $window = ''
    }
    if ($window -eq $Expected) { break }
    Start-Sleep -Milliseconds 200
} while ((Get-Date) -lt $deadline)
Write-Output ("window=" + $window)
Write-Output ("focused=" + $focused)
Write-Output ("type=" + $type)
