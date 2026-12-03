package net.swordie.ms.enums

enum class AccountType(private val v: Int) {

    Player(0),
    Tester(1 shl 5),
    Intern(1 shl 3),
    GameMaster(1 shl 4),
    Admin(1 shl 4);

    fun getVal(): Int = v

    fun isGmOrAdmin(): Boolean = this == GameMaster || this == Admin
}
