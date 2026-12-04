package net.swordie.ms.client.character.quest.reward

import net.swordie.ms.client.character.Char
import net.swordie.ms.loaders.DatSerializable

/**
 * Created on 3/2/2018.
 */
interface QuestReward : DatSerializable {

    /**
     * Gives the reward of this QuestReward to a [Char].
     * @param chr The Char to give the reward to.
     */
    fun giveReward(chr: Char)

    /**
     * The quest state at which this reward is given: 0 = when the quest is started, 1 = when it is completed.
     * Rewards that don't track this are given on completion.
     *
     * Every implementation in the tree overrides this, so it stays a plain interface method rather than a JVM
     * default: the type-checked Kotlin side here does not depend on whether the Java is compiled with defaults.
     */
    fun getStatus(): Int
}
