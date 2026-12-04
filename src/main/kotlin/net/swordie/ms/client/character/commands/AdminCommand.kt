package net.swordie.ms.client.character.commands

/**
 * Created on 12/22/2017.
 *
 * The command an admin types, which is the player command under a different prefix.
 */
abstract class AdminCommand : ICommand {

    companion object {
        private const val PREFIX: Char = '!'

        @JvmStatic
        fun getPrefix(): Char = PREFIX
    }
}
