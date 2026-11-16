package net.swordie.ms.client.character.skills;

import net.swordie.ms.util.Rect;

/** One numbered spot of a multi-area skill: the server offers the rects, the client sends back the ones it keeps. */
public record AreaDotRect(int index, Rect rect) {
}
