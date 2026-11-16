package net.swordie.ms.client.character.items;

import org.junit.Assert;
import org.junit.Test;

/** Coloring Prism colours (docs/coloring-prism.md). */
public class ColoringPrismTest {

    @Test
    public void coloursPackAsTheWindowSendsThem() {
        // the window's Apply with hue 296 and both sliders at 100: 0x11286464 / 0x21286464 (client v271.5)
        Assert.assertEquals(0x11286464, ColoringPrism.pack(1, 296, 100, 100));
        Assert.assertEquals(0x21286464, ColoringPrism.pack(2, 296, 100, 100));
    }

    @Test
    public void randomColoursKeepTheirTagAndAHue() {
        for (int i = 0; i < 200; i++) {
            ColoringPrism.Colours c = ColoringPrism.randomColours();
            Assert.assertEquals(1, c.first() >>> 28);
            Assert.assertEquals(2, c.second() >>> 28);
            int hue = c.first() >>> 16 & 0x1FF;
            Assert.assertTrue(hue >= 1 && hue < 360);
            Assert.assertTrue(c.isSet());
        }
        Assert.assertFalse(ColoringPrism.Colours.NONE.isSet());
    }

    @Test
    public void cashPositionsMapToLookSlots() {
        Assert.assertEquals(11, ColoringPrism.lookSlot(-111)); // cash weapon
        Assert.assertEquals(51, ColoringPrism.lookSlot(-151)); // cash shoulder
        Assert.assertEquals(-1, ColoringPrism.lookSlot(-11));  // a normal weapon can't be coloured
        Assert.assertEquals(-1, ColoringPrism.lookSlot(-1500)); // Zero's Beta layout
    }

    @Test
    public void onlyPrismsCount() {
        Assert.assertTrue(ColoringPrism.isColoringPrism(ColoringPrism.PREMIUM));
        Assert.assertTrue(ColoringPrism.isColoringPrism(ColoringPrism.RESTORE));
        Assert.assertFalse(ColoringPrism.isColoringPrism(5782004)); // Weapon Effect Prism is something else
        Assert.assertTrue(ColoringPrism.sendsColours(ColoringPrism.PREMIUM));
        Assert.assertFalse(ColoringPrism.sendsColours(ColoringPrism.REGULAR));
    }
}
