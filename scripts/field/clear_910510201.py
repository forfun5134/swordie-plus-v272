# 910510201 Puppeteer's Cave, the Puppeteer is beaten - Puppeteer Takedown (36926, Aran). The quest is handed in with
# the Puppeteer's Document (4037297), "the document you extracted from the Puppeteer" (36927's text), which nothing
# gave: it is taken from him here.
DOCUMENT = 4037297
if sm.hasQuest(36926) and not sm.hasItem(DOCUMENT) and sm.canHold(DOCUMENT):
    sm.giveItem(DOCUMENT)
