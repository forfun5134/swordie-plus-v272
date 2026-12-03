package net.swordie.ms.constants

/** The WZ paths the server builds its quest icons and effect strings from. */
object WzConstants {

    // Quest Icons
    const val ICON_QUEST_AVAILABLE: String = "#fUI/UIWindow2.img/QuestIcon/0/0#"
    const val ICON_QUEST_IN_PROGRESS: String = "#fUI/UIWindow2.img/QuestIcon/1/0#"
    const val ICON_QUEST_FINISHED: String = "#fUI/UIWindow2.img/QuestIcon/2/0#"
    const val ICON_SELECT_YOUR_REWARD: String = "#fUI/UIWindow2.img/QuestIcon/3/0#"
    const val ICON_OBTAINED: String = "#fUI/UIWindow2.img/QuestIcon/4/0#"
    const val ICON_MYSTERY_ITEM: String = "#fUI/UIWindow2.img/QuestIcon/5/0#"
    const val ICON_FAME: String = "#fUI/UIWindow2.img/QuestIcon/6/0#"
    const val ICON_MESOS: String = "#fUI/UIWindow2.img/QuestIcon/7/0#"
    const val ICON_EXP: String = "#fUI/UIWindow2.img/QuestIcon/8/0#"
    const val ICON_PET_CLOSENESS: String = "#fUI/UIWindow2.img/QuestIcon/9/0#"
    const val ICON_DRAGON_SP: String = "#fUI/UIWindow2.img/QuestIcon/10/0#"
    const val ICON_TRAITS: String = "#fUI/UIWindow2.img/QuestIcon/11/0#"

    // Effects
    const val EFFECT_MONSTER_PARK_CLEAR: String = "Map002/Effect.img/monsterPark/clear"
    const val EFFECT_MONSTER_PARK_FINAL_STAGE: String = "Map002/Effect.img/monsterPark/stageEff/final"

    /** Requires a number (between 1~5) to be added afterwards. */
    const val EFFECT_MONSTER_PARK_STAGE_NUMBER: String = "Map002/Effect.img/monsterPark/stageEff/number/"
    const val EFFECT_MONSTER_PARK_STAGE: String = "Map002/Effect.img/monsterPark/stageEff/stage"
    const val EFFECT_DOJO_CLEAR: String = "Map002/Effect.img/dojang/end/clear"

    /** Requires a number (between 1~41) to be added afterwards. */
    const val EFFECT_DOJO_STAGE_NUMBER: String = "Map002/Effect.img/dojang/start/number/"
    const val EFFECT_DOJO_STAGE: String = "Map002/Effect.img/dojang/start/stage"

    const val EFFECT_FAIL: String = "Map002/Effect.img/hillah/fail"
    const val BOSS_FAIL_SCREEN: String = "hillah/fail"
    const val EFFECT_FINISH: String = "Map002/Effect.img/killing/first/finish"
    const val EFFECT_CLEAR: String = "Map002/Effect.img/monsterPark/clear"
    const val EFECT_START: String = "Map002/EffectTW.img/arisan/start"
}
