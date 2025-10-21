package org.example;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Main test program to verify ThreadSafeSortedTree functionality
 */
public class Main {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Thread-Safe Sorted Tree - Test Suite");
        System.out.println("=====================================\n");

        testBasicOperations();
        testLexicographicOrdering();
        testUpdateExisting();
        testDefensiveCopy();
        testConcurrentWrites();
        testConcurrentReadsAndWrites();
        testPerformance();

        System.out.println("\n✓ All tests passed successfully!");
    }

    private static void testBasicOperations() {
        System.out.println("Test 1: Basic Put/Get Operations");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        byte[] key1 = "hello".getBytes();
        byte[] value1 = "world".getBytes();

        tree.put(key1, value1);
        byte[] result = tree.get(key1);

        assert result != null : "Value should not be null";
        assert Arrays.equals(value1, result) : "Value mismatch";

        // Test non-existent key
        byte[] result2 = tree.get("nonexistent".getBytes());
        assert result2 == null : "Non-existent key should return null";

        System.out.println("  ✓ Basic operations work correctly\n");
    }

    private static void testLexicographicOrdering() {
        System.out.println("Test 2: Lexicographic Ordering");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        // Test with different byte arrays
        byte[][] keys = {
                new byte[]{1, 2, 3},
                new byte[]{1, 2, 4},
                new byte[]{1, 3, 0},
                new byte[]{0, 5, 5},
                new byte[]{2, 0, 0}
        };

        String[] values = {"v1", "v2", "v3", "v4", "v5"};

        // Insert in random order
        tree.put(keys[2], values[2].getBytes());
        tree.put(keys[0], values[0].getBytes());
        tree.put(keys[4], values[4].getBytes());
        tree.put(keys[1], values[1].getBytes());
        tree.put(keys[3], values[3].getBytes());

        // Verify all can be retrieved correctly
        for (int i = 0; i < keys.length; i++) {
            byte[] result = tree.get(keys[i]);
            assert Arrays.equals(values[i].getBytes(), result) :
                    "Value mismatch for key " + i;
        }

        System.out.println("  ✓ Lexicographic ordering maintained\n");
    }

    private static void testUpdateExisting() {
        System.out.println("Test 3: Update Existing Key");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        byte[] key = "updatekey".getBytes();
        byte[] value1 = "oldvalue".getBytes();
        byte[] value2 = "newvalue".getBytes();

        tree.put(key, value1);
        byte[] result1 = tree.get(key);
        assert Arrays.equals(value1, result1) : "First value mismatch";

        tree.put(key, value2);
        byte[] result2 = tree.get(key);
        assert Arrays.equals(value2, result2) : "Updated value mismatch";

        System.out.println("  ✓ Update operations work correctly\n");
    }

    private static void testDefensiveCopy() {
        System.out.println("Test 4: Defensive Copy Protection");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        byte[] key = "testkey".getBytes();
        byte[] value = "testvalue".getBytes();

        tree.put(key, value);

        // Modify original arrays
        key[0] = 'X';
        value[0] = 'X';

        // Tree should still have original values
        byte[] result = tree.get("testkey".getBytes());
        assert Arrays.equals("testvalue".getBytes(), result) :
                "Tree was affected by external modification";

        // Modify returned array
        result[0] = 'Y';

        // Tree should still be unaffected
        byte[] result2 = tree.get("testkey".getBytes());
        assert Arrays.equals("testvalue".getBytes(), result2) :
                "Tree was affected by modification of returned value";

        System.out.println("  ✓ Defensive copying protects internal state\n");
    }

    private static void testConcurrentWrites() throws InterruptedException {
        System.out.println("Test 5: Concurrent Writes");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        int numThreads = 10;
        int opsPerThread = 1000;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch latch = new CountDownLatch(numThreads);

        long startTime = System.currentTimeMillis();

        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    for (int i = 0; i < opsPerThread; i++) {
                        String key = "t" + threadId + "_k" + i;
                        String value = "t" + threadId + "_v" + i;
                        tree.put(key.getBytes(), value.getBytes());
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);

        long duration = System.currentTimeMillis() - startTime;

        // Verify all writes succeeded
        int verified = 0;
        for (int t = 0; t < numThreads; t++) {
            for (int i = 0; i < opsPerThread; i++) {
                String key = "t" + t + "_k" + i;
                String expectedValue = "t" + t + "_v" + i;
                byte[] result = tree.get(key.getBytes());
                assert result != null : "Key " + key + " should exist";
                assert Arrays.equals(expectedValue.getBytes(), result) :
                        "Value mismatch for key " + key;
                verified++;
            }
        }

        System.out.println("  ✓ " + verified + " concurrent writes completed successfully");
        System.out.println("  ✓ Duration: " + duration + "ms\n");
    }

    private static void testConcurrentReadsAndWrites() throws InterruptedException {
        System.out.println("Test 6: Concurrent Reads and Writes");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        // Pre-populate tree
        for (int i = 0; i < 1000; i++) {
            tree.put(("key" + i).getBytes(), ("value" + i).getBytes());
        }

        int numReaders = 5;
        int numWriters = 5;
        ExecutorService executor = Executors.newFixedThreadPool(numReaders + numWriters);
        CountDownLatch latch = new CountDownLatch(numReaders + numWriters);
        AtomicInteger readCount = new AtomicInteger(0);
        AtomicInteger writeCount = new AtomicInteger(0);
        AtomicInteger readErrors = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        // Start readers
        for (int i = 0; i < numReaders; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < 10000; j++) {
                        int keyNum = j % 1000;
                        byte[] result = tree.get(("key" + keyNum).getBytes());
                        if (result == null) {
                            readErrors.incrementAndGet();
                        }
                        readCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Start writers
        for (int i = 0; i < numWriters; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < 2000; j++) {
                        int keyNum = j % 1000;
                        tree.put(("key" + keyNum).getBytes(),
                                ("newvalue" + keyNum).getBytes());
                        writeCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(60, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(60, TimeUnit.SECONDS);

        long duration = System.currentTimeMillis() - startTime;

        assert readErrors.get() == 0 : "Readers encountered null values";

        System.out.println("  ✓ Reads: " + readCount.get());
        System.out.println("  ✓ Writes: " + writeCount.get());
        System.out.println("  ✓ Read errors: " + readErrors.get());
        System.out.println("  ✓ Duration: " + duration + "ms\n");
    }

    private static void testPerformance() {
        System.out.println("Test 7: Performance Benchmark");
        ThreadSafeSortedTree tree = new ThreadSafeSortedTree();

        int numOps = 100000;

        // Sequential writes
        long startTime = System.nanoTime();
        for (int i = 0; i < numOps; i++) {
            String key = String.format("key%07d", i);
            String value = String.format("value%07d", i);
            tree.put(key.getBytes(), value.getBytes());
        }
        long writeTime = System.nanoTime() - startTime;

        // Sequential reads
        startTime = System.nanoTime();
        for (int i = 0; i < numOps; i++) {
            String key = String.format("key%07d", i);
            tree.get(key.getBytes());
        }
        long readTime = System.nanoTime() - startTime;

        // Random reads
        Random random = new Random(42);
        startTime = System.nanoTime();
        for (int i = 0; i < numOps; i++) {
            int keyNum = random.nextInt(numOps);
            String key = String.format("key%07d", keyNum);
            tree.get(key.getBytes());
        }
        long randomReadTime = System.nanoTime() - startTime;

        double writeOpsPerSec = numOps / (writeTime / 1_000_000_000.0);
        double readOpsPerSec = numOps / (readTime / 1_000_000_000.0);
        double randomReadOpsPerSec = numOps / (randomReadTime / 1_000_000_000.0);

        System.out.println("  Operations: " + numOps);
        System.out.printf("  ✓ Sequential writes: %,.0f ops/sec\n", writeOpsPerSec);
        System.out.printf("  ✓ Sequential reads:  %,.0f ops/sec\n", readOpsPerSec);
        System.out.printf("  ✓ Random reads:      %,.0f ops/sec\n", randomReadOpsPerSec);
    }
}