# Portal script pt_foxout.
# Fox Mountain paths (Mushroom Shrine Tales): Fox's Bluff, the Guardian's Cave or back to the Mushroom Shrine.
options = []
if sm.getFieldID() != 800023015:
    options.append(("bluff", "Fox's Bluff"))
if sm.getFieldID() != 800023018:
    options.append(("cave", "Guardian's Cave"))
options.append(("shrine", "Mushroom Shrine"))
text = "Where do you want to go?\r\n\r\n#b"
for i in range(len(options)):
    text += "#L{}#{}#l\r\n".format(i, options[i][1])
sel = sm.sendNext(text)
if 0 <= sel < len(options):
    where = options[sel][0]
    if where == "bluff":
        sm.warp(800023015, 5)
    elif where == "cave":
        sm.warp(800023018, 2)
    else:
        sm.warp(800000000, 0)
sm.dispose()
