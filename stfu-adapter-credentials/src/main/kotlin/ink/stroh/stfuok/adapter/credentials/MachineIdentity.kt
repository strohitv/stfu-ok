package ink.stroh.stfuok.adapter.credentials

/** What binds the fallback file to one machine and one OS user (DEC Q90). */
data class MachineIdentity(val machineId: String, val userName: String)
