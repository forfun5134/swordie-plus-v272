package net.swordie.ms.world.gach.result

/**
 * The first byte of GACH_OPEN. 272 0x144b5f5c0: with 0 the client opens a tab for each gachapon ticket in the Cash
 * inventory (5220000, 5220098, 5220097, 5220099); otherwise it opens the one dialog type that follows.
 */
enum class GachaponOpenType(private val v: Int) {
    HELD_TICKETS(0),
    GIVEN_DIALOG(1);

    fun getValue(): Int = v
}
