package com.sourcegames.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameSelectionPolicyTest {

    @Test
    void allowsSelectionOnlyWhenGameIsEnabledEventIsIdleAndArenaIsReady() {
        assertTrue(EventManager.canStartForGame(true, EventManager.Phase.IDLE, true));
    }

    @Test
    void rejectsDisabledGames() {
        assertFalse(EventManager.canStartForGame(false, EventManager.Phase.IDLE, true));
    }

    @Test
    void rejectsSelectionWhenAnotherEventIsActive() {
        assertFalse(EventManager.canStartForGame(true, EventManager.Phase.SIGNUP, true));
        assertFalse(EventManager.canStartForGame(true, EventManager.Phase.COUNTDOWN, true));
        assertFalse(EventManager.canStartForGame(true, EventManager.Phase.RUNNING, true));
    }

    @Test
    void rejectsGamesWithoutReadyArenas() {
        assertFalse(EventManager.canStartForGame(true, EventManager.Phase.IDLE, false));
    }
}
