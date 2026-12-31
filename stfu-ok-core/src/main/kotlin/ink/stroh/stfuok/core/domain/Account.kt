package ink.stroh.stfuok.core.domain

/**
 * A Google identity that the app is authorized for and uploads to (spec/06, DEC Q2). Not an application user.
 * Its tokens are never part of it; they live in the credential store (spec/11, DEC Q70).
 */
data class Account(
    val id: AccountId,
    val channelId: String? = null,
    val title: String = "",
    val region: String? = null,
    val mailPermission: Boolean = false,
)
