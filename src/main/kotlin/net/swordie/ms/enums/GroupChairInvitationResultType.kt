package net.swordie.ms.enums

/**
 * Created on 3/2/2020.
 *
 * @author Asura
 */
enum class GroupChairInvitationResultType(private val v: Int) {

    ThereAreNoRemainingSeatsOnTheGroupChair(4),
    UnableToFindGroupChair(5),
    YouAreTooFarAwayToAcceptTheInvitation(6),
    InvitedPlayerToSitOnGroupChair(7),
    PlayerNotFound(8),
    GroupChairNotFound(9),
    PlayerAlreadySitting(10),
    GroupChairInvitationWasDeclined(11),
    PlayerCannotSitOnGroupChair(12);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): GroupChairInvitationResultType? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
