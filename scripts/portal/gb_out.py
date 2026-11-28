# Sharenian Culvert: ps_out at the entrance leads back to where the character came from, pt_out in the run to the
# map's own way out (the Path from the Altar)
from net.swordie.ms.client.guild import GuildCulvert as GC

if sm.getFieldID() == GC.ENTRANCE:
    GC.leave(chr)
elif chr.getInstance() is not None:
    sm.warpInstanceOut()
sm.dispose()
