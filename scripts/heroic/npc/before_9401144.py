# Travel Bag, MNN Broadcast Station. Heroic purchases commit coins and rewards together.
from net.swordie.ms.client.character import MapleTourShop, RewardPointWallet

if not RewardPointWallet.heroic(chr):
    sm.openShop(9401144)
else:
    sm.setSpeakerID(9401144)
    choice = sm.sendNext("Exchange your Maple Tour Coins.\r\n"
                         "#L0##i2000019# #z2000019# x100 - 1 coin#l\r\n"
                         "#L1##i4001832# #z4001832# x100 - 5 coins#l")
    if choice in (0, 1):
        item = (2000019, 4001832)[choice]
        if sm.sendAskYesNo("Exchange %d Maple Tour Coin(s) for #z%d# x100?" % (MapleTourShop.price(item), item)):
            result = str(MapleTourShop.buy(chr, item))
            messages = {
                "PURCHASED": "You received #z%d# x100." % item,
                "INSUFFICIENT_COINS": "You don't have enough Maple Tour Coins.",
                "NO_SPACE": "Please make room in your inventory. Your coins have not been spent.",
                "INELIGIBLE": "Visit the Travel Bag in the MNN Broadcast Station to make this exchange.",
                "INVALID_OFFER": "That item is not available here."
            }
            sm.sendSayOkay(messages.get(result, "The exchange could not be confirmed. Please reconnect before trying again."))
