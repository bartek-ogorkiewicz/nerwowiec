package cp2026.nerwowiec;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.locks.ReentrantLock;

/** All state of a single game, shared between the player threads. */
public class Game {
    // Per-player, touched only by that player's thread -> no locking needed.
    final List<Iterator<Integer>> reserveStacks;
    final List<List<Integer>> hands;

    // Shared by everyone: the only contended state.
    final AtomicIntegerArray topCards;  // atomic so a lock-free read sees the latest write
    final ReentrantLock[] locks;        // one per stack: check-then-place atomic, stacks independent

    final CountDownLatch start = new CountDownLatch(1); // simultaneous start for all players
    final CountDownLatch done;                          // hits 0 when the penultimate player finishes
    final long startNanos;
    volatile boolean over = false;                      // backstop if a bot swallows its interrupt

    Game(int numPlayers, List<Iterator<Integer>> stacks) {
        reserveStacks = stacks;
        hands = new ArrayList<>();
        topCards = new AtomicIntegerArray(numPlayers);
        locks = new ReentrantLock[numPlayers];

        // Deal: first four cards to the hand, the fifth starts the discard stack.
        for (int i = 0; i < numPlayers; i++) {
            Iterator<Integer> deck = stacks.get(i);
            List<Integer> hand = new ArrayList<>();
            for (int k = 0; k < GameRules.HAND_SIZE; k++) {
                hand.add(deck.next());
            }
            hands.add(hand);
            topCards.set(i, deck.next());
            locks[i] = new ReentrantLock();
        }

        done = new CountDownLatch(numPlayers - 1);
        startNanos = Clock.nanoTime();
    }
}
