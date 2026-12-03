package net.swordie.webapi.protocol.result

@JvmRecord
data class TradeLogRecord(
    val uuid: String?,
    val character: String?,
    val timeOfTrade: String?,
    val charNameFrom: String?,
    val charNameTo: String?,
    val usernameFrom: String?,
    val usernameTo: String?,
    val itemsFrom: List<String?>?,
    val itemsTo: List<String?>?,
    val moneyFrom: StringBuilder?,
    val moneyTo: StringBuilder?,
    val nxFrom: StringBuilder?,
    val nxTo: StringBuilder?,
    val tradeType: String?,
)
