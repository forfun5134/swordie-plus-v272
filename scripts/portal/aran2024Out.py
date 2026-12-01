# The exit of Aran's v271 story fights: back to each map's return map (Map.wz info/returnMap). Francis's Hideout
# returns to a scene map (993218109) that has no way out, so it leads to where the hideout is entered instead.
OUT = {
    993218150: 101030500,  # Francis's Hideout
    993218160: 104000000,  # Tru's Info Shop
    993218170: 140030000,  # Blacksmith's Mountain Vantage
    993218180: 200000200,  # Sealed Garden
    993218190: 925040000,  # Mu Lung Dojo (Mu Gong's Test 36939): the dojo's back alley, where Mu Gong is
}
target = OUT.get(sm.getFieldID())
if target:
    sm.warpInstanceOut(target, 0)
sm.dispose()
