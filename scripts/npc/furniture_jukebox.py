# A Home jukebox (HomeJukebox: the Victoria Island CD Player, Drip Coffee Set, Awakened Jiangshi CD Player, DJ Booth,
# Antique Phonograph, Classic Pipa): its songs as the MapleStory Wiki lists them; the pick plays for the whole house.
# GMS's own window for it isn't known yet: this is a plain list, with stopping the music last.
from net.swordie.ms.client.character.home import HomeJukebox

songs = HomeJukebox.songs(chr)
if songs:
    text = ""
    for i, name in enumerate(songs):
        text += "#L%d#%s#l\r\n" % (i, name)
    text += "#L%d#Stop the music#l" % len(songs)
    sm.setPlayerAsSpeaker()
    answer = sm.sendNext(text)
    HomeJukebox.play(chr, answer if 0 <= answer < len(songs) else -1)
sm.dispose()
