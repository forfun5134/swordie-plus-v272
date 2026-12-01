package net.swordie.ms.handlers.user;

/**
 * The v271 client's GameUser RPC methods, by the index it sends (the client's registry at 0x145f609a0 lists the
 * GameUser:: names in this order). See {@link GameUserRpcHandler}.
 */
public enum GameUserRpc {
    GET_SLASH_COMMAND_LIST("GetSlashCommandList"),
    EXIT_RETRO_WORLD("ExitRetroWorld"),
    GET_MELODY_EVENT("GetMelodyEvent"),
    GET_MELODY_EVENT_ANSWER("GetMelodyEventAnswer"),
    REQUEST_CLOSE("RequestClose"),
    CORONA_EXEC_SCRIPT("Corona_ExecScript"),
    RIDE_SKILL_TRANSFER_EXEC_SCRIPT("RideSkillTransfer_ExecScript"),
    MAKE_EQUIP_BY_FROM_ITEM_PREVIEW("MakeEquipByFromItemPreview"),
    PROCESS_MAKE_ESSENCE_ITEM("Process_MakeEssenceItem"),
    PROCESS_MAKE_EQUIP_BY_ESSENCE_ITEM("Process_MakeEquipByEssenceItem"),
    ON_SENGOKU3_HELP("OnSengoku3Help"),
    ON_SENGOKU3_GET_REWARD("OnSengoku3GetReward"),
    HOUSING_REQUEST_TRANSFER_TO("Housing_RequestTransferTo"),
    HOUSING_REQUEST_RANDOM_VISIT("Housing_RequestRandomVisit"),
    HOUSING_REQUEST_TRANSFER_TO_BY_CHARACTER_ID("Housing_RequestTransferToByCharacterID"),
    HOUSING_REQUEST_TRANSFER_TO_BY_CHARACTER_NAME("Housing_RequestTransferToByCharacterName"),
    HOUSING_CONSUME_ITEM("Housing_ConsumeItem"),
    HOUSING_ACTIVATE_FURNITURE("Housing_ActivateFurniture"),
    HOUSING_RUN_SCRIPT("Housing_RunScript"),
    HOUSING_INC_LIKE_COUNT("Housing_IncLikeCount"),
    HOUSING_REQUEST_FRIEND("Housing_RequestFriend"),
    HOUSING_INVITE_USER("Housing_InviteUser"),
    HOUSING_SUBSCRIBE("Housing_Subscribe"),
    HOUSING_UNSUBSCRIBE("Housing_Unsubscribe"),
    HOUSING_UPDATE_SUBSCRIBE_LIST("Housing_UpdateSubscribeList"),
    HOUSING_EXCHANGE_SUBSCRIBE_ORDER("Housing_ExchangeSubscribeOrder"),
    HOUSING_INVITE_SUBSCRIBE_LIST("Housing_InviteSubscribeList"),
    HOUSING_SET_SUBSCRIBE_ITEM_ALIAS("Housing_SetSubscribeItemAlias"),
    MAPLE_M_MAKE_KEY("MapleM_MakeKey"),
    MAPLE_M_UIHELP("MapleM_UIHelp"),
    MAPLE_M_REWARD_REQUEST("MapleM_RewardRequest"),
    CLOVER_GUILD_EXEC_SCRIPT("CloverGuild_ExecScript"),
    SURVIVAL_GAME_INC_TRAIT_POINT("SurvivalGame_IncTraitPoint"),
    SURVIVAL_GAME_REQUEST_RUN_SCRIPT("SurvivalGame_RequestRunScript"),
    GUILD_CASTLE_ANSWER_ASSEMBLE_MEMBER("GuildCastle_AnswerAssembleMember"),
    VIWARMING_UP_EVENT_RUN_SCRIPT("VIWarmingUpEvent_RunScript"),
    REQUEST_ACTIVATE_PERIODICAL_SKILL("RequestActivatePeriodicalSkill"),
    RECORD_EDITOR_UPDATE_RECORDS("RecordEditor_UpdateRecords"),
    TEST_PING("TestPing"),
    REQUEST_SYNCHRONIZE_DATA("RequestSynchronizeData"),
    ADD_OVERRIDE_DATA("AddOverrideData"),
    RELOAD_SKILL("ReloadSkill"),
    GET_LUA_TYPES("GetLuaTypes"),
    SELECT_SKILL_FIFTH_RING_OF_REINCARNATION("SelectSkill_FIFTH_RING_OF_REINCARNATION"),
    MUK_HYUN_CHECK_EXPIRE("MukHyun_CheckExpire"),
    KANNA_HELP_SCRIPT_EQUIP_REPLACEMENT("Kanna_HelpScriptEquipReplacement"),
    KANNA_PREVIEW_EQUIP_REPLACEMENT("Kanna_PreviewEquipReplacement"),
    KANNA_REQUEST_EQUIP_REPLACEMENT("Kanna_RequestEquipReplacement"),
    EXTRACT_EQUIP_STAT_FROM_DB("ExtractEquipStatFromDB"),
    ON_BUG_CAT2_START_ADVENTURE_REQUEST("OnBugCat2StartAdventureRequest"),
    ON_BUG_CAT2_GET_DAILY_REWARD_REQUEST("OnBugCat2GetDailyRewardRequest"),
    ON_BUG_CAT2_GET_BOX_REWARD_REQUEST("OnBugCat2GetBoxRewardRequest"),
    ON_BUG_CAT2_HELP_REQUEST("OnBugCat2HelpRequest"),
    CHANGE_STAR_STAMP("ChangeStarStamp");

    private static final GameUserRpc[] BY_INDEX = values();

    private final String clientName;

    GameUserRpc(String clientName) {
        this.clientName = clientName;
    }

    public String getClientName() {
        return clientName;
    }

    /** The method the client sent, or null for an index this client doesn't have. */
    public static GameUserRpc byIndex(int index) {
        return index >= 0 && index < BY_INDEX.length ? BY_INDEX[index] : null;
    }
}
