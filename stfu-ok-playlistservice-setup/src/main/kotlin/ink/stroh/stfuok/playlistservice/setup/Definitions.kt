package ink.stroh.stfuok.playlistservice.setup

/** PS9 items 1-4 (P2, P3): the service definitions as text, one per service manager. */
object Definitions {
    const val UNIT = "stfu-ok-playlistservice.service"
    const val LABEL = "ink.stroh.stfu-ok-playlistservice"
    const val TASK = "STFU-OK Playlistservice"
    private const val DESCRIPTION = "STFU-OK Playlistservice"

    /** A systemd user unit (~/.config/systemd/user); restarted after a failure, started with the user's session. */
    fun systemdUser(command: ServiceCommand): String = """
        |[Unit]
        |Description=$DESCRIPTION
        |After=network-online.target
        |
        |[Service]
        |ExecStart=${systemdLine(command.arguments)}
        |Restart=on-failure
        |RestartSec=10
        |
        |[Install]
        |WantedBy=default.target
        |""".trimMargin()

    /** A launchd agent (~/Library/LaunchAgents): started at login and again after a failure. */
    fun launchAgent(command: ServiceCommand): String = plist(command, extra = "")

    internal fun plist(command: ServiceCommand, extra: String): String = """
        |<?xml version="1.0" encoding="UTF-8"?>
        |<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
        |<plist version="1.0">
        |<dict>
        |    <key>Label</key>
        |    <string>$LABEL</string>
        |    <key>ProgramArguments</key>
        |    <array>
        |${command.arguments.joinToString("\n") { "        <string>${xml(it)}</string>" }}
        |    </array>
        |    <key>RunAtLoad</key>
        |    <true/>
        |    <key>KeepAlive</key>
        |    <dict>
        |        <key>SuccessfulExit</key>
        |        <false/>
        |    </dict>$extra
        |</dict>
        |</plist>
        |""".trimMargin()

    /** A Task Scheduler task at log-on of [user]: no time limit, restarted after a failure (DEC Q304). */
    fun windowsLogonTask(command: ServiceCommand, user: String): String =
        task(command, "<LogonTrigger><Enabled>true</Enabled><UserId>${xml(user)}</UserId></LogonTrigger>", user, "InteractiveToken")

    internal fun task(command: ServiceCommand, trigger: String, user: String, logonType: String): String = """
        |<?xml version="1.0" encoding="UTF-16"?>
        |<Task version="1.4" xmlns="http://schemas.microsoft.com/windows/2004/02/mit/task">
        |  <RegistrationInfo><Description>$DESCRIPTION</Description></RegistrationInfo>
        |  <Triggers>$trigger</Triggers>
        |  <Principals><Principal id="Author"><UserId>${xml(user)}</UserId><LogonType>$logonType</LogonType><RunLevel>LeastPrivilege</RunLevel></Principal></Principals>
        |  <Settings>
        |    <MultipleInstancesPolicy>IgnoreNew</MultipleInstancesPolicy>
        |    <DisallowStartIfOnBatteries>false</DisallowStartIfOnBatteries>
        |    <StopIfGoingOnBatteries>false</StopIfGoingOnBatteries>
        |    <ExecutionTimeLimit>PT0S</ExecutionTimeLimit>
        |    <RestartOnFailure><Interval>PT1M</Interval><Count>999</Count></RestartOnFailure>
        |  </Settings>
        |  <Actions Context="Author"><Exec><Command>${xml(command.java)}</Command><Arguments>${xml(windowsLine(command.arguments.drop(1)))}</Arguments></Exec></Actions>
        |</Task>
        |""".trimMargin()

    /** systemd's command line: an argument with blanks or quotes in double quotes (\" and \\ escaped), % doubled. */
    internal fun systemdLine(arguments: List<String>) = arguments.joinToString(" ") { argument ->
        val escaped = argument.replace("%", "%%")
        if (argument.any { it.isWhitespace() || it == '"' || it == '\\' }) "\"" + escaped.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" else escaped
    }

    /** Windows' command line: an argument with blanks or quotes in double quotes, inner quotes doubled. */
    internal fun windowsLine(arguments: List<String>) = arguments.joinToString(" ") { argument ->
        if (argument.any { it.isWhitespace() || it == '"' || it == '&' }) "\"" + argument.replace("\"", "\"\"") + "\"" else argument
    }

    internal fun xml(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
