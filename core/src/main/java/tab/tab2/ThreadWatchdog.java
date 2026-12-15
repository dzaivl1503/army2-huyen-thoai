package tab.tab2;

/**
 * Watchdog chan doan treo client: neu vong lap game khong cap nhat lastBeat
 * qua limitMs thi in stack cua tat ca thread ra console (chi 1 lan moi dot treo).
 */
public final class ThreadWatchdog implements Runnable {
    private final long limitMs;
    private boolean reported = false;
    private int ticks = 0;

    private ThreadWatchdog(long limitMs) {
        this.limitMs = limitMs;
    }

    public static void start(long limitMs) {
        try {
            Thread t = new Thread(new ThreadWatchdog(limitMs), "watchdog");
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
            System.out.println("[wd] watchdog start, limit=" + limitMs + "ms");
        } catch (Throwable throwable) {
            System.out.println("[wd] start loi: " + throwable);
        }
    }

    public void run() {
        while (true) {
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException interruptedException) {
                return;
            }
            long last = GameCanvas.var_long_lastBeat;
            if (last <= 0L) {
                continue;
            }
            long delta = System.currentTimeMillis() - last;
            ++this.ticks;
            if (this.ticks % 30 == 0) {
                System.out.println("[wd] hb tick=" + this.ticks + "s frameDelta=" + delta + "ms");
            }
            if (delta > this.limitMs) {
                if (!this.reported) {
                    this.reported = true;
                    System.out.println("[wd] KHONG CO FRAME " + delta + "ms -> DUMP THREADS");
                    ThreadWatchdog.dumpStacks();
                }
            } else {
                this.reported = false;
            }
        }
    }

    private static void dumpStacks() {
        try {
            java.util.Map map = Thread.getAllStackTraces();
            java.util.Iterator iterator = map.keySet().iterator();
            while (iterator.hasNext()) {
                Thread thread = (Thread)iterator.next();
                StackTraceElement[] elements = (StackTraceElement[])map.get(thread);
                System.out.println("[wd] --- thread " + thread.getName() + " ---");
                for (int i = 0; i < elements.length; ++i) {
                    System.out.println("[wd]    at " + elements[i]);
                }
            }
        } catch (Throwable throwable) {
            System.out.println("[wd] dump loi: " + throwable);
        }
    }
}
