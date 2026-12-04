package net.swordie.ms.client.character.commands

import net.swordie.ms.client.character.Char

/**
 * Created on 12/22/2017.
 *
 * Player commands are typed after a `@`; the chat handler reads the prefix off here. A command class carries its own
 * `execute` as a static of its own (the interface's is the no-op a command that has nothing to do falls back on).
 */
interface ICommand {

    companion object {
        /** The character a player command is typed after. */
        @JvmField
        val prefix: kotlin.Char = '@'

        @JvmStatic
        fun getPrefix(): kotlin.Char = prefix

        @JvmStatic
        fun execute(chr: Char?, args: Array<String>?) {
        }
    }
}
