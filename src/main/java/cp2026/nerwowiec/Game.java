package cp2026.nerwowiec;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.locks.ReentrantLock;

public class Game {
    final List<Iterator<Integer>> reserveStacks;
    final List<List<Integer>> hands;
    final AtomicIntegerArray topCards;
    final ReentrantLock[] locks;
    final CountDownLatch start = new CountDownLatch(1);
    final CountDownLatch done;
    final long startNanos;
    volatile boolean over = false;

    Game(int numPlayers, List<Iterator<Integer>> stacks) {
        reserveStacks = stacks;
        hands = new ArrayList<>();
        topCards = new AtomicIntegerArray(numPlayers);
        locks = new ReentrantLock[numPlayers];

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
