package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import com.example.smart_learning.config.WorkerPools;
import com.example.smart_learning.search.config.SearchProperties;
import com.example.smart_learning.search.document.DemoPageDocument;
import com.example.smart_learning.search.dto.SeedResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 深分页实验数据生成器：1000 万条模拟数据，多线程 bulk 写入。
 * 写入期间关闭 refresh、副本为 0，写完再恢复，避免每批都刷新造成写入放大。
 */
//Java 版 1000 万条造数（多线程 bulk）
@Service
public class DemoSeedService {

    private static final Logger log = LoggerFactory.getLogger(DemoSeedService.class);
    private static final int MAX_COUNT = 20_000_000;
    private static final String[] CATEGORIES = {"英语", "数学", "政治", "专业课", "综合"};

    private final ElasticsearchClient client;
    private final SearchProperties props;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public DemoSeedService(ElasticsearchClient client, SearchProperties props) {
        this.client = client;
        this.props = props;
    }

    public SeedResult seed(int count, int threads, int batchSize) throws Exception {
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("已有造数任务正在执行");
        }
        int safeCount = Math.min(Math.max(count, 1), MAX_COUNT);
        int safeThreads = Math.min(Math.max(threads, 1), 8);
        int safeBatch = Math.min(Math.max(batchSize, 500), 10_000);
        String index = props.getDemoIndex();
        long start = System.currentTimeMillis();
        AtomicLong written = new AtomicLong();
        ExecutorService pool = WorkerPools.bounded("search-seed-", safeThreads, safeThreads);

        try {
            recreateIndex(index);
            int segment = safeCount / safeThreads;
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < safeThreads; t++) {
                long from = (long) t * segment + 1;
                long to = (t == safeThreads - 1) ? safeCount : (long) (t + 1) * segment;
                futures.add(pool.submit(() -> {
                    writeRange(index, from, to, safeBatch, written);
                    return null;
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }

            client.indices().putSettings(s -> s.index(index)
                    .settings(st -> st.refreshInterval(t -> t.time("1s"))));
            client.indices().refresh(r -> r.index(index));
            long indexed = client.count(c -> c.index(index)).count();
            return new SeedResult(index, safeCount, indexed, System.currentTimeMillis() - start);
        } finally {
            pool.shutdown();
            pool.awaitTermination(10, TimeUnit.SECONDS);
            running.set(false);
        }
    }

    /**
     * 用于演示前快速重建索引：只建 mapping，不造数。
     */
    public void recreateIndex(String index) throws Exception {
        if (client.indices().exists(e -> e.index(index)).value()) {
            client.indices().delete(d -> d.index(index));
        }
        try (Reader reader = new InputStreamReader(
                new ClassPathResource("search/demo-index.json").getInputStream(), StandardCharsets.UTF_8)) {
            client.indices().create(c -> c.index(index).withJson(reader));
        }
        client.indices().putSettings(s -> s.index(index)
                .settings(st -> st.refreshInterval(t -> t.time("-1"))));
        log.info("demo index {} recreated", index);
    }

    private void writeRange(String index, long from, long to, int batchSize, AtomicLong written) {
        long current = from;
        long nextLog = 1_000_000;
        while (current <= to) {
            long end = Math.min(current + batchSize - 1, to);
            BulkRequest.Builder bulk = new BulkRequest.Builder();
            for (long id = current; id <= end; id++) {
                DemoPageDocument doc = buildDocument(id);
                long docId = id;
                bulk.operations(op -> op.index(i -> i.index(index)
                        .id(String.valueOf(docId))
                        .document(doc)));
            }
            try {
                BulkResponse response = client.bulk(bulk.build());
                if (response.errors()) {
                    long failed = response.items().stream().filter(item -> item.error() != null).count();
                    log.warn("demo bulk has {} failed items in range {}-{}", failed, current, end);
                }
            } catch (Exception ex) {
                throw new IllegalStateException("bulk 写入失败，区间 " + current + "-" + end, ex);
            }
            long done = written.addAndGet(end - current + 1);
            if (done >= nextLog) {
                log.info("demo seed progress: {} / ~{}", done, MAX_COUNT);
                nextLog += 1_000_000;
            }
            current = end + 1;
        }
    }

    private DemoPageDocument buildDocument(long id) {
        DemoPageDocument doc = new DemoPageDocument();
        doc.setId(id);
        doc.setTitle("考研" + CATEGORIES[(int) (id % CATEGORIES.length)] + "高频考点 第" + id + "讲");
        doc.setContent("第" + id + "条模拟数据：本讲覆盖考研英语阅读理解、数学公式推导、政治时政热点与专业课核心概念，"
                + "用于验证 Elasticsearch 千万级数据下的深分页性能。");
        doc.setCategory(CATEGORIES[(int) (id % CATEGORIES.length)]);
        return doc;
    }
}
