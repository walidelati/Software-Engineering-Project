package it.polimi.galaxy_trucker.controller;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The PendingChoice class represents a pending choice or decision that must be resolved
 * within a certain context. It can be used to manage a result asynchronously, allowing
 * other parts of the application to wait for or retrieve the result when it becomes available.
 * It employs synchronization mechanisms to ensure thread safety and proper result retrieval.
 *
 * @param <T> The type of the result that this PendingChoice will hold.
 */
public class PendingChoice<T> {
    private final CountDownLatch latch = new CountDownLatch(1);
    private final String choiceContextId;
    private T result;
    private boolean resultSet = false;

    public PendingChoice(String choiceContextId) {
        this.choiceContextId = choiceContextId;
    }

    public String getChoiceContextId() {
        return choiceContextId;
    }

    public synchronized void setResult(T result) {
        if (!resultSet) {
            this.result = result;
            this.resultSet = true;
            latch.countDown();
        }
    }

    public synchronized T getResult(long timeoutMillis) throws InterruptedException {
        if (!resultSet) {
            boolean success = latch.await(timeoutMillis, TimeUnit.MILLISECONDS);
            if (!success && !resultSet) {
                System.err.println("Timeout waiting for choice: " + choiceContextId);
                return null;
            }
        }
        return result;
    }

    public synchronized boolean isResultSet() {
        return resultSet;
    }
}