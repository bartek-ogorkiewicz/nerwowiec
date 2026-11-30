package cp2026.nerwowiec;

import java.time.Duration;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/**
 * Concurrent engine for a single game of Nerwowiec.
 *
 * The engine is stateless: every call to {@link #playGame} builds its own {@link Game},
 * so the same engine instance can run many games at once without them interfering.
 * Each player runs on its own thread (a {@link PlayerWorker}). The calling thread only
 * sets the game up, waits for it to finish, and then tears it down.
 */
public class ParallelEngine implements Engine {
    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout) throws InterruptedException {
        Game game = new Game(players.size(), stacks);
        List<Thread> threads = new ArrayList<>();
        List<PlayerWorker> workers = new ArrayList<>();
        try {
            // Start one thread per player. They all block on game.start until released below,
            // so a player's position in the list gives it no head start.
            for (int i = 0; i < players.size(); i++) {
                PlayerWorker w = new PlayerWorker(game, i, players.get(i));
                workers.add(w);
                Thread t = new Thread(w);
                threads.add(t);
                t.start();
            }
            game.start.countDown();     // release all players at once
            // Wait until the penultimate player empties its hand (game.done) or time runs out.
            game.done.await(timeout.toNanos(), TimeUnit.NANOSECONDS);
        } finally {
            game.over = true;
            for (Thread t : threads) t.interrupt();
            for (Thread t : threads) t.join();
        }

        List<RecordedMove> transcript = new ArrayList<>();
        for (PlayerWorker w : workers) {
            transcript.addAll(w.moves);
        }

        transcript.sort(Comparator.comparingLong(RecordedMove::nanos));
        return transcript;
    }
}
