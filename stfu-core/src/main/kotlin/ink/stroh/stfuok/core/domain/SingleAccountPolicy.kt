package ink.stroh.stfuok.core.domain

/**
 * SINGLE-ACCOUNT RESTRICTION: the only place that limits the app to one
 * account (spec/06 rule 6). Schema, ports and adapters stay multi-account.
 *
 * To lift the restriction later, let [mayConnect] allow every candidate (or
 * apply a new limit here); nothing else has to change for this rule.
 */
class SingleAccountPolicy {

    /** Whether [candidate] may be connected (signed in or re-authorized) while [connected] are connected. */
    fun mayConnect(connected: Collection<Account>, candidate: Account): Boolean =
        connected.isEmpty() || candidate in connected
}
