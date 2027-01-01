package ink.stroh.stfuok.tray

/** An entry of the tray icon's menu (DEC X8): its label, whether it can be chosen now, what it does. */
class TrayEntry(val label: String, val enabled: Boolean, val action: () -> Unit)
