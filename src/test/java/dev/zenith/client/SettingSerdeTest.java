package dev.zenith.client;

import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.EnumSetting;
import dev.zenith.client.module.setting.NumberSetting;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SettingSerdeTest {
    enum Mode { A, B, C }

    @Test void boolRoundTrip() {
        BoolSetting s = new BoolSetting("x", "y", false);
        s.set(true);
        var j = s.toJson();
        BoolSetting s2 = new BoolSetting("x", "y", false);
        s2.fromJson(j);
        assertTrue(s2.get());
    }

    @Test void numberClamps() {
        NumberSetting n = new NumberSetting("x", "y", 5, 0, 10, 1);
        n.set(99.0);
        assertEquals(10.0, n.get());
        n.set(-5.0);
        assertEquals(0.0, n.get());
    }

    @Test void enumCycle() {
        EnumSetting<Mode> e = new EnumSetting<>("x", "y", Mode.A);
        e.cycle();
        assertEquals(Mode.B, e.get());
        e.cycle(); e.cycle();
        assertEquals(Mode.A, e.get());
    }
}
