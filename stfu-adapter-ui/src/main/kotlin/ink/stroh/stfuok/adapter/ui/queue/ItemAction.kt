package ink.stroh.stfuok.adapter.ui.queue

/** The entries of an upload item's menu (analysis/02 C2, DEC Q141, N5); "Überspringen" is a check item of its own. */
enum class ItemAction {
    START,
    PAUSE,
    CONTINUE,
    RESET,
    CANCEL,
    MOVE_UP,
    MOVE_DOWN,
    REMOVE,
}
