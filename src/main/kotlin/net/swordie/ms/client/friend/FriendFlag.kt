package net.swordie.ms.client.friend

/** The friend list's entry kinds, as the client draws them. */
enum class FriendFlag(private val v: Int) {
    Friend(0),
    FriendRequest(1),
    FriendOffline(2),
    FriendOnline(3),
    MobileOnline(4),
    MobileOffline(5), // ?
    AccountFriendRequest(6),
    AccountFriendOnline(7),
    AccountFriendOffline(8),

    /** own request not answered yet (v271 flag 5) */
    Waiting(5);

    fun getVal(): Int = v
}
