# 全文搜索与深分页

## 1. 能力清单

| 能力 | 状态 | 实现 |
|---|---|---|
| 课程/院校全文搜索 | 已完成 | Elasticsearch 9.5.7 + IK 中文分词 + BM25 |
| 搜索联想 | 已完成 | `match_phrase_prefix`，标题 + 拼音字段 |
| 关键词高亮 | 已完成 | `highlight` 返回 `<em class="hl">`，后端 Jsoup 白名单清洗 |
| 错别字搜索 | 已完成 | 拼音字段同音匹配 + “您是不是想找”纠正提示 |
| 深分页（1000 万 / 410 万后 10 条） | 已完成 | `search_after` 游标翻页 |
| 业务库 → ES 同步 | 已完成 | Canal 订阅 MySQL binlog（ROW）→ Kafka `search-sync` → 消费者按主键幂等 upsert |
| 语义搜索 | 已完成 | 本机 bge-m3 ONNX（CPU）+ ES kNN，失败降级 BM25 |

## 2. 代码结构

```
com.example.smart_learning.search
├── config/       SearchProperties、SearchConfig
├── document/     CourseDocument、UniversityDocument、DemoPageDocument
├── dto/          SearchResultDto、SearchItemDto、SuggestItemDto、DeepPageResult …
├── service/      SearchService、SuggestService、SearchIndexService、DemoSeedService、DeepPageService
├── sync/         SearchSyncConsumer（消费 Canal binlog 消息，按主键重建/删除 ES 文档）
└── controller/   PublicSearchController、SearchAdminController
```

## 3. 环境

- Elasticsearch **9.5.7**（Docker，`docker compose up -d elasticsearch`）
- 插件：`analysis-ik 9.5.7`、`analysis-pinyin 9.5.7`，已烘焙进自定义镜像（`docker/elasticsearch/Dockerfile`）
- ES 内存：容器 `-Xms2g -Xmx2g`；数据在 Docker 卷 `esdata`
- 后端：`spring.elasticsearch.uris=http://localhost:9200`
- 启动顺序：`docker compose ps` 看到 ES 为 `healthy` 后再启动后端；索引为空时后端启动会自动从主库全量重建

ES 统一通过 Docker 提供。若目标机器无法访问 Docker Hub，可在有网络的机器上离线导出/导入镜像：

```bash
docker save smart_learing-elasticsearch:latest -o es-image.tar
docker load -i es-image.tar
```

## 4. 索引设计

| 索引 | 别名 | 说明 |
|---|---|---|
| `sl_course_v1` | `sl_course` | 课程，含 title/subtitle/description、拼音、completion |
| `sl_university_v1` | `sl_university` | 院校，含 name/introduction、拼音、completion |
| `sl_demo_page_v1` | — | 1000 万深分页实验数据，独立可删 |

mapping 文件：`src/main/resources/search/*.json`。

要点：

- 课程/院校索引**全状态**数据，查询时强制过滤 `status=PUBLISHED` / `status=ACTIVE`；
- `title.pinyin` / `name.pinyin` 使用拼音 analyzer，同音错字可命中；
- `titleSuggest` / `nameSuggest` 为 completion 字段（当前联想用 phrase_prefix，字段预留给后续切换）；
- `updatedAt` 存 epoch millis，避免时区换算；
- 正文入库前用 Jsoup 转纯文本，防止 HTML 进入高亮结果。

## 5. 接口

公开接口（无需登录）：

```
GET /api/v1/public/search?q=考研英语&type=all|course|university&page=1&size=10
GET /api/v1/public/search/suggest?q=考&type=all&size=8
GET /api/v1/public/search/demo/deep-page?afterId=4100000&size=10&q=考研英语
```

后台接口（需要 course/edit、university/edit 权限）：

```
POST /api/v1/admin/search/course/rebuild
POST /api/v1/admin/search/university/rebuild
POST /api/v1/admin/search/demo/seed?count=10000000&threads=4&batch=5000
```

搜索响应包含 `corrected`：

```json
{
  "total": 4,
  "took": 309,
  "degraded": false,
  "corrected": {
    "original": "考研英雨",
    "corrected": "考研英语一基础精讲",
    "source": "PINYIN"
  },
  "items": [
    {
      "type": "course",
      "id": 2,
      "title": "考研英语一基础精讲",
      "titleHtml": "考研英语一基础精讲",
      "summaryHtml": "…"
    }
  ]
}
```

## 6. 同步链路（Canal → Kafka → 消费者）

```
任意方式改库（后台保存/上下架/删除课程或院校、审计恢复、直接 SQL）
  └─ MySQL binlog（ROW 格式）
       └─ Canal Server 订阅（filter: course / university / university_major）
            └─ 投递 Kafka topic search-sync（flat message JSON）
                 └─ SearchSyncConsumer 解析表名 + 主键
                      └─ SearchIndexService 幂等 upsert/delete ES（_id=course:12）
```

- 业务代码不再手动发布同步事件（原 `SearchSyncPublisher` / `SearchSyncKafkaBridge` / `SearchSyncEvent` 已删除），
  写库即同步，不会漏调；
- 表 → 索引映射：
  - `course`：INSERT/UPDATE → `indexCourse(id)`；DELETE → `deleteCourse(id)`
  - `university`：INSERT/UPDATE → `indexUniversity(id)`；DELETE → `deleteUniversity(id)`
  - `university_major`：增删改 → 取 `university_id` 重建院校文档（`majorCount` 会变化）
- 同一消息内同一主键去重后只重建一次；毒消息只记日志不抛出，由全量重建兜底；
- 项目全局 `spring.kafka.listener.auto-startup=false`，搜索消费者使用
  `@KafkaListener(autoStartup = "true")` 单独开启；
- 全量初始化：应用启动时若索引为空，自动从主库导入；Canal 只负责增量，不重放历史。

### 前置条件与部署

1. **MySQL 开启 binlog**（MySQL 8 默认已开启，需确认）：
   ```sql
   SHOW VARIABLES LIKE 'log_bin';          -- 需为 ON
   SHOW VARIABLES LIKE 'binlog_format';    -- 需为 ROW
   SHOW VARIABLES LIKE 'binlog_row_image'; -- 需为 FULL
   SHOW VARIABLES LIKE 'server_id';        -- 需非 0
   ```
   未开启时在 `my.ini` 的 `[mysqld]` 下加 `server-id=1`、`log-bin=mysql-bin`、`binlog_format=ROW`、
   `binlog_row_image=FULL` 并重启 MySQL。
2. **订阅账号**（`scripts/init-databases.sql` 已包含）：
   ```sql
   CREATE USER IF NOT EXISTS 'canal'@'%' IDENTIFIED BY 'pass4Canal';
   GRANT SELECT, REPLICATION SLAVE, REPLICATION CLIENT ON *.* TO 'canal'@'%';
   ```
3. **启动 Canal**：`docker compose up -d canal`（会同时确保 Kafka 已启动）。
   - 配置：`docker/canal/conf/canal.properties`、`docker/canal/conf/example/instance.properties`
   - Canal 容器通过 `host.docker.internal:3306` 访问宿主机 MySQL；通过 `kafka:29092` 投递到同 compose 网络的 Kafka
   - 订阅位点持久化在 `docker/canal/conf/example/h2.mv.db`（已忽略提交）
   - 后端仍连宿主机 `localhost:9092`；排查 Canal 可看日志：`docker logs smart-learning-canal`

## 7. 深分页实验

造数（1000 万条，约 1GB 索引）。脚本只依赖 Python 标准库，Windows、WSL、Linux 均可运行，前提是 ES 已由 Docker 启动：

```bash
python scripts/seed-demo-es.py --count 10000000 --threads 4 --batch 5000
```

取第 410 万条之后的 10 条（全文检索 + `search_after` 深分页）：

```bash
curl "http://localhost:8080/api/v1/public/search/demo/deep-page?afterId=4100000&size=10&q=%E8%80%83%E7%A0%94%E8%8B%B1%E8%AF%AD"
```

实现说明：

- 仅保留 `search_after` 游标翻页：按 `id` 升序排序，把 `afterId` 作为排序值游标（`searchAfter(FieldValue.of(afterId))`）取其后 `size` 条，每页开销恒定，适合深翻页；
- `q` 非空时先在 `title` / `content` 上做 `multi_match` 全文检索，再按 id 做深翻页；`q` 为空时退化为 `match_all` 的纯游标翻页；
- 前端 `/search/deep-page` 默认带 `q=考研`，可在页面清空做纯 id 游标翻页；
- 限制：`search_after` 不能随机跳页，游标必须来自上一页最后一条（或已知排序值）；若产品需要“跳页”，必须限制页深或改游标。

> 2026-12-14 新增 `q` 全文过滤参数；2026-12-15 移除 `range` / `from+size` 对比模式，接口与页面仅保留 `search_after`。

## 8. 语义搜索

当前网络无法从 GitHub 下载 Ollama 安装包，改用 **ModelScope 的 bge-m3 ONNX 模型 + ONNX Runtime**
在 Windows 本机提供与 Ollama 相同协议的 embedding 服务（`POST /api/embed`）。

- 服务脚本：`scripts/embedding-server.py`，端口 `11434`
- 模型目录：`D:\smart-learning-embed\models\bge-m3`（`model.onnx` + `model.onnx_data`）
- 虚拟环境：`D:\smart-learning-embed\venv`（onnxruntime、tokenizers、numpy）
- 启动：`scripts/start-embedding.bat`
- 输出：1024 维、L2 归一化，与索引 `embedding` 字段一致

工作方式：

1. 全量重建/增量同步时，课程用 `title + subtitle + description`、院校用
   `name + province + city + level + type + introduction` 生成向量写入 `embedding`；
2. 搜索请求带 `semantic=true` 时，先调用 embedding 服务生成查询向量，用 ES kNN 检索；
3. embedding 服务不可用时自动降级 BM25（30 秒熔断，避免每次搜索等超时）；
4. 语义分页限制在 `from + size <= 1000`，更深分页自动降级 BM25。

示例：

```bash
curl "http://localhost:8080/api/v1/public/search?q=适合零基础数学的课&type=course&semantic=true"
```

注意：纯 kNN 会弱化精确关键词，当前语义开关作为独立模式；BM25 仍是默认检索方式。

## 9. 本地启动顺序

```bash
# 1) 中间件（Elasticsearch、Redis、Kafka、Canal，Docker）
docker compose up -d

# 2) bge-m3 embedding 服务（Windows，端口 11434）
scripts\start-embedding.bat

# 3) 后端（需 MySQL 已开启 binlog、Redis、Kafka 已启动）
java -jar target/smart_learning-0.0.1-SNAPSHOT.jar

# 4) 前端
cd frontend && npm run dev
```

访问 `http://localhost:5173/search`。

## 10. 验收结果（2026-12-15 复测深分页）

| 用例 | 结果 |
|---|---|
| BM25 搜“考研英语” | 4 条，首条“考研英语一基础精讲”，标题高亮 |
| 联想“考” | 返回 4 条课程标题 |
| 错别字“考研英雨” | 首条“考研英语一基础精讲”，corrected 提示正确 |
| 院校错别字“北京大鞋” | 首条“北京大学”，corrected 提示正确 |
| 语义“适合零基础数学的课” | 首条“考研数学一强化班”，156ms |
| 院校语义“工科强校” | 清华大学、浙江大学、上海交通大学 |
| 深分页 search_after（q=考研，afterId=4100000） | 返回 id 4100001–4100010，282ms |
| 深分页 search_after（q 为空，afterId=9990000） | 返回 id 9990001–9990005，73ms |
| 后台改课程标题 | ES `_version` 递增、标题同步，搜索新词命中 |
| 1000 万 demo 数据 | 10,000,000 条，索引约 943MB，造数耗时约 220s |

> ES 9 的 `dense_vector` 在 `_source` 中可能不回显（BBQ 量化/合成 source），
> 不影响 kNN 检索；验证以语义搜索结果为准。

## 11. 已知限制

- 公开搜索只覆盖课程、院校；文章/资料/讲师/题目未接入；
- 联想未做 Redis 热词缓存与独立限流，高 QPS 场景需补；
- 语义搜索已实现（bge-m3 embedding + kNN + BM25 降级），但尚未做系统化的召回率/延迟评测；
- 深分页实验目前按 id 排序（不是按相关度排序）；若要对相关度做深分页，需要 PIT + `search_after`；
- 1000 万实验数据独立索引，演示完可删除：

```bash
curl -X DELETE http://localhost:9200/sl_demo_page_v1
```
