package it.polimi.galaxy_trucker.controller;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class PendingChoiceTest {
    @Test
    void testSetAndGetResult_Success() throws InterruptedException {
        PendingChoice<String> pendingChoice = new PendingChoice<>("testContext1");
        String testResult = "TestResult";
        final AtomicReference<String> resultHolder = new AtomicReference<>();
        final CountDownLatch testCompletionLatch = new CountDownLatch(1);
        assertFalse(pendingChoice.isResultSet());
        Thread getterThread = new Thread(() -> {
            try {
                resultHolder.set(pendingChoice.getResult(2000));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                testCompletionLatch.countDown();
            }
        });
        Thread setterThread = new Thread(() -> {
            try {
                Thread.sleep(100);
                pendingChoice.setResult(testResult);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        getterThread.start();
        Thread.sleep(10);
        setterThread.start();
        boolean getterFinishedInTime = testCompletionLatch.await(2500, TimeUnit.MILLISECONDS);
        assertTrue(getterFinishedInTime, "Getter thread did not complete its operation in the expected time.");
        setterThread.join(500);
        assertTrue(pendingChoice.isResultSet(), "Result should have been set by the setter thread.");
    }

    @Test
    void testGetResult_Timeout() throws InterruptedException {
        PendingChoice<Integer> pendingChoice = new PendingChoice<>("testContextTimeout");
        long shortTimeout = 50;
        assertFalse(pendingChoice.isResultSet());
        Integer result = pendingChoice.getResult(shortTimeout);
        assertNull(result, "Result should be null after timeout if not set");
        assertFalse(pendingChoice.isResultSet(),
            "Result should still not be considered set after timeout if it wasn't explicitly set");
    }

    @Test
    void testIsResultSet_CorrectStates() throws InterruptedException {
        PendingChoice<Boolean> pendingChoice = new PendingChoice<>("testContextSet");
        assertFalse(pendingChoice.isResultSet());
        pendingChoice.setResult(true);
        assertTrue(pendingChoice.isResultSet());
        pendingChoice.setResult(false);
        assertTrue(pendingChoice.isResultSet());
        assertEquals(true, pendingChoice.getResult(10), "Result should be the first one set.");
    }

    @Test
    void testGetResult_Interrupted() throws InterruptedException {
        PendingChoice<String> pendingChoice = new PendingChoice<>("testContextInterrupt");
        AtomicReference<String> resultRef = new AtomicReference<>();
        AtomicReference<Boolean> interruptedFlag = new AtomicReference<>(false);
        final CountDownLatch testLatch = new CountDownLatch(1);
        Thread getterThread = new Thread(() -> {
            try {
                resultRef.set(pendingChoice.getResult(1000));
            } catch (InterruptedException e) {
                interruptedFlag.set(true);
            } finally {
                testLatch.countDown();
            }
        });
        getterThread.start();
        Thread.sleep(50);
        getterThread.interrupt();
        boolean finished = testLatch.await(500, TimeUnit.MILLISECONDS);
        assertTrue(finished, "Getter thread should have finished after interrupt.");
        assertTrue(interruptedFlag.get(), "Getter thread's interrupted flag should be true.");
        assertNull(resultRef.get(), "Result should be null if interrupted before a result was set.");
        assertFalse(pendingChoice.isResultSet(), "Result should not be set if interrupted.");
    }

    @Test
    void testGetResult_AlreadySet_ReturnsImmediately() throws InterruptedException {
        PendingChoice<String> pendingChoice = new PendingChoice<>("testContextAlreadySet");
        String preSetResult = "PreSet";
        pendingChoice.setResult(preSetResult);
        assertTrue(pendingChoice.isResultSet());
        String result = pendingChoice.getResult(1);
        assertEquals(preSetResult, result);
    }

    @Test
    void testChoiceContextId_IsStored() {
        String contextId = "myUniqueContext";
        PendingChoice<Double> pendingChoice = new PendingChoice<>(contextId);
        assertEquals(contextId, pendingChoice.getChoiceContextId());
    }
}