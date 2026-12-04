package net.swordie.ms.handlers

import net.swordie.ms.handlers.header.InHeader

@Retention(AnnotationRetention.RUNTIME)
annotation class Handler(
    val op: InHeader = InHeader.NO,
    val ops: Array<InHeader> = [],
)
