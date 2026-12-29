# BUG3a test helper (MenuNamesWindowsIT): asks Windows' UI Automation what a screen reader gets for the open menus.
# Mode "focused": polls up to 10 s until the focused element, or the nearest element of type Menu above it, is named
#   $Expected; prints that name ("name=...") and what was focused ("info=...").
# Mode "menus": prints the names of every element of type Menu in the windows of process $ProcId ("menus=a|b").
param([string]$Mode, [string]$Expected, [int]$ProcId)

Add-Type -AssemblyName UIAutomationClient, UIAutomationTypes
$A = [System.Windows.Automation.AutomationElement]
$menuType = [System.Windows.Automation.ControlType]::Menu

if ($Mode -eq 'focused') {
    $walker = [System.Windows.Automation.TreeWalker]::ControlViewWalker
    $deadline = (Get-Date).AddSeconds(10)
    $seen = ''
    $info = ''
    do {
        try {
            $e = $A::FocusedElement
            $name = $e.Current.Name
            $m = $e
            while ($m -ne $null -and $m.Current.ControlType -ne $menuType) { $m = $walker.GetParent($m) }
            if ($name -eq $Expected) { $seen = $name } elseif ($m -ne $null) { $seen = $m.Current.Name } else { $seen = '' }
            $info = "focused '" + $name + "' (" + $e.Current.ControlType.ProgrammaticName + ")"
        } catch {
            $info = $_.Exception.Message
        }
        if ($seen -eq $Expected) { break }
        Start-Sleep -Milliseconds 200
    } while ((Get-Date) -lt $deadline)
    Write-Output ("name=" + $seen)
    Write-Output ("culture=" + (Get-Culture).Name + "/" + (Get-UICulture).Name)
    Write-Output ("info=" + $info)
} elseif ($Mode -eq 'menus') {
    $byProcess = New-Object System.Windows.Automation.PropertyCondition($A::ProcessIdProperty, $ProcId)
    $isMenu = New-Object System.Windows.Automation.PropertyCondition($A::ControlTypeProperty, $menuType)
    $names = @()
    foreach ($w in $A::RootElement.FindAll([System.Windows.Automation.TreeScope]::Children, $byProcess)) {
        foreach ($m in $w.FindAll([System.Windows.Automation.TreeScope]::Subtree, $isMenu)) { $names += $m.Current.Name }
    }
    Write-Output ("menus=" + ($names -join '|'))
}
