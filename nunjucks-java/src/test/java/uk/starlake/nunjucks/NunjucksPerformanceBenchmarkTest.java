package uk.starlake.nunjucks;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import uk.starlake.nunjucks.loader.ClasspathTemplateLoader;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Performance benchmark test suite for the Nunjucks template engine.
 *
 * <p>Measures rendering throughput (ops/s) across three template sizes:
 * <ul>
 *   <li><b>Basic</b> — simple variable substitution</li>
 *   <li><b>Medium</b> — loops, conditionals, and filters</li>
 *   <li><b>Full Page</b> — template inheritance, includes, macros, tables</li>
 * </ul>
 *
 * <p>Each template is benchmarked using 1, 2, and 4 concurrent threads.
 */
public class NunjucksPerformanceBenchmarkTest {

    private static final int WARMUP_SECONDS = 2;
    private static final int MEASURE_SECONDS = 5;

    private static NunjucksEngine engine;

    private static Map<String, Object> basicModel;
    private static Map<String, Object> mediumModel;
    private static Map<String, Object> fullPageModel;

    @BeforeAll
    static void setUp() {
        engine = NunjucksEngine.builder()
                .templateLoader(new ClasspathTemplateLoader("/templates/"))
                .autoescape(true)
                .cacheTemplates(true)
                .build();

        // Pre-parse all templates into the cache
        engine.getTemplate("bench_basic.njk");
        engine.getTemplate("bench_medium.njk");
        engine.getTemplate("bench_full_page.njk");

        basicModel = buildBasicModel();
        mediumModel = buildMediumModel();
        fullPageModel = buildFullPageModel();
    }

    // ---- Benchmark tests ----

    @Test
    void benchmarkAll() throws Exception {
        int[] threadCounts = {1, 2, 4};
        String[] templates = {"bench_basic.njk", "bench_medium.njk", "bench_full_page.njk"};
        String[] labels = {"Basic", "Medium", "Full Page"};
        Map<String, Object>[] models = new Map[]{basicModel, mediumModel, fullPageModel};

        // Verify templates render without error first
        for (int i = 0; i < templates.length; i++) {
            String result = engine.render(templates[i], models[i]);
            assert result != null && !result.isEmpty() : templates[i] + " produced empty output";
        }

        System.out.println();
        System.out.println("==========================================================================");
        System.out.println("  Nunjucks-Java Performance Benchmark");
        System.out.println("  Warmup: " + WARMUP_SECONDS + "s | Measurement: " + MEASURE_SECONDS + "s per scenario");
        System.out.println("  JVM: " + System.getProperty("java.version")
                + " (" + System.getProperty("java.vm.name") + ")");
        System.out.println("  Available processors: " + Runtime.getRuntime().availableProcessors());
        System.out.println("==========================================================================");
        System.out.println();
        System.out.printf("  %-14s %8s %14s %14s%n", "Template", "Threads", "Ops/s", "Avg Latency");
        System.out.println("  " + String.join("", Collections.nCopies(56, "-")));

        for (int i = 0; i < templates.length; i++) {
            for (int threads : threadCounts) {
                BenchmarkResult result = runBenchmark(templates[i], models[i], threads);
                System.out.printf("  %-14s %8d %,14.0f %12.2f µs%n",
                        labels[i], threads, result.opsPerSecond, result.avgLatencyMicros);
            }
            if (i < templates.length - 1) {
                System.out.println();
            }
        }

        System.out.println();
        System.out.println("==========================================================================");
        System.out.println();
    }

    // ---- Benchmark harness ----

    private BenchmarkResult runBenchmark(String templateName, Map<String, Object> model, int threadCount)
            throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        // Warmup phase
        runPhase(executor, templateName, model, threadCount, WARMUP_SECONDS);

        // Measurement phase
        long[] measureResult = runPhase(executor, templateName, model, threadCount, MEASURE_SECONDS);
        long totalOps = measureResult[0];
        long elapsedNanos = measureResult[1];

        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        double elapsedSeconds = elapsedNanos / 1_000_000_000.0;
        double opsPerSecond = totalOps / elapsedSeconds;
        double avgLatencyMicros = (elapsedNanos / 1000.0) / totalOps * threadCount;

        return new BenchmarkResult(opsPerSecond, avgLatencyMicros);
    }

    /**
     * Runs render operations for the given duration and returns {totalOps, elapsedNanos}.
     */
    private long[] runPhase(ExecutorService executor, String templateName, Map<String, Object> model,
                            int threadCount, int durationSeconds) throws Exception {
        AtomicLong totalOps = new AtomicLong(0);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(durationSeconds);

        List<Future<?>> futures = new ArrayList<>();
        long startNanos = System.nanoTime();

        for (int t = 0; t < threadCount; t++) {
            futures.add(executor.submit(() -> {
                long localOps = 0;
                while (System.nanoTime() < deadline) {
                    engine.render(templateName, model);
                    localOps++;
                }
                totalOps.addAndGet(localOps);
            }));
        }

        for (Future<?> f : futures) {
            f.get();
        }

        long elapsedNanos = System.nanoTime() - startNanos;
        return new long[]{totalOps.get(), elapsedNanos};
    }

    // ---- Model builders ----

    private static Map<String, Object> buildBasicModel() {
        return Map.of(
                "name", "World",
                "siteName", "My Awesome Site",
                "date", "2026-02-09"
        );
    }

    private static Map<String, Object> buildMediumModel() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            items.add(Map.of(
                    "name", "Item " + i,
                    "price", String.format("%.2f", 9.99 + i * 2.5),
                    "active", i % 3 != 0,
                    "onSale", i % 5 == 0
            ));
        }
        return Map.of(
                "title", "Product Listing",
                "showIntro", true,
                "user", Map.of("name", "alice", "notifications", 5),
                "items", items,
                "footerText", "Thank you for shopping!"
        );
    }

    private static Map<String, Object> buildFullPageModel() {
        List<Map<String, Object>> navLinks = List.of(
                Map.of("url", "/", "label", "Home"),
                Map.of("url", "/products", "label", "Products"),
                Map.of("url", "/about", "label", "About"),
                Map.of("url", "/contact", "label", "Contact")
        );

        List<Map<String, Object>> breadcrumbs = List.of(
                Map.of("url", "/", "label", "Home"),
                Map.of("url", "/products", "label", "Products"),
                Map.of("url", "/products?cat=electronics", "label", "Electronics")
        );

        List<Map<String, Object>> featuredProducts = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            featuredProducts.add(Map.of(
                    "name", "featured product " + (i + 1),
                    "description", "This is an amazing product that you definitely need. It comes with many features and is built to last for years to come.",
                    "tags", List.of("featured", "new", "popular")
            ));
        }

        List<Map<String, Object>> products = new ArrayList<>();
        String[] categories = {"Electronics", "Books", "Clothing", "Home", "Sports"};
        for (int i = 0; i < 50; i++) {
            products.add(Map.of(
                    "name", "product " + (i + 1),
                    "category", categories[i % categories.length],
                    "price", String.format("%.2f", 19.99 + i * 3.0),
                    "inStock", i % 4 != 0
            ));
        }

        List<Map<String, Object>> footerLinks = List.of(
                Map.of("url", "/privacy", "label", "Privacy"),
                Map.of("url", "/terms", "label", "Terms"),
                Map.of("url", "/sitemap", "label", "Sitemap")
        );

        Map<String, Object> model = new HashMap<>();
        model.put("siteName", "MegaStore");
        model.put("year", "2026");
        model.put("navLinks", navLinks);
        model.put("pageTitle", "Electronics Products");
        model.put("pageDescription", "  Browse our wide selection of electronics  ");
        model.put("breadcrumbs", breadcrumbs);
        model.put("featuredProducts", featuredProducts);
        model.put("products", products);
        model.put("currentPage", 3);
        model.put("totalPages", 10);
        model.put("categories", List.of(categories));
        model.put("lastUpdated", "2026-02-09 14:00");
        model.put("footerLinks", footerLinks);
        return model;
    }

    // ---- Result holder ----

    private static class BenchmarkResult {
        final double opsPerSecond;
        final double avgLatencyMicros;

        BenchmarkResult(double opsPerSecond, double avgLatencyMicros) {
            this.opsPerSecond = opsPerSecond;
            this.avgLatencyMicros = avgLatencyMicros;
        }
    }
}
