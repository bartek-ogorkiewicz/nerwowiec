package cp2026.nerwowiec;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class PlayerWorker implements Runnable {
    final Game game;
    final int id;
    final Player player;
    final List<RecordedMove> moves = new ArrayList<>();

    PlayerWorker(Game game, int id, Player player) {
        this.game = game;
        this.id = id;
        this.player = player;
    }

    @Override
    public void run() {
        try {
            game.start.await();
            while (!game.over && !Thread.currentThread().isInterrupted()) {
                // Bot gets copies; it may mutate them, the engine re-reads the real state anyway.
                int n = game.topCards.length();
                int[] topCopy = new int[n];
                for (int s = 0; s < n; s++) {
                    topCopy[s] = game.topCards.get(s);
                }

                List<Integer> hand = game.hands.get(id);
                int[] handCopy = new int[hand.size()];
                for (int h = 0; h < hand.size(); h++) {
                    handCopy[h] = hand.get(h);
                }

                Player.Move move = player.chooseMove(handCopy, topCopy);
                switch (move) {
                    case null -> { }    // a cheating bot may return null
                    case Player.Move.PlayCard play -> tryPlay(play);
                    case Player.Move.Wait ignored -> { }
                }

                if (hand.isEmpty()) {
                    game.done.countDown();
                    break;
                }
            }
        } catch (InterruptedException e) {
            // game over: engine interrupted us, just exit
        }
    }

    private void tryPlay(Player.Move.PlayCard play) {
        List<Integer> hand = game.hands.get(id);
        if (play.cardIndex() < 0 || play.cardIndex() >= hand.size()) return;
        if (play.stackIndex() < 0 || play.stackIndex() >= game.topCards.length()) return;

        int s = play.stackIndex();
        int card = hand.get(play.cardIndex());
        final long moveTime;

        // Check top + place must be atomic per stack (else a check-then-act race).
        // Timestamp taken under the lock so times match the real order on this stack.
        game.locks[s].lock();
        try {
            int top = game.topCards.get(s);
            if (!GameRules.isInSequence(card, top)) {
                return;
            }
            game.topCards.set(s, card);
            moveTime = Clock.nanoTime() - game.startNanos;
        } finally {
            game.locks[s].unlock();
        }

        hand.remove(play.cardIndex());
        Iterator<Integer> deck = game.reserveStacks.get(id);
        if (deck.hasNext()) {
            hand.add(deck.next());
        }
        moves.add(new RecordedMove(moveTime, id, s, card));
    }
}
