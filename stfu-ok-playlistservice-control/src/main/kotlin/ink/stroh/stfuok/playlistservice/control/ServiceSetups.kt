package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.setup.ServiceSetup

/** PS9 items 34 and 39: where the setup of this computer comes from (a fake runner in tests). */
fun interface ServiceSetups {
    /** The setup of this computer, null where it cannot be set up (DEC Q304). */
    fun forThisComputer(): ServiceSetup?
}
