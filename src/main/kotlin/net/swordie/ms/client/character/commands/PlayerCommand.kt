package net.swordie.ms.client.character.commands

/**
 * A chat command a player can run. The prefix lives on [ICommand] (a `static char prefix = '@'`), so this class adds
 * nothing of its own; it exists only to tell a player's commands apart from the rest.
 */
abstract class PlayerCommand : ICommand
