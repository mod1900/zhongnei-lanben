package com.zhongnei.lanben;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Run in a fresh JVM to measure class initialization without a warmed class cache. */
public final class CorePerformanceBenchmark {
    public static void main(String[] args) {
        long started = System.nanoTime();
        int total = QuestionBank.size();
        long initialized = System.nanoTime();

        Set<String> ids = new LinkedHashSet<>();
        for (int id = 1; id <= total; id += 7) {
            ids.add(String.valueOf(id));
        }
        int checksum = 0;
        long selectionStarted = System.nanoTime();
        for (int round = 0; round < 500; round++) {
            List<Question> selected = QuestionBank.collectByIds(ids);
            checksum += selected.size();
        }
        long selectionFinished = System.nanoTime();

        int categoryChecksum = 0;
        long lookupStarted = System.nanoTime();
        for (int round = 0; round < 10000; round++) {
            for (String chapter : QuestionBank.CHAPTERS) {
                categoryChecksum += QuestionBank.chapterCount(chapter);
            }
            for (String[] section : QuestionBank.SECTIONS) {
                for (int i = 1; i < section.length; i++) {
                    categoryChecksum += QuestionBank.diseaseCount(section[i]);
                }
            }
        }
        long lookupFinished = System.nanoTime();

        if (total != 1671 || checksum == 0 || categoryChecksum == 0) {
            throw new AssertionError("Benchmark work was optimized away or data is invalid");
        }
        System.out.printf("init_ms=%.3f selection_us=%.1f lookup_ns=%.1f checksum=%d%n",
                (initialized - started) / 1_000_000.0,
                (selectionFinished - selectionStarted) / 500_000.0,
                (lookupFinished - lookupStarted) / 10_000.0,
                checksum + categoryChecksum);
    }
}
