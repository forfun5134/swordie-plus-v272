package net.swordie.ms.client.blacklist

/** The result code the client's blacklist window takes an entry update with. */
enum class BlackListResult(private val v: Int) {
    // v265 client: 1 = an unknown entry update (Str, Str, int, int, Str)
    BlackListInsertRequestDone(3),
    BlackListDeleteRequestDone(5),
    EncodeBlackListView(6),

    // 7-9 and 12 are plain notices (272.3 0x145f6b970): request failed, not on the list, admin, yourself
    FailedRequest(7),
    CharacterNotInList(8),
    CannotAddAdminCharacter(9),
    IsAlreadyRegistered(10),
    IsAlreadyBeingUsed(11),

    /** "You may not enter yourself in the Blacklist" */
    CannotAddSelf(12),
    IsInFriendList(13),
    IsInFriendList2(14);

    fun getVal(): Int = v
}
