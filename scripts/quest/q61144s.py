# [Maple Rewards] Open Rewards Points UI (61144)
from net.swordie.ms.connection.packet import UserPacket
MAPLE_REWARD_POINTS_UI = 536

chr.write(UserPacket.scriptProgressMessage("You opened Maple Reward Points UI."))
sm.openUI(MAPLE_REWARD_POINTS_UI)
sm.dispose()
