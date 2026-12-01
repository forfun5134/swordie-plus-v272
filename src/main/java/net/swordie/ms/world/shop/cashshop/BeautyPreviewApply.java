package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.ItemEffectSetting;
import net.swordie.ms.client.character.items.ColoringPrism;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.Stat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;

/** Custom extension: the paired client patch sends Save Avatar's preview as look-request type 3. */
public final class BeautyPreviewApply {
    public static final int REQUEST_TYPE = 3;
    // v272.3: creation day, reserved int, two int pairs, 13-byte name, 66 trailing bytes.
    private static final int TRAILER_BYTES = 6 * Integer.BYTES + 13 + 66;
    private static final int FIXED_TAIL_BYTES = 26 + ItemEffectSetting.FLAGS + 3 * Integer.BYTES
            + ColoringPrism.LOOK_SLOTS * 2 * Integer.BYTES + TRAILER_BYTES;
    private static final int MIN_LOOK_BYTES = 19 + 3 + FIXED_TAIL_BYTES;
    private static final int MAX_LOOK_BYTES = 2048;

    private BeautyPreviewApply() {}

    public record Preview(int gender, short job, int hair, int face, boolean secondary) {}

    public static Optional<Preview> decode(InPacket packet) {
        int size = packet.getUnreadAmount();
        if (size < MIN_LOOK_BYTES || size > MAX_LOOK_BYTES) return Optional.empty();
        byte[] bytes = packet.decodeArr(size);
        var input = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int gender = Byte.toUnsignedInt(input.get());
        input.get(); // skin is not an editable field of this request
        input.getInt(); // reserved
        int face = input.getInt();
        int job = input.getInt();
        input.get();
        int hair = input.getInt();
        if (gender > 1 || job < 0 || job > Short.MAX_VALUE) return Optional.empty();
        short jobId = (short) job;
        boolean secondLook = JobConstants.isZero(jobId) || JobConstants.isAngelicBuster(jobId);
        // Check the ignored equipment lists and fixed tail too, without importing any of their contents.
        for (int group = 0; group < 3; group++) {
            int count = 0, max = group == 2 ? 4 : 65;
            while (true) {
                if (!input.hasRemaining()) return Optional.empty();
                int slot = Byte.toUnsignedInt(input.get());
                if (slot == 255) break;
                if (++count > max || slot > (group == 2 ? 3 : 65) || input.remaining() < 4) return Optional.empty();
                input.getInt();
            }
        }
        int classBytes = secondLook ? 1 : JobConstants.isDemon(jobId) || JobConstants.isXenon(jobId)
                || JobConstants.isArk(jobId) || JobConstants.isHoYoung(jobId) ? 4 : 0;
        if (input.remaining() != FIXED_TAIL_BYTES + classBytes) return Optional.empty();
        int flag = secondLook ? Byte.toUnsignedInt(bytes[size - TRAILER_BYTES - 1]) : 0;
        if (flag > 1) return Optional.empty();
        // Native 0x14099ef20/0x14099ef40 treats [1e9, 2e9) as a flagged look ID.
        // Remove that wrapper before validating/persisting; keep any inner mix-colour encoding.
        return Optional.of(new Preview(gender, jobId, unflagLook(hair), unflagLook(face), flag == 1));
    }

    private static int unflagLook(int encoded) {
        return encoded >= 1_000_000_000 && encoded < 2_000_000_000 ? encoded - 1_000_000_000 : encoded;
    }

    private static String rejection(int encoded, boolean hair, int gender, BeautyCatalog catalog) {
        int id = AvatarLook.baseId(encoded);
        String part = hair ? "Hair" : "Face";
        String detail = part + " " + encoded + " (base " + id + ")";
        if (!(hair ? ItemConstants.isHair(id) : ItemConstants.isFace(id))) {
            return detail + " is not a valid " + part.toLowerCase() + " ID.";
        }
        if (!BeautyModule.exists(id)) return detail + " is missing from the server's appearance data.";
        if (!catalog.offers(id, gender)) return detail + " is not listed for your gender in the Beauty catalog.";
        if (!AvatarLook.isMixedId(encoded)) return encoded == id ? null : detail + " has an invalid encoding.";
        int colors = hair ? AvatarLook.HAIR_COLORS : AvatarLook.EYE_COLORS;
        if (encoded <= 0 || AvatarLook.mixColorOf(encoded) >= colors
                || AvatarLook.mixPercentOf(encoded) <= 0 || AvatarLook.mixPercentOf(encoded) >= 100) {
            return detail + " has an invalid colour blend.";
        }
        return null;
    }

    public static String apply(Char chr, Preview preview, BeautyCatalog catalog) {
        if (!chr.isInCashShop() || preview.job() != chr.getJob()) return "The Beauty preview is no longer valid.";
        boolean zero = JobConstants.isZero(chr.getJob());
        boolean dress = JobConstants.isAngelicBuster(chr.getJob()) && preview.secondary();
        boolean beta = zero && preview.secondary();
        if (preview.secondary() && !dress && !beta) return "This character has no second appearance.";
        if (preview.gender() != (beta ? 1 : chr.getAvatarData().getAvatarLook().getGender())) {
            return "Preview styles for your character's gender before applying them.";
        }
        AvatarLook target = beta ? chr.getAvatarData().getZeroAvatarLook() : chr.getAvatarData().getAvatarLook();
        if (target == null || beta && chr.getZeroInfo() == null) return "The second appearance is unavailable.";
        int oldHair = dress ? chr.getBeautyAlbum().getDressHair() : target.getEncodedHair();
        int oldFace = dress ? chr.getBeautyAlbum().getDressFace() : target.getEncodedFace();
        boolean hairChanged = preview.hair() != oldHair;
        boolean faceChanged = preview.face() != oldFace;
        String hairError = hairChanged ? rejection(preview.hair(), true, preview.gender(), catalog) : null;
        String faceError = faceChanged ? rejection(preview.face(), false, preview.gender(), catalog) : null;
        if (hairError != null || faceError != null) {
            return "Beauty preview was not applied. " + (hairError == null ? "" : hairError + " ")
                    + (faceError == null ? "" : faceError);
        }
        if (!hairChanged && !faceChanged) return "That appearance is already applied.";
        // Validate both parts before mutating either. No equipment, skin, job, or other preview fields are trusted.
        boolean locked = CharacterMutation.lockMutable(chr);
        try {
            if (dress) {
                var album = chr.getBeautyAlbum();
                album.setDressHair(preview.hair());
                album.setDressFace(preview.face());
                BeautyModule.ALBUM_DAO.save(album);
            } else {
                target.setEncodedHair(preview.hair());
                target.setEncodedFace(preview.face());
                if (beta) {
                    var info = chr.getZeroInfo();
                    info.setSubHair(target.getEncodedHair());
                    info.setSubFace(target.getEncodedFace());
                    info.setMixBaseHairColor(AvatarLook.hairColor(target.getHair()));
                    info.setMixAddHairColor(target.getMixedHairColor());
                    info.setMixHairBaseProb(target.getMixHairPercent());
                    chr.updateZeroInfo();
                } else {
                    chr.setStat(Stat.hair, target.getHair());
                    chr.setStat(Stat.face, target.getFace());
                    chr.write(CCashShop.beautyStatsChanged(target.getEncodedFace(), target.getEncodedHair()));
                }
            }
        } finally { CharacterMutation.unlock(locked); }
        return "Your previewed hair and face have been applied. Styling is free; no coupon was consumed.";
    }
}
