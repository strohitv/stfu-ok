# BUG3a (MenuNamesWindowsIT): records the UI Automation events a screen reader gets from process
# $ProcId: focus changed (with the element's parent), name changed, window opened. Prints "ready", records until a
# line arrives on standard input, then prints one "event=..." line per event.
param([int]$ProcId)

Add-Type -ReferencedAssemblies UIAutomationClient, UIAutomationTypes, WindowsBase -TypeDefinition @'
using System;
using System.Collections.Concurrent;
using System.Windows.Automation;
using System.Runtime.InteropServices;

public static class Bug3aRecorder {
    static readonly ConcurrentQueue<string> events = new ConcurrentQueue<string>();
    static int pid;

    static string Describe(AutomationElement e) {
        if (e == null) return "<null>";
        try {
            AutomationElement.AutomationElementInformation c = e.Current;
            return "'" + c.Name + "' (" + c.ControlType.ProgrammaticName + ", class " + c.ClassName + ")";
        } catch (Exception x) {
            return "<" + x.GetType().Name + ">";
        }
    }

    static string Parent(AutomationElement e) {
        try {
            return Describe(TreeWalker.ControlViewWalker.GetParent(e));
        } catch (Exception x) {
            return "<" + x.GetType().Name + ">";
        }
    }

    static bool Ours(AutomationElement e) {
        try { return e != null && e.Current.ProcessId == pid; } catch (Exception) { return false; }
    }

    // SPIKE BUG8: the process of the foreground window.
    [DllImport("user32.dll")] static extern IntPtr GetForegroundWindow();
    [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint pid);

    public static string Foreground() {
        IntPtr w = GetForegroundWindow();
        uint id;
        GetWindowThreadProcessId(w, out id);
        string name;
        try { name = System.Diagnostics.Process.GetProcessById((int) id).ProcessName; } catch (Exception) { name = "?"; }
        return "foreground window " + w + " of " + id + " " + name + (id == pid ? " (ours)" : " (NOT OURS)");
    }

    // SPIKE BUG8: the process of a focus change outside ours.
    static string Owner(AutomationElement e) {
        try {
            int id = e.Current.ProcessId;
            return id + " " + System.Diagnostics.Process.GetProcessById(id).ProcessName;
        } catch (Exception x) {
            return "<" + x.GetType().Name + ">";
        }
    }

    static void Add(string text) {
        events.Enqueue(DateTime.Now.ToString("HH:mm:ss.fff") + " " + text);
    }

    public static void Start(int processId) {
        pid = processId;
        Automation.AddAutomationFocusChangedEventHandler((s, a) => {
            AutomationElement e = s as AutomationElement;
            if (Ours(e)) Add("focus " + Describe(e) + " in " + Parent(e));
            else Add("foreign-focus " + Describe(e) + " of " + Owner(e));
        });
        Automation.AddAutomationPropertyChangedEventHandler(AutomationElement.RootElement, TreeScope.Subtree, (s, a) => {
            AutomationElement e = s as AutomationElement;
            if (Ours(e)) Add("name-changed to '" + a.NewValue + "' on " + Describe(e));
        }, AutomationElement.NameProperty);
        Automation.AddAutomationEventHandler(WindowPattern.WindowOpenedEvent, AutomationElement.RootElement, TreeScope.Subtree, (s, a) => {
            AutomationElement e = s as AutomationElement;
            if (Ours(e)) Add("window-opened " + Describe(e));
        });
        Automation.AddAutomationEventHandler(AutomationElement.MenuOpenedEvent, AutomationElement.RootElement, TreeScope.Subtree, (s, a) => {
            AutomationElement e = s as AutomationElement;
            if (Ours(e)) Add("menu-opened " + Describe(e));
        });
    }

    public static string[] Stop() {
        Add("at stop: " + Foreground());
        Automation.RemoveAllEventHandlers();
        return events.ToArray();
    }
}
'@

[Bug3aRecorder]::Start($ProcId)
Write-Output ("start: " + [Bug3aRecorder]::Foreground())
Write-Output "ready"
[Console]::Out.Flush()
[void][Console]::In.ReadLine()
Start-Sleep -Milliseconds 500
foreach ($e in [Bug3aRecorder]::Stop()) { Write-Output ("event=" + $e) }
