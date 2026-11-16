from net.swordie.ms.constants import BossConstants

VON_LEON_NPC = BossConstants.VON_LEON_SUMMON_NPC
NPC_X = -6
NPC_Y = -188
SUMMON_ACTION = "summon"
ENTRY_TEXT = "The audience room of Von Leon the Lion King. There is 30 sec cooldown time for the potion."

instance = chr.getInstance()
if instance is not None:
    sm.systemMessage(ENTRY_TEXT)
    if not instance.hasProperty("spawned"):
        instance.addProperty("spawned", True)
        sm.spawnNpc(VON_LEON_NPC, NPC_X, NPC_Y)
        sm.playNpcActionOnce(VON_LEON_NPC, SUMMON_ACTION)
