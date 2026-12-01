# id 450007010 (Esfera : Living Spring 2), field 450007010
# Many maps use this script on entering. In Burning Royal Library Section 6 (410000890) Aaron (3004529), needed for
# Library in Flames 2 (39919), shows when record 39900 key "29" is "h1".
if sm.getFieldID() == 410000890 and sm.hasQuest(39919):
    sm.setQRValue(39900, "29", "h1")

# Keep the Curious Scholar Ghost reachable if its quest was already accepted
# or completed before it awarded the notebook.
if (sm.getFieldID() == 410000870 and sm.hasQuest(39940) and not sm.hasItem(4037174)
        and (sm.hasQuest(39941) or sm.hasQuestCompleted(39941))
        and sm.getQRValue(39900, "44") in (None, "", "h0")):
    sm.setQRValue(39900, "44", "h1")
