package net.swordie.ms.life.npc

/** One NPC dialog the server is holding for a character: what to say, how, and the answers to take. */
class NpcScriptInfo {

    private var options: IntArray? = null
    private var speakerType: Byte = 4 // ?
    private var overrideSpeakerTemplateID: Int = 0
    private var param: Short = 0
    private var color: Byte = 0
    private var delay: Int = 0
    private var text: String? = null
    private var messageType: NpcMessageType? = null
    private var images: Array<String>? = null
    private var min: Int = 0
    private var max: Int = 0
    private var defaultText: String? = null
    private var defaultNumber: Int = 0
    private var type: Byte = 0
    private var time: Int = 0
    private var title: String? = null
    private var problemText: String? = null
    private var hintText: String? = null
    private var quizType: Int = 0
    private var answer: Int = 0
    private var correctAnswers: Int = 0
    private var remaining: Int = 0
    private var angelicBuster: Boolean = false
    private var zeroBeta: Boolean = false
    private var dlgType: Int = 0
    private var defaultSelect: Int = 0
    private var selectText: Array<String>? = null
    private var templateID: Int = 0
    private var innerOverrideSpeakerTemplateID: Int = 0
    private var index: Int = 0
    private var androidName: String? = null
    private var androids: IntArray? = null
    private var inDirectionMode: Boolean = false
    private var sayIndex: Int = 0

    fun deepCopy(): NpcScriptInfo {
        val nsi = NpcScriptInfo()
        if (options != null) {
            nsi.options = options!!.copyOf()
        }
        nsi.speakerType = speakerType
        nsi.overrideSpeakerTemplateID = overrideSpeakerTemplateID
        nsi.inDirectionMode = inDirectionMode
        nsi.sayIndex = sayIndex
        nsi.param = param
        nsi.color = color
        nsi.text = text
        nsi.messageType = messageType
        if (images != null) {
            nsi.images = images!!.copyOf()
        }
        nsi.min = min
        nsi.max = max
        nsi.defaultText = defaultText
        nsi.defaultNumber = defaultNumber
        nsi.type = type
        nsi.time = time
        nsi.title = title
        nsi.problemText = problemText
        nsi.hintText = hintText
        nsi.quizType = quizType
        nsi.answer = answer
        nsi.correctAnswers = correctAnswers
        nsi.remaining = remaining
        nsi.angelicBuster = angelicBuster
        nsi.zeroBeta = zeroBeta
        nsi.dlgType = dlgType
        nsi.defaultSelect = defaultSelect
        nsi.selectText = selectText
        nsi.templateID = templateID
        nsi.index = index
        nsi.androidName = androidName
        if (androids != null) {
            nsi.androids = androids!!.copyOf()
        }
        return nsi
    }

    fun getSpeakerType(): Byte = speakerType

    fun setSpeakerType(speakerType: Byte) {
        this.speakerType = speakerType
    }

    fun getOverrideSpeakerTemplateID(): Int = overrideSpeakerTemplateID

    fun setOverrideSpeakerTemplateID(overrideSpeakerTemplateID: Int) {
        this.overrideSpeakerTemplateID = overrideSpeakerTemplateID
    }

    fun getParam(): Short = param

    fun setParam(param: Short) {
        this.param = param
    }

    fun getColor(): Byte = color

    fun setColor(color: Byte) {
        this.color = color
    }

    fun getText(): String? = text

    fun setText(text: String?) {
        this.text = text
    }

    fun setMessageType(messageType: NpcMessageType?) {
        this.messageType = messageType
    }

    fun getMessageType(): NpcMessageType? = messageType

    fun setImages(images: Array<String>?) {
        this.images = images
    }

    fun getImages(): Array<String>? = images

    fun setMin(min: Int) {
        this.min = min
    }

    fun getMin(): Int = min

    fun setMax(max: Int) {
        this.max = max
    }

    fun getMax(): Int = max

    fun setDefaultText(defaultText: String?) {
        this.defaultText = defaultText
    }

    fun getDefaultText(): String? = defaultText

    fun getDefaultNumber(): Int = defaultNumber

    fun setDefaultNumber(defaultNumber: Int) {
        this.defaultNumber = defaultNumber
    }

    fun getType(): Byte = type

    fun setType(type: Byte) {
        this.type = type
    }

    fun getTime(): Int = time

    fun setTime(time: Int) {
        this.time = time
    }

    fun getTitle(): String? = title

    fun setTitle(title: String?) {
        this.title = title
    }

    fun getProblemText(): String? = problemText

    fun setProblemText(problemText: String?) {
        this.problemText = problemText
    }

    fun getHintText(): String? = hintText

    fun setHintText(hintText: String?) {
        this.hintText = hintText
    }

    fun getQuizType(): Int = quizType

    fun setQuizType(quizType: Int) {
        this.quizType = quizType
    }

    fun getAnswer(): Int = answer

    fun setAnswer(answer: Int) {
        this.answer = answer
    }

    fun getCorrectAnswers(): Int = correctAnswers

    fun setCorrectAnswers(correctAnswers: Int) {
        this.correctAnswers = correctAnswers
    }

    fun getRemaining(): Int = remaining

    fun setRemaining(remaining: Int) {
        this.remaining = remaining
    }

    fun isAngelicBuster(): Boolean = angelicBuster

    fun setAngelicBuster(angelicBuster: Boolean) {
        this.angelicBuster = angelicBuster
    }

    fun isZeroBeta(): Boolean = zeroBeta

    fun setZeroBeta(zeroBeta: Boolean) {
        this.zeroBeta = zeroBeta
    }

    fun getDlgType(): Int = dlgType

    fun setDlgType(dlgType: Int) {
        this.dlgType = dlgType
    }

    fun setDefaultSelect(defaultSelect: Int) {
        this.defaultSelect = defaultSelect
    }

    fun getDefaultSelect(): Int = defaultSelect

    fun setSelectText(selectText: Array<String>?) {
        this.selectText = selectText
    }

    fun getSelectText(): Array<String>? = selectText

    fun addParam(param: Param) {
        setParam(((getParam().toInt() or param.getVal()) and 0xFF).toShort())
    }

    fun removeParam(param: Param) {
        if ((getParam().toInt() and param.getVal()) != 0) {
            setParam(((getParam().toInt() xor param.getVal()) and 0xFF).toShort())
        }
    }

    fun setOptions(options: IntArray?) {
        this.options = options
    }

    fun getOptions(): IntArray? = options

    fun getDelay(): Int = delay

    fun setDelay(delay: Int) {
        this.delay = delay
    }

    fun resetParam() {
        setParam(0.toShort())
    }

    fun reset() {
        resetParam()
        messageType = null
        setSpeakerType(0.toByte())
        setColor(0.toByte())
        delay = 0
    }

    fun hasParam(param: Param): Boolean = (getParam().toInt() and param.getVal()) != 0

    fun getTemplateID(): Int = templateID

    fun setTemplateID(templateID: Int) {
        this.templateID = templateID
    }

    fun setInnerOverrideSpeakerTemplateID(innerOverrideSpeakerTemplateID: Int) {
        param = (param.toInt() or 0x4).toShort()
        this.innerOverrideSpeakerTemplateID = innerOverrideSpeakerTemplateID
    }

    fun getInnerOverrideSpeakerTemplateID(): Int = innerOverrideSpeakerTemplateID

    /** Whether the dialog goes out while the character is in in-game direction mode (a scene). */
    fun isInDirectionMode(): Boolean = inDirectionMode

    fun setInDirectionMode(inDirectionMode: Boolean) {
        this.inDirectionMode = inDirectionMode
    }

    /** The line's number among the say lines of its script, from 1 (the client sends it back with the answer). */
    fun getSayIndex(): Int = sayIndex

    fun setSayIndex(sayIndex: Int) {
        this.sayIndex = sayIndex
    }

    fun getIndex(): Int = index

    fun setIndex(index: Int) {
        this.index = index
    }

    fun getAndroidName(): String? = androidName

    fun setAndroidName(androidName: String?) {
        this.androidName = androidName
    }

    fun getAndroids(): IntArray? = androids

    fun setAndroids(androids: IntArray?) {
        this.androids = androids
    }

    enum class Param(private val v: Int) {
        NotCancellable(0x1),
        PlayerAsSpeaker(0x2),
        PlayerAsSpeakerNoEndChat(0x3),
        OverrideSpeakerID(0x4),
        FlipSpeaker(0x8),
        FlipSpeakerNoEndChat(0x9),
        PlayerAsSpeakerFlip(0x10),
        PlayerAsSpeakerFlipNoEndChat(0x11),

        // Standard BoxChat if Color = 1  |  Zero BoxChat if Color = 0
        BoxChat(0x20),
        BoxChatNoEndChat(0x21),
        BoxChatAsPlayer(0x22),
        BoxChatAsPlayerNoEndChat(0x23),
        BoxChatOverrideSpeakerNoEndChat(0x25),
        FlipBoxChat(0x28),
        FlipBoxChatNoEscape(0x29),
        FlipBoxChatAsPlayer(0x30),
        FlipBoxChatAsPlayerNoEscape(0x31);

        fun getVal(): Int = v
    }
}
