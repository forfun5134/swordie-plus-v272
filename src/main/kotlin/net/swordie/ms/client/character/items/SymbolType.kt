package net.swordie.ms.client.character.items

import net.swordie.ms.constants.ItemConstants

enum class SymbolType {
    Arcane,
    Authentic,
    ;

    companion object {
        @JvmStatic
        fun byItemId(itemId: Int): SymbolType? =
            if (ItemConstants.isArcaneSymbol(itemId)) {
                Arcane
            } else if (ItemConstants.isAuthenticForceSymbol(itemId) || ItemConstants.isGrandSymbol(itemId)) {
                Authentic
            } else {
                null
            }
    }
}
