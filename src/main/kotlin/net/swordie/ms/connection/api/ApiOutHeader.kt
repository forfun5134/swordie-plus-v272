package net.swordie.ms.connection.api

/** The launcher's answer opcodes. */
enum class ApiOutHeader(val `val`: Int) {
    REQUEST_TOKEN_RESULT(100),
    CREATE_ACCOUNT_RESULT(101),
    REQUEST_TOKEN_RESULT_X64(102),
    ACCOUNT_DATA_RESULT_X64(103);

    fun getVal(): Int = `val`

    companion object {
        /** @return the header with this value, or null */
        @JvmStatic
        fun getByVal(`val`: Int): ApiOutHeader? = entries.firstOrNull { it.getVal() == `val` }
    }
}
