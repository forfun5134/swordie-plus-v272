package net.swordie.ms.client.character.commands

import net.swordie.ms.enums.AccountType

/** Marks a chat command; the names it answers to, and the account type it needs. */
@Retention(AnnotationRetention.RUNTIME)
annotation class Command(val names: Array<String>, val requiredType: AccountType)
