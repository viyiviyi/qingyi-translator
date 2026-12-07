package com.dsh.translator.engine;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 用一个固定大小线程池按提交顺序执行翻译：
 * 调用方先提交当前选中的引擎，其余按显示顺序提交，于是并发数不足时自然排队。
 */
public class TranslationRunner {
    public interface Listener {
        void onStart(String engineId);

        void onResult(String engineId, String text);

        void onError(String engineId, String message);
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicInteger generation = new AtomicInteger();
    private ExecutorService pool;

    /** 开始新一轮，取消上一轮尚未回调的结果。 */
    public int begin(int concurrency) {
        cancel();
        int gen = generation.incrementAndGet();
        pool = Executors.newFixedThreadPool(Math.max(1, concurrency));
        return gen;
    }

    public void cancel() {
        generation.incrementAndGet();
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    public void submit(final int gen, final Engine engine, final String text, final String target,
                       final Listener listener, final Runnable finished) {
        final ExecutorService executor = pool;
        if (executor == null) return;
        try {
            executor.execute(() -> {
                if (gen != generation.get()) return;
                main.post(() -> {
                    if (gen == generation.get()) listener.onStart(engine.id);
                });
                try {
                    Engine.Result result = engine.translate(text, target);
                    if (gen != generation.get()) return;
                    main.post(() -> {
                        if (gen == generation.get()) listener.onResult(engine.id, result.text);
                    });
                } catch (Exception e) {
                    if (gen != generation.get()) return;
                    String message = e.getMessage();
                    if (message == null || message.trim().isEmpty()) {
                        message = e.getClass().getSimpleName();
                    }
                    final String finalMessage = message;
                    main.post(() -> {
                        if (gen == generation.get()) listener.onError(engine.id, finalMessage);
                    });
                } finally {
                    main.post(() -> {
                        if (gen == generation.get()) finished.run();
                    });
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }
}
