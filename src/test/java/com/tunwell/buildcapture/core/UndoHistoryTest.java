package com.tunwell.buildcapture.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UndoHistoryTest {
    @Test void restoresNewestFirst() {
        UndoHistory<String> history = new UndoHistory<>(String::length);
        history.push("first", 10, 100);
        history.push("second", 10, 100);
        assertEquals("second", history.peek());
        assertEquals("second", history.pop());
        assertEquals("first", history.pop());
        assertNull(history.pop());
        assertEquals(0, history.size());
    }

    @Test void boundsTheTotalBudgetNotEachEditSeparately() {
        UndoHistory<Integer> history = new UndoHistory<>(i -> i);
        history.push(4, 10, 8);
        history.push(3, 10, 8);
        history.push(5, 10, 8);
        assertEquals(2, history.size());
        assertEquals(5, history.pop());
        assertEquals(3, history.pop());
    }

    @Test void boundsDepthEvenForZeroBlockEdits() {
        UndoHistory<Integer> history = new UndoHistory<>(i -> 0);
        for (int i = 0; i < 20; i++) history.push(i, 3, 100);
        assertEquals(3, history.size());
        assertEquals(19, history.pop());
        assertEquals(18, history.pop());
        assertEquals(17, history.pop());
        assertNull(history.peek());
    }

    @Test void accountsForPopsAndConfigurationChanges() {
        UndoHistory<Integer> history = new UndoHistory<>(i -> i);
        history.push(4, 10, 8);
        history.push(4, 10, 8);
        history.pop();
        history.push(4, 10, 8);
        assertEquals(2, history.size());
        history.push(2, 1, 2);
        assertEquals(1, history.size());
        assertEquals(2, history.peek());
    }

    @Test void oversizedEditAndClearDropTheWholeHistory() {
        UndoHistory<Integer> history = new UndoHistory<>(i -> i);
        history.push(4, 10, 8);
        history.push(9, 10, 8);
        assertEquals(0, history.size());
        history.push(1, 10, 8);
        history.clear();
        history.push(8, 10, 8);
        assertEquals(8, history.pop());
        history.push(1, 0, 8);
        assertNull(history.peek());
    }
}
