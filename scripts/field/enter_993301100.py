# Inside the Mind: Entrance (993301100): the run's clock starts with the instance. With GMS's Character Select window
# on (specterBlast.selectWindow) the party picks here; otherwise straight on to Desolation.
from net.swordie.ms.client.character.events import SpecterBlast
from net.swordie.ms.world.field.instance.instancehelper.events import SpecterBlastInstanceHelper as SB

if SpecterBlast.isSelecting(chr):
    SpecterBlast.openSelect(chr)
else:
    sm.warp(SB.FIRST_STAGE, 0)
