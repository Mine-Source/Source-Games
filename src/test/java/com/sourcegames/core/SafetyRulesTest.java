package com.sourcegames.core;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SafetyRulesTest {

    @Test
    void arenaNamesRejectTraversalAndInvalidCharacters() {
        assertTrue(SafetyRules.validArenaName("parkour_01"));
        assertTrue(SafetyRules.validArenaName("Arena-A"));
        assertFalse(SafetyRules.validArenaName("../outside"));
        assertFalse(SafetyRules.validArenaName("arena name"));
        assertFalse(SafetyRules.validArenaName(""));
        assertFalse(SafetyRules.validArenaName(null));
    }

    @Test
    void scheduledEventsCannotBypassMasterSwitch() {
        assertTrue(SafetyRules.scheduleArmed(true, true));
        assertFalse(SafetyRules.scheduleArmed(false, true));
        assertFalse(SafetyRules.scheduleArmed(true, false));
        assertFalse(SafetyRules.scheduleArmed(false, false));
    }

    @Test
    void timeValidationAcceptsOnlyTwentyFourHourClock() {
        assertTrue(SafetyRules.validTime("00:00"));
        assertTrue(SafetyRules.validTime("23:59"));
        assertFalse(SafetyRules.validTime("24:00"));
        assertFalse(SafetyRules.validTime("9:30"));
        assertFalse(SafetyRules.validTime("12:60"));
        assertFalse(SafetyRules.validTime(null));
    }

    @Test
    void numericValidationRejectsNanAndInfinity() {
        assertTrue(SafetyRules.inRange(5.0, 0.0, 10.0));
        assertFalse(SafetyRules.inRange(Double.NaN, 0.0, 10.0));
        assertFalse(SafetyRules.inRange(Double.POSITIVE_INFINITY, 0.0, 10.0));
        assertFalse(SafetyRules.inRange(-0.1, 0.0, 10.0));
        assertFalse(SafetyRules.inRange(10.1, 0.0, 10.0));
        assertEquals(15, SafetyRules.boundedInt(0, 15, 1, 240));
        assertEquals(30, SafetyRules.boundedInt(30, 15, 1, 240));
        assertEquals(15, SafetyRules.boundedInt(999, 15, 1, 240));
    }

    @Test
    void databasePathMustStayInsidePluginFolder() {
        Path base = Path.of("plugins", "SourceGames");
        assertEquals(base.toAbsolutePath().normalize().resolve("data/stats.db"),
                SafetyRules.resolveDataFile(base, "data/stats.db"));
        assertThrows(IllegalArgumentException.class,
                () -> SafetyRules.resolveDataFile(base, "../../server.properties"));
        assertThrows(IllegalArgumentException.class,
                () -> SafetyRules.resolveDataFile(base, "/tmp/outside.db"));
        assertThrows(IllegalArgumentException.class,
                () -> SafetyRules.resolveDataFile(base, "..\\\\..\\\\outside.db"));
        assertThrows(IllegalArgumentException.class,
                () -> SafetyRules.resolveDataFile(base, "C:\\\\outside.db"));
        assertThrows(IllegalArgumentException.class,
                () -> SafetyRules.resolveDataFile(base, ""));
    }
}
