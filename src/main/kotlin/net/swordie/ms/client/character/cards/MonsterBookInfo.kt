package net.swordie.ms.client.character.cards

import net.swordie.ms.constants.ItemConstants
import javax.persistence.CollectionTable
import javax.persistence.Column
import javax.persistence.ElementCollection
import javax.persistence.Entity
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.JoinColumn
import javax.persistence.Table

/** A character's monster book: the cards it holds, and the set and cover it shows. */
@Entity
@Table(name = "monsterbookinfos")
class MonsterBookInfo(init: Boolean) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Int = 0

    @ElementCollection
    @CollectionTable(name = "monsterbookcards", joinColumns = [JoinColumn(name = "bookID")])
    @Column(name = "cardID")
    var cards: MutableSet<Int> = HashSet()

    var setID: Int = 0

    var coverID: Int = 0

    init {
        if (init) {
            setID = -1
            coverID = -1
        }
    }

    /** @return whether the book holds the card the given item carries */
    fun hasCard(cardID: Int): Boolean = cards.contains(cardID % ItemConstants.MOB_CARD_BASE_ID)

    fun addCard(itemID: Int) {
        cards.add(itemID % ItemConstants.MOB_CARD_BASE_ID)
    }
}
