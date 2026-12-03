package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import java.awt.Color
import java.awt.Font
import java.awt.FontFormatException
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import javax.imageio.ImageIO

/**
 * The anti-macro (bot check) image: a word drawn in one of the bundled TrueType fonts, written out as a JPEG.
 *
 * [AntiMacroResultType] and [AntiMacroType] are the clients' result and request codes; the names and numbers are the
 * ones the v272 client reads, so they are kept exactly.
 */
class AntiMacro {

    enum class AntiMacroResultType(private val value: Int) {
        AntiMacroReq_Fail_InvalidCharacterName(0),
        AntiMacroReq_Fail_NotAttack(1),
        AntiMacroReq_Fail_NotAvailableTime(2),
        AntiMacroReq_Fail_SolvingQuestion(3),
        AntiMacroReq_Fail_CreateImageError(4),
        AntiMacroReq_ScreenshotSaved(6),
        AntiMacroReq_Pended(7),
        AntiMacroReq_Success(8),

        // results as the v272 client reads them (0x142ed55a0): 9 "confirms that you have been botting",
        // 10 "successfully passed", 11 "%s has failed" (to the user of the item), 12 "%s passed" (same)
        AntiMacroRes(8),
        AntiMacroRes_Fail(9),
        AntiMacroRes_Success(10),
        AntiMacroRes_TargetFail(11),
        AntiMacroRes_TargetSuccess(12),
        AntiMacroRes_Reward(13),
        AntiMacroRes_TargetSuccess2(14),
        AntiMacroRes_LimitField(15),
        AntiMacroRes_Unk17(16),
        AntiMacroRes_Unk18(17),
        AntiMacroRes_Unk19(18),
        AntiMacroRes_Unk20(19),
        AntiMacroRes_Unk21(20),
        AntiMacroRes_Unk22(21),
        AntiMacroRes_Unk23(22),
        AntiMacroRes_Unk24(23),
        AntiMacroRes_Unk25(24),
        AntiMacroRes_Unk26(25),
        AntiMacroRes_Unk27(26),
        AntiMacroRes_Unk28(27),
        AntiMacroRes_Unk29(28),
        AntiMacroRes_Unk30(29),
        AntiMacroRes_Unk31(30),
        ;

        fun getVal(): Byte = value.toByte()
    }

    enum class AntiMacroType(private val value: Int) {
        AntiMacroRequestNone(0),
        AntiMacroResult_Answer(0),
        AntiMacroRequest_No_Msg(0),
        AntiMacroRequestForCreateCharacter(1),
        AntiMacroResult_Refresh(1),
        AntiMacroRequest_Incorrect_Msg(1),
        AntiMacroAdminRequest(2),
        AntiMacroRequestForDeleteCharacter(2),
        AntiMacroResult_Cancel(2),
        AntiMacroAutoRequest(3),
        AntiMacroFieldRequest(4),
        AntiMacroBombRequest(2),
        AntiMacroGlobalRequest(6),
        AntiMacroTypeNum(6);

        fun getVal(): Byte = value.toByte()
    }

    private val font: Font
    private val text: String

    @Throws(IOException::class, FontFormatException::class)
    constructor(font: String, text: String) {
        val file = File(String.format("%s/antimacro_fonts/%s.ttf", ServerConstants.RESOURCES_DIR, font))
        FileInputStream(file).use { stream ->
            this.font = Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(30f)
        }
        this.text = text
    }

    /** The image with [text] drawn on a [background], the MS default is 194x43. */
    @Throws(IOException::class)
    fun generateImage(width: Int, height: Int, background: Color, foreground: Color): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = image.graphics

        // background
        graphics.color = background
        graphics.fillRect(0, 0, width, height)

        // text
        graphics.color = foreground
        graphics.font = font
        graphics.drawString(text, 15, 30)

        val stream = ByteArrayOutputStream()
        ImageIO.write(image, "jpg", stream)
        return stream.toByteArray()
    }

    companion object {
        @JvmField
        val FONTS: Array<String> = arrayOf("AmaticSC", "Audiowide", "Caveat", "CoveredByYourGrace", "Rajdhani")

        /** A readable contrast pair at random: red or orange on white. */
        @JvmStatic
        fun getRandomColor(): Color = when (Util.getRandom(1)) {
            0 -> Color.RED
            1 -> Color.ORANGE
            else -> Color.WHITE
        }
    }
}
