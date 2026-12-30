# CS7b (MockWindowsSmokeIT, ControlSmokeIT): what UI Automation, and so a screen reader, gets for the window in front.
# Polls up to 10 s until the window of the focused element is named $Expected, then prints its name ("window=..."),
# the focused element's name and type ("focused=...", "type=..."), and for a finding its parent and first children
# ("parent=...", "children=...", each as type:name).
param([string]$Expected)

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes
$A = [System.Windows.Automation.AutomationElement]
$walker = [System.Windows.Automation.TreeWalker]::ControlViewWalker
$windowType = [System.Windows.Automation.ControlType]::Window
$deadline = (Get-Date).AddSeconds(10)
$window = ''
$focused = ''
$type = ''
$parent = ''
$children = ''
do {
    try {
        $e = $A::FocusedElement
        $focused = $e.Current.Name
        $type = $e.Current.ControlType.ProgrammaticName
        $p = $walker.GetParent($e)
        if ($p -ne $null) { $parent = $p.Current.ControlType.ProgrammaticName + ':' + $p.Current.Name }
        $names = @()
        $c = $walker.GetFirstChild($e)
        while ($c -ne $null -and $names.Count -lt 6) {
            $names += ($c.Current.ControlType.ProgrammaticName + ':' + $c.Current.Name)
            $c = $walker.GetNextSibling($c)
        }
        $children = $names -join '; '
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
Write-Output ("parent=" + $parent)
Write-Output ("children=" + $children)
