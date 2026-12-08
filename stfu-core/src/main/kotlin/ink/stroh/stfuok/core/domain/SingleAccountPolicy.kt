package ink.stroh.stfuok.core.domain

class SingleAccountPolicy {

    fun mayConnect(connected: Collection<Account>, candidate: Account): Boolean = connected.isEmpty()
}
