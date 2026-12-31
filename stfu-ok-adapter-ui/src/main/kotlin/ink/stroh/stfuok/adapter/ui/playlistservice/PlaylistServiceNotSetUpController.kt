package ink.stroh.stfuok.adapter.ui.playlistservice

import javafx.fxml.FXML

/** Controller of the "nicht eingerichtet" view (PS7b P7), a Spring prototype; the host sets [onOpenSettings]. */
class PlaylistServiceNotSetUpController {
    var onOpenSettings: () -> Unit = {}

    @FXML fun openSettings() = onOpenSettings()
}
