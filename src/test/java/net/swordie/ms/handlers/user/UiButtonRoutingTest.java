package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.BurningGifts;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HyperBlinkTutorial;
import net.swordie.ms.client.character.challenger.ItemBurningPlus;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

/** A UI_BUTTON_REQUEST goes to the window's own handler by its window id, and to no other. */
public class UiButtonRoutingTest {

    private static final int BUTTON = 2022;
    private static final int HYPER_STEPUP = 1346;

    private static InPacket packet(int ui, int button) {
        return new InPacket(new byte[]{(byte) ui, (byte) (ui >> 8), (byte) (ui >> 16), (byte) (ui >> 24),
                (byte) button, (byte) (button >> 8), (byte) (button >> 16), (byte) (button >> 24)});
    }

    private interface Check {
        void run(MockedStatic<WinterCountdown> winter, MockedStatic<BurningGifts> gifts,
                 MockedStatic<ItemBurningWindow> window, MockedStatic<ItemBurningPlus> plus, Char chr);
    }

    private static void route(int ui, Check check) {
        Char chr = mock(Char.class);
        try (var winter = mockStatic(WinterCountdown.class);
             var gifts = mockStatic(BurningGifts.class);
             var window = mockStatic(ItemBurningWindow.class);
             var plus = mockStatic(ItemBurningPlus.class);
             var battlesim = mockStatic(BattlesimInstanceHelper.class);
             var blink = mockStatic(HyperBlinkTutorial.class)) {
            winter.when(() -> WinterCountdown.onButton(any(), anyInt(), anyInt()))
                    .thenAnswer(i -> (int) i.getArgument(1) == WinterCountdown.WINDOW);
            window.when(() -> ItemBurningWindow.onButton(any(), anyInt(), anyInt()))
                    .thenAnswer(i -> (int) i.getArgument(1) == ItemBurningWindow.UI);
            UserHandler.handleUiButton(chr, packet(ui, BUTTON));
            check.run(winter, gifts, window, plus, chr);
        }
    }

    @Test
    public void winterCountdownWindowReachesItsHandlerAndNotTheBurningGifts() {
        route(WinterCountdown.WINDOW, (winter, gifts, window, plus, chr) -> {
            winter.verify(() -> WinterCountdown.onButton(chr, WinterCountdown.WINDOW, BUTTON), times(1));
            gifts.verify(() -> BurningGifts.onButton(any(), anyInt(), anyInt()), never());
            plus.verify(() -> ItemBurningPlus.onButton(any(), anyInt(), anyInt()), never());
        });
    }

    @Test
    public void itemBurningWindowStaysWithItsOwnHandler() {
        route(ItemBurningWindow.UI, (winter, gifts, window, plus, chr) -> {
            window.verify(() -> ItemBurningWindow.onButton(chr, ItemBurningWindow.UI, BUTTON), times(1));
            gifts.verify(() -> BurningGifts.onButton(any(), anyInt(), anyInt()), never());
        });
    }

    @Test
    public void hyperStepupAndItemBurningPlusStillReachTheirHandlers() {
        route(HYPER_STEPUP, (winter, gifts, window, plus, chr) -> {
            gifts.verify(() -> BurningGifts.onButton(chr, HYPER_STEPUP, BUTTON), times(1));
            plus.verify(() -> ItemBurningPlus.onButton(chr, HYPER_STEPUP, BUTTON), times(1));
        });
        route(ItemBurningPlus.WINDOW, (winter, gifts, window, plus, chr) -> {
            gifts.verify(() -> BurningGifts.onButton(chr, ItemBurningPlus.WINDOW, BUTTON), times(1));
            plus.verify(() -> ItemBurningPlus.onButton(chr, ItemBurningPlus.WINDOW, BUTTON), times(1));
        });
    }
}
