package com.smartslot.scheduler.parallel;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;

import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs Greedy and Backtracking concurrently on equivalent immutable problem snapshots.
 * Each task owns its mutable search state. Caller must shut down via {@link #shutdown()}.
 */
public final class ParallelAlgorithmComparator implements AutoCloseable {

    private final ExecutorService executor;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public ParallelAlgorithmComparator() {
        this.executor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "smartslot-parallel-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    public record ParallelComparison(
            SchedulingResult greedy,
            SchedulingResult backtracking,
            long greedyTaskMs,
            long backtrackingTaskMs,
            long wallClockMs,
            boolean greedyFailed,
            boolean backtrackingFailed,
            String greedyError,
            String backtrackingError) {
    }

    public ParallelComparison compare(
            SchedulingProblem problem,
            SchedulingConfiguration configuration) {
        Objects.requireNonNull(problem, "problem");
        if (closed.get()) {
            throw new IllegalStateException("ParallelAlgorithmComparator is shut down.");
        }
        SchedulingConfiguration cfg = configuration == null
                ? SchedulingConfiguration.defaults()
                : configuration;
        CancellationToken shared = cfg.cancellationToken();
        SchedulingConfiguration greedyCfg = new SchedulingConfiguration(
                cfg.greedyTimeoutMs(),
                cfg.backtrackingTimeoutMs(),
                shared,
                cfg.qualityWeights(),
                cfg.mrvOrdering(),
                cfg.qualityAwareCandidateOrdering());
        SchedulingConfiguration btCfg = new SchedulingConfiguration(
                cfg.greedyTimeoutMs(),
                cfg.backtrackingTimeoutMs(),
                shared,
                cfg.qualityWeights(),
                cfg.mrvOrdering(),
                cfg.qualityAwareCandidateOrdering());

        long wallStart = System.nanoTime();
        Future<TimedResult> greedyFuture = executor.submit(() -> runGreedy(problem, greedyCfg));
        Future<TimedResult> btFuture = executor.submit(() -> runBacktracking(problem, btCfg));

        TimedResult greedy = await(greedyFuture, shared);
        TimedResult backtracking = await(btFuture, shared);
        long wallMs = (System.nanoTime() - wallStart) / 1_000_000L;

        return new ParallelComparison(
                greedy.result(),
                backtracking.result(),
                greedy.taskMs(),
                backtracking.taskMs(),
                wallMs,
                greedy.failed(),
                backtracking.failed(),
                greedy.error(),
                backtracking.error());
    }

    private static TimedResult runGreedy(SchedulingProblem problem, SchedulingConfiguration cfg) {
        long start = System.nanoTime();
        try {
            return TimedResult.ok(new GreedyScheduler().solve(problem, cfg), elapsed(start));
        } catch (RuntimeException ex) {
            return TimedResult.fail(ex, elapsed(start));
        }
    }

    private static TimedResult runBacktracking(SchedulingProblem problem, SchedulingConfiguration cfg) {
        long start = System.nanoTime();
        try {
            return TimedResult.ok(new BacktrackingScheduler().solve(problem, cfg), elapsed(start));
        } catch (RuntimeException ex) {
            return TimedResult.fail(ex, elapsed(start));
        }
    }

    private static TimedResult await(Future<TimedResult> future, CancellationToken token) {
        try {
            while (!future.isDone()) {
                if (token != null && token.isCancelled()) {
                    future.cancel(true);
                }
                try {
                    return future.get(50, TimeUnit.MILLISECONDS);
                } catch (java.util.concurrent.TimeoutException ignored) {
                    // poll
                }
            }
            return future.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return TimedResult.fail(ex, 0L);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            return TimedResult.fail(cause, 0L);
        } catch (java.util.concurrent.CancellationException ex) {
            return TimedResult.fail(ex, 0L);
        }
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1_000_000L;
    }

    public void shutdown() {
        if (closed.compareAndSet(false, true)) {
            executor.shutdownNow();
            try {
                executor.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void close() {
        shutdown();
    }

    private record TimedResult(
            SchedulingResult result,
            long taskMs,
            boolean failed,
            String error) {

        static TimedResult ok(SchedulingResult result, long ms) {
            return new TimedResult(result, ms, false, null);
        }

        static TimedResult fail(Throwable ex, long ms) {
            String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            return new TimedResult(null, ms, true, msg);
        }
    }
}
