package net.swordie.ms.client.character.home;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharState;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Home's jukeboxes (furniture type jukebox): a song list per jukebox, the MapleStory Wiki's (Home: Jukebox playable
 * songs), each song's BGM from Sound.wz (the author's v271 dump; Korean Folk Town and Golden Temple are their
 * maps' own BGMs). Picking a song plays it for everyone in the house and shows the jukebox playing (state 1); stopping
 * puts the house's music back (state 0). The Drip Coffee Set's "Commerci Beach" has no BGM found yet, and a few names
 * are the closest BGM (Halloween Manor's Secret, the Secret Stories, Training Forest - Jazz Ver.).
 */
public final class HomeJukebox {
    record Song(String name, String bgm) {
    }

    private static final String HOUSE_BGM = "BgmWz2/myHome_room";
    /** The song playing in each owner's house (by owner id), for whoever enters it next. Not kept over a restart. */
    private static final Map<Integer, String> PLAYING = new ConcurrentHashMap<>();

    private static final int VICTORIA_ISLAND_CD_PLAYER = 2671000;
    private static final int DRIP_COFFEE_SET = 2671114;
    private static final int JIANGSHI_CD_PLAYER = 2671057;
    private static final int DJ_BOOTH = 2672054;
    private static final int ANTIQUE_PHONOGRAPH = 2672160;
    private static final int CLASSIC_PIPA = 2672168;

    private static final Map<Integer, List<Song>> SONGS = Map.of(
            VICTORIA_ISLAND_CD_PLAYER, List.of( // Victoria Island CD Player
                    new Song("Moonlight Shadow", "Bgm01/MoonlightShadow"),
                    new Song("When The Morning Comes", "Bgm02/WhenTheMorningComes"),
                    new Song("Floral Life", "Bgm00/FloralLife"),
                    new Song("Go Picnic", "Bgm00/GoPicnic"),
                    new Song("Rest N Peace", "Bgm00/RestNPeace"),
                    new Song("Sleepy Wood", "Bgm00/SleepyWood"),
                    new Song("Bad Guys", "Bgm01/BadGuys"),
                    new Song("Above The Treetops", "Bgm02/AboveTheTreetops"),
                    new Song("My Home - Guitar Ver.", "mapleHome/mapleHome_BGM_Guitar")),
            DRIP_COFFEE_SET, List.of( // Drip Coffee Set and Speaker Shelf
                    new Song("Blue World", "Bgm11/BlueWorld"),
                    new Song("Beachway", "Bgm03/Beachway"),
                    new Song("Gold Beach", "Bgm17/GoldBeach"),
                    new Song("Nightime Dolphin Island", "BgmEvent/dolphin_night"),
                    new Song("Daytime Dolphin Island", "BgmEvent/dolphin_noon"),
                    new Song("Rest N Peace", "Bgm00/RestNPeace")),
            JIANGSHI_CD_PLAYER, List.of( // Awakened Jiangshi CD Player
                    new Song("Halloween Manor's Secret", "BgmEvent/halloweenMainHall"),
                    new Song("Halloween Racing", "BgmEvent/halloweenracing"),
                    new Song("Hallows Disco", "BgmEvent2/clubHalloween"),
                    new Song("Secret Stories - Mysterious Story", "BgmPL/HiddenTales_Mystery"),
                    new Song("Secret Stories - Bittersweet Story", "BgmPL/HiddenTales_Sorrow"),
                    new Song("Secret Stories - Sentimental Story", "BgmPL/HiddenTales_Tension"),
                    new Song("Haunted Manor", "BgmGL/HauntedHouse"),
                    new Song("Mad House", "BgmGL/MadHouse")),
            DJ_BOOTH, List.of( // DJ Booth
                    new Song("MMF TimeTemple", "PL_MMF/MMF_timeTemple"),
                    new Song("MMF Ariant", "PL_MMF/MMF_ariant"),
                    new Song("MMF BadGuys", "PL_MMF/MMF_badGuys"),
                    new Song("MMF Kinesis", "PL_MMF/MMF_kinesis"),
                    new Song("MMF MapleIsland", "PL_MMF/MMF_mapleIsland"),
                    new Song("Mashup", "BgmEvent2/Mashup")),
            ANTIQUE_PHONOGRAPH, List.of( // Antique Phonograph
                    new Song("Querencia - Jazz Ver.", "BgmWz2/MyHomeJazz_Village"),
                    new Song("A Much-Needed Break - Jazz Ver.", "BgmWz2/MyHomeJazz_Home"),
                    new Song("El Nath - Jazz Ver.", "BgmWz2/MyHomeJazz_Elnath"),
                    new Song("Login Theme - Jazz Ver.", "BgmWz2/JazzOfMaple_Login"),
                    new Song("Cygnus Garden - Jazz Ver.", "BgmWz2/JazzOfMaple_Cygnus"),
                    new Song("Ludibrium - Jazz Ver.", "BgmWz2/JazzOfMaple_Rudibrium"),
                    new Song("Ariant - Jazz Ver.", "BgmWz2/JazzOfMaple_Ariant"),
                    new Song("Training Forest - Jazz Ver.", "BgmWz2/JazzOfMaple_Raindrop")),
            CLASSIC_PIPA, List.of( // Classic Pipa
                    new Song("Arisan", "BgmTW/arisanCity"),
                    new Song("NightMarket", "BgmTW/NightMarket"),
                    new Song("Letter", "BgmWz2/CNY_LoveLetter"),
                    new Song("Korean Folk Town", "Bgm11/DownTown"),
                    new Song("Golden Temple", "BgmTH/goldTempleTownTH")));

    /** The jukebox each character last clicked: {furniture SN, actor object id, item id}. */
    private static final CharState.Key<long[]> LAST = CharState.key();

    private HomeJukebox() {
    }

    static boolean isJukebox(int itemId) {
        return SONGS.containsKey(itemId);
    }

    static void clicked(Char chr, long sn, int objectId, int itemId) {
        chr.getSession().put(LAST, new long[]{sn, objectId, itemId});
    }

    /** The song names of the jukebox the character clicked last (for scripts/npc/furniture_jukebox.py). */
    public static List<String> songs(Char chr) {
        long[] last = chr.getSession().get(LAST);
        List<Song> songs = last == null ? null : SONGS.get((int) last[2]);
        return songs == null ? List.of() : songs.stream().map(Song::name).toList();
    }

    /** Plays song {@code index} of the clicked jukebox for everyone in the house; -1 stops it. */
    public static void play(Char chr, int index) {
        long[] last = chr.getSession().get(LAST);
        List<Song> songs = last == null ? null : SONGS.get((int) last[2]);
        if (songs == null || chr.getField() == null) {
            return;
        }
        boolean stop = index < 0 || index >= songs.size();
        String bgm = stop ? HOUSE_BGM : songs.get(index).bgm();
        chr.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.changeBGM(bgm, 0, 0)));
        int owner = Home.ownerOf(chr);
        if (stop) {
            PLAYING.remove(owner);
        } else {
            PLAYING.put(owner, bgm);
        }
        Home.setState(chr, last[0], (int) last[1], stop ? 0 : 1);
    }

    /**
     * Entering a house: its music. The house maps have no BGM of their own (Map.wz: only the tutorial's 871100000 has
     * one), and GMS 272.3 sends BgmWz2.img/myHome_room on every entry, or the jukebox's song while one plays (the
     * Home GMS runs: Bgm01.img/MoonlightShadow with the jukebox on), so the music from before (the construction area,
     * Querencia) doesn't carry in.
     */
    public static void onEnter(Char chr, int ownerId) {
        String bgm = PLAYING.getOrDefault(ownerId, HOUSE_BGM);
        chr.write(FieldPacket.fieldEffect(FieldEffect.changeBGM(bgm, 0, 0)));
    }
}
