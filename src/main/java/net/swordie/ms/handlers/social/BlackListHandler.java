package net.swordie.ms.handlers.social;

import net.swordie.ms.client.blacklist.*;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;

/**
 * Created on 05/06/2021.
 *
 * @author Asura
 */
public class BlackListHandler {

    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);

    @Handler(op = InHeader.BLACK_LIST)
    public static void blackList(Char chr, InPacket inPacket) {
        var world = chr.getWorld();
        var account = chr.getAccount();

        var tab = BlackListTabType.getByOrdinal(inPacket.decodeByte());
        var type = BlackListRequest.getByVal(inPacket.decodeByte());

        if (type == null || tab == null) {
            chr.dispose();
            return;
        }

        BlackListResult result = null;
        BlackListEntry entry = new BlackListEntry();
        entry.setTab(tab.ordinal());
        entry.setTargetName(inPacket.decodeString());
        if (tab.equals(BlackListTabType.Individual)) {
            entry.setNickName(inPacket.decodeString());
            inPacket.decodeString(); // the note, which isn't stored
        } else if (tab.equals(BlackListTabType.Guild)) {
            entry.setGuildId(inPacket.decodeInt());
        }


        switch (type) {
            case BlackListInsertRequest:
                result = BlackListResult.BlackListInsertRequestDone;

                if (tab.equals(BlackListTabType.Individual)) { // Individual
                    if (entry.getNickName().isEmpty()) {
                        entry.setNickName(entry.getTargetName());
                    }

                    // Search for Character Name in DB.
                    var targetChr = charDao.getByNameAndWorld(entry.getTargetName(), chr.getAccount().getWorldId());


                    // Cannot find targetChr:
                    if (targetChr == null) {
                        result = BlackListResult.FailedRequest;
                        chr.chatMessage("There is no character by that name.");
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }


                    entry.setChrId(targetChr.getId()); // set entry's charId


                    // Blacklist character in own account:
                    if (account.hasCharacter(targetChr.getId())) {
                        result = BlackListResult.FailedRequest;
                        chr.chatMessage("You cannot blacklist your own character");
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }


                    // Character is already blacklisted:
                    if (BlackListModule.containsEntry(account, entry)) {
                        result = BlackListResult.IsAlreadyRegistered;
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }


                    // Nickname for character is already being used:
                    if (BlackListModule.containsNickName(account, entry.getNickName())) {
                        result = BlackListResult.IsAlreadyBeingUsed;
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }


                    // TargetChr is Friend:
                    if (chr.getAllFriends().stream().anyMatch(f -> f.getFriendAccountID() == targetChr.getUserId())) {
                        result = BlackListResult.IsInFriendList;
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }



                } else if (tab.equals(BlackListTabType.Guild)) {
                    var guild = world.getGuildByID(entry.getGuildId());
                    if (guild == null || guild.getId() == chr.getGuildId() || BlackListModule.containsEntry(account, entry)) {
                        chr.write(WvsContext.blackList(tab, BlackListResult.FailedRequest, entry, null));
                        return;
                    }
                    entry.setTargetName(guild.getName());
                    entry.setNickName("");
                }

                // Add to BlackList
                BlackListModule.add(account, entry);
                break;

            case BlackListDeleteRequest:
                result = BlackListResult.BlackListDeleteRequestDone;
                BlackListEntry removeEntry = null;

                if (tab.equals(BlackListTabType.Individual)) { // Individual
                    // Get Entry from BlackList, to be removed: the client sends the name its list shows, the alias
                    removeEntry = BlackListModule.getByNickName(account, entry.getTargetName());
                    if (removeEntry == null) {
                        removeEntry = BlackListModule.getByTargetName(account, entry.getTargetName());
                    }


                    // Target Name does not exist in BlackList:
                    if (removeEntry == null) {
                        result = BlackListResult.CharacterNotInList;
                        chr.write(WvsContext.blackList(tab, result, entry, null));
                        return;
                    }


                } else if (tab.equals(BlackListTabType.Guild)) {
                    removeEntry = BlackListModule.getByGuildId(account, entry.getGuildId());
                    if (removeEntry == null) {
                        // on the guild tab the client shows "This guild has not been registered yet."
                        chr.write(WvsContext.blackList(tab, BlackListResult.CharacterNotInList, entry, null));
                        return;
                    }
                }


                entry = removeEntry;


                // Remove from BlackList
                BlackListModule.remove(account, entry);
                break;

            case BlackListUpdateRequest:
                // the request only changes the note, and notes aren't stored
                result = BlackListResult.FailedRequest;
                break;
        }


       chr.write(WvsContext.blackList(tab, result, entry, null));
    }

}
