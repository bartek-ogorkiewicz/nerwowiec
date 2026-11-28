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
        try {
            for (int i = 0; i < players.size(); i++) {
                Thread t = new Thread(new PlayerWorker(game, i, players.get(i)));
                threads.add(t);
                t.start();
            }
            game.start.countDown();
            game.done.await(timeout.toNanos(), TimeUnit.NANOSECONDS);
        } finally {
            for (Thread t : threads) t.interrupt();
            for (Thread t : threads) t.join();
        }
        return game.collectTranscript();
    }
}
