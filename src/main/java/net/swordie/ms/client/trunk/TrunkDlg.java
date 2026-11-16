package net.swordie.ms.client.trunk;

import net.swordie.ms.connection.OutPacket;

/**
 * Created on 4/7/2018.
 */
public class TrunkDlg {

    private static final int NO_STORED_ENTRIES = 0;
    private static final long NO_STORAGE_MESO = 0;
    private static final int BULK_FLAG_DEFAULT = 0;

    private TrunkType type;
    private Trunk trunk;
    private int templateId;
    private int bulkCount;

    public TrunkDlg(TrunkType type) {
        this.type = type;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(type.getVal());
        switch (type) {
            case TrunkRes_OpenTrunkDlg:
                outPacket.encodeInt(templateId);
                trunk.encodeItems(outPacket);
                break;
            case TrunkRes_LoginSummary:
                outPacket.encodeInt(NO_STORED_ENTRIES);
                outPacket.encodeLong(NO_STORAGE_MESO);
                break;
            case TrunkRes_TakeAllResult:
                outPacket.encodeInt(bulkCount);
                outPacket.encodeByte(BULK_FLAG_DEFAULT);
                outPacket.encodeInt(NO_STORED_ENTRIES);
                trunk.encodeItems(outPacket);
                break;
            case TrunkRes_StoreAllResult:
                outPacket.encodeInt(bulkCount);
                outPacket.encodeByte(BULK_FLAG_DEFAULT);
                trunk.encodeItems(outPacket);
                break;
            case TrunkRes_PutSuccess:
            case TrunkRes_GetSuccess:
            case TrunkRes_MoneySuccess:
            case TrunkRes_SortItem:
                trunk.encodeItems(outPacket);
                break;
        }
    }

    public static TrunkDlg message(TrunkType type) {
        return new TrunkDlg(type);
    }

    /** What the client gets at channel login: no stored item entries and no storage meso. */
    public static TrunkDlg loginSummary() {
        return new TrunkDlg(TrunkType.TrunkRes_LoginSummary);
    }

    public static TrunkDlg open(int templateId, Trunk trunk) {
        var dlg = new TrunkDlg(TrunkType.TrunkRes_OpenTrunkDlg);

        dlg.templateId = templateId;
        dlg.trunk = trunk;

        return dlg;
    }

    public static TrunkDlg update(TrunkType type, Trunk trunk) {
        var dlg = new TrunkDlg(type);
        dlg.trunk = trunk;
        return dlg;
    }

    public static TrunkDlg takeAll(int taken, Trunk trunk) {
        var dlg = update(TrunkType.TrunkRes_TakeAllResult, trunk);
        dlg.bulkCount = taken;
        return dlg;
    }

    public static TrunkDlg storeAll(int stored, Trunk trunk) {
        var dlg = update(TrunkType.TrunkRes_StoreAllResult, trunk);
        dlg.bulkCount = stored;
        return dlg;
    }
}
