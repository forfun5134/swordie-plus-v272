package net.swordie.ms.connection.packet.potential

/** A POTENTIAL_RPC_RESULT reply's result: Ok plays the window's success effect. */
enum class PotentialRpcResultCode(private val v: Int) {
    Ok(0),
    Failed(1);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun of(ok: Boolean): PotentialRpcResultCode = if (ok) Ok else Failed
    }
}
