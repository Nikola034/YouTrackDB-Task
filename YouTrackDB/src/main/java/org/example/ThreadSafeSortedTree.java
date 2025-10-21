package org.example;

import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.Arrays;

/**
 * Thread-safe Red-Black Tree implementation for byte[] keys and values.
 * Provides O(log n) get and put operations with lexicographic byte array ordering.
 */
public class ThreadSafeSortedTree {

    private static final boolean RED = true;
    private static final boolean BLACK = false;

    private Node root;
    private final ReadWriteLock lock;

    public ThreadSafeSortedTree() {
        this.root = null;
        this.lock = new ReentrantReadWriteLock();
    }

    /**
     * Node structure for Red-Black Tree
     */
    private static class Node {
        byte[] key;
        byte[] value;
        Node left;
        Node right;
        Node parent;
        boolean color;

        Node(byte[] key, byte[] value, boolean color, Node parent) {
            this.key = key;
            this.value = value;
            this.color = color;
            this.parent = parent;
            this.left = null;
            this.right = null;
        }
    }

    /**
     * Retrieves the value associated with the given key.
     *
     * @param key the key to search for
     * @return the value associated with the key, or null if not found
     */
    public byte[] get(byte[] key) {
        if (key == null) {
            throw new IllegalArgumentException("Key cannot be null");
        }

        lock.readLock().lock();
        try {
            Node node = findNode(root, key);
            return node != null ? copyArray(node.value) : null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Inserts or updates a key-value pair in the tree.
     *
     * @param key the key to insert or update
     * @param value the value to associate with the key
     */
    public void put(byte[] key, byte[] value) {
        if (key == null) {
            throw new IllegalArgumentException("Key cannot be null");
        }
        if (value == null) {
            throw new IllegalArgumentException("Value cannot be null");
        }

        lock.writeLock().lock();
        try {
            root = insert(root, key, value, null);
            root.color = BLACK;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Finds a node with the given key using binary search.
     */
    private Node findNode(Node node, byte[] key) {
        while (node != null) {
            int cmp = compare(key, node.key);
            if (cmp < 0) {
                node = node.left;
            } else if (cmp > 0) {
                node = node.right;
            } else {
                return node;
            }
        }
        return null;
    }

    /**
     * Inserts a new key-value pair or updates existing one.
     * Maintains Red-Black Tree properties through rotations and recoloring.
     */
    private Node insert(Node node, byte[] key, byte[] value, Node parent) {
        if (node == null) {
            return new Node(copyArray(key), copyArray(value), RED, parent);
        }

        int cmp = compare(key, node.key);

        if (cmp < 0) {
            node.left = insert(node.left, key, value, node);
        } else if (cmp > 0) {
            node.right = insert(node.right, key, value, node);
        } else {
            // Key exists, update value
            node.value = copyArray(value);
            return node;
        }

        // Fix Red-Black Tree violations
        return fixViolations(node);
    }

    /**
     * Fixes Red-Black Tree property violations after insertion.
     */
    private Node fixViolations(Node node) {
        // Case 1: Right child is red, left child is black -> rotate left
        if (isRed(node.right) && !isRed(node.left)) {
            node = rotateLeft(node);
        }

        // Case 2: Left child and left-left grandchild are both red -> rotate right
        if (isRed(node.left) && isRed(node.left.left)) {
            node = rotateRight(node);
        }

        // Case 3: Both children are red -> flip colors
        if (isRed(node.left) && isRed(node.right)) {
            flipColors(node);
        }

        return node;
    }

    /**
     * Left rotation to maintain Red-Black Tree balance.
     */
    private Node rotateLeft(Node node) {
        Node x = node.right;
        node.right = x.left;
        if (x.left != null) {
            x.left.parent = node;
        }
        x.left = node;
        x.color = node.color;
        node.color = RED;
        x.parent = node.parent;
        node.parent = x;
        return x;
    }

    /**
     * Right rotation to maintain Red-Black Tree balance.
     */
    private Node rotateRight(Node node) {
        Node x = node.left;
        node.left = x.right;
        if (x.right != null) {
            x.right.parent = node;
        }
        x.right = node;
        x.color = node.color;
        node.color = RED;
        x.parent = node.parent;
        node.parent = x;
        return x;
    }

    /**
     * Flips colors of node and its children.
     */
    private void flipColors(Node node) {
        node.color = !node.color;
        node.left.color = !node.left.color;
        node.right.color = !node.right.color;
    }

    /**
     * Checks if a node is red.
     */
    private boolean isRed(Node node) {
        return node != null && node.color == RED;
    }

    /**
     * Lexicographic comparison of byte arrays.
     * Returns negative if arr1 < arr2, positive if arr1 > arr2, zero if equal.
     */
    private int compare(byte[] arr1, byte[] arr2) {
        int minLen = Math.min(arr1.length, arr2.length);

        for (int i = 0; i < minLen; i++) {
            int cmp = Byte.toUnsignedInt(arr1[i]) - Byte.toUnsignedInt(arr2[i]);
            if (cmp != 0) {
                return cmp;
            }
        }

        return arr1.length - arr2.length;
    }

    /**
     * Creates a defensive copy of a byte array.
     */
    private byte[] copyArray(byte[] arr) {
        return Arrays.copyOf(arr, arr.length);
    }
}