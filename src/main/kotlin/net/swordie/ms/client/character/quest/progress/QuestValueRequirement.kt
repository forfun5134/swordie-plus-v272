package net.swordie.ms.client.character.quest.progress

/** A quest requirement that compares against a string value (the progress' own). */
interface QuestValueRequirement {

    /** @return the String corresponding to a quest progress' string value. */
    fun getValue(): String?
}
