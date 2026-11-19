from net.swordie.ms.connection.packet.field import FieldPacket
from net.swordie.ms.constants import BossConstants

NPC = BossConstants.ARKARIUM_EASY_NPC
WEATHER_TEXT = "Still blind to the difference between courage and carelessness, aren't you? Face me if you are ready to throw your life away! Haha!"

sm.spawnNpc(NPC, BossConstants.ARKARIUM_NPC_X, BossConstants.ARKARIUM_NPC_Y)
sm.playNpcActionOnce(NPC, "summon")
sm.removeBlowWeather()
user = sm.getChr()
if user is not None:
    user.write(FieldPacket.blowWeather(BossConstants.ARKARIUM_WEATHER_ITEM, WEATHER_TEXT, BossConstants.ARKARIUM_WEATHER_SECONDS, True))
sm.playExclSoundWithDownBGM(BossConstants.ARKARIUM_ENTRANCE_VOICE, BossConstants.ARKARIUM_VOICE_VOLUME)
