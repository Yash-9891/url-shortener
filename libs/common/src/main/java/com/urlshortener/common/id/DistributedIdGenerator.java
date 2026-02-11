package com.urlshortener.common.id;

import java.security.SecureRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Distributed ID Generator using Snowflake-inspired algorithm.
 * 
 * Structure (64 bits total):
 * - 1 bit: sign (always 0)
 * - 41 bits: timestamp (ms since custom epoch, ~69 years)
 * - 10 bits: worker ID (1024 unique workers)
 * - 12 bits: sequence (4096 IDs per ms per worker)
 * 
 * Thread-safe implementation suitable for high-throughput ID generation.
 */
public class DistributedIdGenerator {
    
    // Custom epoch: 2024-01-01 00:00:00 UTC
    private static final long CUSTOM_EPOCH = 1704067200000L;
    
    // Bit allocation
    private static final int WORKER_ID_BITS = 10;
    private static final int SEQUENCE_BITS = 12;
    
    // Max values
    private static final long MAX_WORKER_ID = (1L << WORKER_ID_BITS) - 1; // 1023
    private static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1;   // 4095
    
    // Bit shifts
    private static final int WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final int TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    
    // Base62 alphabet (URL-safe, case-sensitive)
    private static final String BASE62_ALPHABET = 
        "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    
    private final long workerId;
    private final AtomicLong sequence = new AtomicLong(0);
    private volatile long lastTimestamp = -1L;
    private final Object lock = new Object();
    
    /**
     * Create generator with specified worker ID.
     * 
     * @param workerId Unique worker ID (0-1023)
     */
    public DistributedIdGenerator(long workerId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                "Worker ID must be between 0 and " + MAX_WORKER_ID);
        }
        this.workerId = workerId;
    }
    
    /**
     * Create generator with random worker ID.
     * Suitable for environments where worker coordination is impractical.
     */
    public DistributedIdGenerator() {
        this(new SecureRandom().nextLong() & MAX_WORKER_ID);
    }
    
    /**
     * Generate a unique 64-bit ID.
     */
    public long generateId() {
        synchronized (lock) {
            long timestamp = currentTimeMillis();
            
            // Handle clock drift
            if (timestamp < lastTimestamp) {
                long offset = lastTimestamp - timestamp;
                if (offset <= 5) {
                    // Small drift: wait it out
                    try {
                        Thread.sleep(offset + 1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    timestamp = currentTimeMillis();
                } else {
                    throw new IllegalStateException(
                        "Clock moved backwards by " + offset + " ms");
                }
            }
            
            if (timestamp == lastTimestamp) {
                long seq = sequence.incrementAndGet() & MAX_SEQUENCE;
                if (seq == 0) {
                    // Sequence exhausted, wait for next millisecond
                    timestamp = waitNextMillis(timestamp);
                }
            } else {
                sequence.set(0);
            }
            
            lastTimestamp = timestamp;
            
            return ((timestamp - CUSTOM_EPOCH) << TIMESTAMP_SHIFT)
                    | (workerId << WORKER_ID_SHIFT)
                    | sequence.get();
        }
    }
    
    /**
     * Generate a short code (Base62 encoded).
     * Produces 7-11 character codes.
     */
    public String generateShortCode() {
        return toBase62(generateId());
    }
    
    /**
     * Generate a short code with fixed length (7 characters).
     * Uses modulo to ensure consistent length.
     */
    public String generateShortCode(int length) {
        if (length < 6 || length > 12) {
            throw new IllegalArgumentException("Length must be between 6 and 12");
        }
        
        long id = generateId();
        long maxValue = (long) Math.pow(62, length);
        long boundedId = Math.abs(id % maxValue);
        
        return padBase62(boundedId, length);
    }
    
    /**
     * Convert a number to Base62 string.
     */
    public static String toBase62(long num) {
        if (num == 0) return "0";
        if (num < 0) num = -num;
        
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            sb.insert(0, BASE62_ALPHABET.charAt((int) (num % 62)));
            num /= 62;
        }
        return sb.toString();
    }
    
    /**
     * Convert Base62 string back to number.
     */
    public static long fromBase62(String str) {
        long result = 0;
        for (char c : str.toCharArray()) {
            result = result * 62 + BASE62_ALPHABET.indexOf(c);
        }
        return result;
    }
    
    /**
     * Pad Base62 to fixed length.
     */
    private static String padBase62(long num, int length) {
        String encoded = toBase62(num);
        while (encoded.length() < length) {
            encoded = "0" + encoded;
        }
        return encoded;
    }
    
    private long currentTimeMillis() {
        return System.currentTimeMillis();
    }
    
    private long waitNextMillis(long lastTimestamp) {
        long timestamp = currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = currentTimeMillis();
        }
        return timestamp;
    }
    
    /**
     * Extract timestamp from ID.
     */
    public static long extractTimestamp(long id) {
        return (id >> TIMESTAMP_SHIFT) + CUSTOM_EPOCH;
    }
    
    /**
     * Extract worker ID from ID.
     */
    public static long extractWorkerId(long id) {
        return (id >> WORKER_ID_SHIFT) & MAX_WORKER_ID;
    }
    
    /**
     * Get the worker ID for this generator.
     */
    public long getWorkerId() {
        return workerId;
    }
}
