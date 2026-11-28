package cp2026.nerwowiec;

import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

public class ParallelEngine implements Engine {
    @Override
    public List<RecordedMove> playGame(List<Player> players, List<Iterator<Integer>> stacks, Duration timeout) throws InterruptedException {
        Game game = new Game(players.size(), stacks);
        List<Thread> threads = new ArrayList<>();
        List<PlayerWorker> workers = new ArrayList<>();
        try {
            for (int i = 0; i < players.size(); i++) {
                PlayerWorker w = new PlayerWorker(game, i, players.get(i));
                workers.add(w);
                Thread t = new Thread(w);
                threads.add(t);
                t.start();
            }
            game.start.countDown();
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
        return transcript;
    }
}
