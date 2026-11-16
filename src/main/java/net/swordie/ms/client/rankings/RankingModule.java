package net.swordie.ms.client.rankings;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.World;
import net.swordie.orm.dao.RankingResultDao;
import net.swordie.orm.dao.SworDaoFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Created on 10/07/2021.
 *
 * @author Asura
 */
public class RankingModule {

    private static final RankingResultDao rankingResultsDao = (RankingResultDao) SworDaoFactory.getByClass(RankingResult.class);
    private static final int RANKING_SIZE = 100;


    private static List<RankingResult> rankings = new ArrayList<>();
    // by world id: each world ranks only its own characters
    private static volatile Map<Integer, List<RankingResult>> classRankings = Map.of();
    private static volatile Map<Integer, List<RankingResult>> fameRankings = Map.of();

    private static List<RankingResult> getRankings() {
        return rankings;
    }

    private static List<RankingResult> getFameRankings(int worldId) {
        return fameRankings.getOrDefault(worldId, List.of());
    }

    private static List<RankingResult> getRankings(RankingType type) {
        return getRankings().stream()
                .filter(ranking ->
                        ranking.getRankingType().equals(type))
                .collect(Collectors.toList());
    }

    private static List<RankingResult> getClassRankings(int worldId, int jobId) {
        return classRankings.getOrDefault(worldId, List.of()).stream()
                .filter(ranking ->
                        ranking.getAmount() == jobId)
                .collect(Collectors.toList());
    }

    public static void add(RankingResult rankingResult) {
        rankingResultsDao.saveOrUpdate(rankingResult);
    }

    public static void displayClassRankingsToChar(Char chr, int jobId) {
        chr.write(WvsContext.partyQuestRankingResult(getClassRankings(chr.getAccount().getWorldId(), jobId), false));
    }

    public static void displayFameRankingsToChar(Char chr) {
        chr.write(WvsContext.partyQuestRankingResult(getFameRankings(chr.getAccount().getWorldId()), false));
    }

    public static void displayRankingsToChar(Char chr, RankingType type) {
        chr.write(WvsContext.partyQuestRankingResult(getRankings(type), true));
    }

    public static void refresh() {
        var replacementList = new ArrayList<RankingResult>();
        var classReplacements = new HashMap<Integer, List<RankingResult>>();
        var fameReplacements = new HashMap<Integer, List<RankingResult>>();

        for (World world : Server.getInstance().getWorlds()) {
            int worldId = world.getWorldId().getVal();

            // Fame Rankings
            fameReplacements.put(worldId, rankingResultsDao.byFameRankings(worldId, RANKING_SIZE).stream().map(RankingResult::fromCharacterStatFame).collect(Collectors.toList()));

            // Class Rankings
            var classReplacementList = new ArrayList<RankingResult>();
            for (var tuple : JobConstants.CLASS_RANKING_MAP) {
                classReplacementList.addAll(rankingResultsDao.byClassRankings(tuple.getRight(), worldId, RANKING_SIZE).stream().map(RankingResult::fromCharacterStatClass).collect(Collectors.toList()));
            }
            classReplacements.put(worldId, classReplacementList);
        }

        // Instance Rankings
        for (var type : RankingType.values()) {

            // Specific Logic for the RankingType. example: Oz only shows the weekly rankings
            switch (type) {
                case Oz:
                    replacementList.addAll(new ArrayList<>(rankingResultsDao.byRankingType(type, Util.getLastMonday(), Util.getNextMonday(), 50)));
                    break;
            }
        }

        rankings.clear();
        rankings = replacementList; // Instance Rankings
        classRankings = classReplacements; // Class Rankings
        fameRankings = fameReplacements; // Fame Rankings
    }
}
