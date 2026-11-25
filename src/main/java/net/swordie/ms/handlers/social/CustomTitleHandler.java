package net.swordie.ms.handlers.social;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.modules.CustomTitleModule;
import net.swordie.ms.connection.ClientText;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.CustomTitleFailReason;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;

/**
 * Created on 18/05/2022.
 *
 * @author Asura
 */
public class CustomTitleHandler {

    private static final int MAX_TITLE_BYTES = 20;

    @Handler(op = InHeader.UPDATE_USER_CUSTOM_TITLE_REQUEST)
    public static void handleUpdateUserCustomTitleRequest(Char chr, InPacket inPacket) {
        var insPos = inPacket.decodeInt();

        var customTitle = chr.getInstallInventory().getItemBySlot(insPos);

        if (customTitle == null || customTitle.getItemId() != ItemConstants.CUSTOM_TITLE_ITEM_ID || !chr.getInstallInventory().hasItem(ItemConstants.CUSTOM_TITLE_ITEM_ID)) {
            // Item given is not Custom title,  or doesn't exist
            return;
        }

        CustomTitleModule.updateUserCustomTitle(chr, chr);
    }

    /**
     * The window's SAVE sends the title and its text; a title dragged onto the Custom Title sends the Custom Title and
     * the title, and keeps the text. One title gives both the look and the stats.
     */
    @Handler(op = InHeader.SET_USER_CUSTOM_TITLE_REQUEST)
    public static void handleSetUserCustomTitleRequest(Char chr, InPacket inPacket) {
        var install = chr.getInstallInventory();
        var titleItemId = inPacket.decodeInt();
        var titleInsPos = inPacket.decodeInt();
        String titleName;
        if (ItemConstants.isCustomTitle(titleItemId)) {
            var customTitle = install.getItemBySlot(titleInsPos);
            if (customTitle == null || customTitle.getItemId() != titleItemId) {
                chr.write(WvsContext.setUserCustomTitleFail(chr, CustomTitleFailReason.CannotBeUsed));
                return;
            }
            titleItemId = inPacket.decodeInt();
            titleInsPos = inPacket.decodeInt();
            titleName = CustomTitleModule.titleName(chr);
        } else {
            titleName = inPacket.decodeString();
            if (titleName.isBlank() || ClientText.byteLength(titleName) > MAX_TITLE_BYTES) {
                chr.write(WvsContext.setUserCustomTitleFail(chr, CustomTitleFailReason.CannotBeUsed));
                return;
            }
        }

        var title = install.getItemBySlot(titleInsPos);
        boolean hasCustomTitle = install.hasItem(ItemConstants.CUSTOM_TITLE_ITEM_ID)
                || install.hasItem(ItemConstants.CUSTOM_BOOST_TITLE_ITEM_ID);
        if (!hasCustomTitle || title == null || title.getItemId() != titleItemId
                || ItemConstants.isCustomTitle(titleItemId) || !ItemConstants.isTitle(titleItemId)) {
            chr.write(WvsContext.setUserCustomTitleFail(chr, CustomTitleFailReason.CannotBeUsed));
            return;
        }

        CustomTitleModule.setUserCustomTitle(chr, title, title, titleName);
        // others see the new text when the custom title is the one worn
        if (ItemConstants.isCustomTitle(chr.getNickItem()) && chr.getField() != null) {
            chr.getField().broadcastPacket(UserRemote.setActiveNickItem(chr, null), chr);
        }
    }
}
