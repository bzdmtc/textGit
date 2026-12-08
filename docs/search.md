# 全文搜索与深分页

## 1. 能力清单

| 能力 | 状态 | 实现 |
|---|---|---|
| 课程/院校全文搜索 | 已完成 | Elasticsearch 9.5.7 + IK 中文分词 + BM25 |
| 搜索联想 | 已完成 | `match_phrase_prefix`，标题 + 拼音字段 |
| 关键词高亮 | 已完成 | `highlight` 返回 `<em class="hl">`，后端 Jsoup 白名单清洗 |
| 错别字搜索 | 已完成 | 拼音字段同音匹配 + “您是不是想找”纠正提示 |
| 深分页（1000 万 / 410 万后 10 条） | 已完成 | `range` / PIT `search_after` / `from+size` 对比 |
| 业务库 → ES 双写 | 已完成 | 事务提交后 Kafka `search-sync`，消费者幂等 upsert |
| 语义搜索 | 已完成 | 本机 bge-m3 ONNX（CPU）+ ES kNN，失败降级 BM25 |

## 2. 代码结构

```
com.example.smart_learning.search
├── config/       SearchProperties、SearchConfig
├── document/     CourseDocument、UniversityDocument、DemoPageDocument
├── dto/          SearchResultDto、SearchItemDto、SuggestItemDto、DeepPageResult …
├── service/      SearchService、SuggestService、SearchIndexService、DemoSeedService、DeepPageService
├── sync/         SearchSyncEvent、Publisher、KafkaBridge、Consumer
└── controller/   PublicSearchController、SearchAdminController
```

## 3. 环境

- Elasticsearch **9.5.7**（WSL Ubuntu 解包 deb 运行，见 `scripts/run-es-wsl.sh`）
- 插件：`analysis-ik 9.5.7`、`analysis-pinyin 9.5.7`（`docker/elasticsearch/plugins/`）
- ES 内存：4GB heap；数据在 WSL 文件系统
- 后端：`spring.elasticsearch.uris=http://localhost:9200`

Docker 镜像下载过慢时的备选方案（当前采用）：

```bash
wsl -d Ubuntu -e bash /mnt/c/Users/qingq/Desktop/smart_learing/scripts/run-es-wsl.sh
```

Docker Compose 方案保留在 `docker-compose.yml` 与 `docker/elasticsearch/Dockerfile`，
网络条件允许时可直接 `docker compose up -d elasticsearch`。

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
GET /api/v1/public/search/demo/deep-page?afterId=4100000&size=10&mode=range|search_after|from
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

## 6. 双写链路

```
后台保存/上下架/删除课程或院校
  └─ 业务事务提交（@Transactional）
       └─ @TransactionalEventListener(AFTER_COMMIT)
            └─ 专用线程池发送 Kafka topic search-sync（key=course:12）
                 └─ SearchSyncConsumer 幂等 upsert/delete ES（_id=course:12）
```

- 发送失败不影响主业务，日志告警，由全量重建兜底；
- 项目全局 `spring.kafka.listener.auto-startup=false`，搜索消费者使用
  `@KafkaListener(autoStartup = "true")` 单独开启；
- 删除课程/院校发 `DELETE`；上下架发 `UPSERT`，查询侧靠状态过滤；
- 全量初始化：应用启动时若索引为空，自动从主库导入。

## 7. 深分页实验

造数（1000 万条，约 1GB 索引）：

```bash
wsl -d Ubuntu -e python3 /mnt/c/Users/qingq/Desktop/smart_learing/scripts/seed-demo-es.py \
  --count 10000000 --threads 4 --batch 5000
```

取第 410 万条之后的 10 条：

```bash
curl "http://localhost:8080/api/v1/public/search/demo/deep-page?afterId=4100000&size=10&mode=range"
```

三种模式对比：

| mode | 原理 | 结果 |
|---|---|---|
| `range` | `id > 4100000` + 按 id 升序取 10 条 | 毫秒级，等价“按主键定位第 N 条之后” |
| `search_after` | 游标翻页，排序值作下一页游标 | 每页开销恒定，不能随机跳页 |
| `from` | `from=4100000&size=10` | 默认 `max_result_window=10000` 直接报错；调大后协调节点归并成本极高 |

> 注意：`range` 方案要求排序键连续、可比较；产品若需要“跳页”必须限制页深或改游标。

## 8. 语义搜索

当前网络无法从 GitHub 下载 Ollama 安装包，改用 **ModelScope 的 bge-m3 ONNX 模型 + ONNX Runtime**
在 Windows 本机提供与 Ollama 相同协议的 embedding 服务（`POST /api/embed`）。

- 服务脚本：`scripts/embedding-server.py`，端口 `11434`
- 模型目录：`D:\smart-learning-embed\models\bge-m3`（`model.onnx` + `model.onnx_data`）
- 虚拟环境：`D:\smart-learning-embed\venv`（onnxruntime、tokenizers、numpy）
- 启动：`scripts/start-embedding.bat`
- 输出：1024 维、L2 归一化，与索引 `embedding` 字段一致

工作方式：

1. 全量重建/增量双写时，课程用 `title + subtitle + description`、院校用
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
# 1) Elasticsearch（WSL，首次会下载约 800MB deb）
wsl -d Ubuntu -e bash /mnt/c/Users/qingq/Desktop/smart_learing/scripts/run-es-wsl.sh

# 2) bge-m3 embedding 服务（Windows，端口 11434）
scripts\start-embedding.bat

# 3) 后端（需 SQL Server、Redis、Kafka 已启动）
java -jar target/smart_learning-0.0.1-SNAPSHOT.jar

# 4) 前端
cd frontend && npm run dev
```

访问 `http://localhost:5173/search`。

## 10. 验收结果（2026-12-07）

| 用例 | 结果 |
|---|---|
| BM25 搜“考研英语” | 4 条，首条“考研英语一基础精讲”，标题高亮 |
| 联想“考” | 返回 4 条课程标题 |
| 错别字“考研英雨” | 首条“考研英语一基础精讲”，corrected 提示正确 |
| 院校错别字“北京大鞋” | 首条“北京大学”，corrected 提示正确 |
| 语义“适合零基础数学的课” | 首条“考研数学一强化班”，156ms |
| 院校语义“工科强校” | 清华大学、浙江大学、上海交通大学 |
| 深分页 range | 返回 id 4100001–4100010，273ms |
| 深分页 search_after | 同样结果，28ms |
| 深分页 from=4100000 | 报 `Result window is too large`，符合预期 |
| 后台改课程标题 | ES `_version` 递增、标题同步，搜索新词命中 |
| 1000 万 demo 数据 | 10,000,000 条，索引约 663MB |

> ES 9 的 `dense_vector` 在 `_source` 中可能不回显（BBQ 量化/合成 source），
> 不影响 kNN 检索；验证以语义搜索结果为准。

## 11. 已知限制

- 公开搜索只覆盖课程、院校；文章/资料/讲师/题目未接入；
- 联想未做 Redis 热词缓存与独立限流，高 QPS 场景需补；
- 语义搜索未完成；
- 1000 万实验数据独立索引，演示完可删除：

```bash
curl -X DELETE http://localhost:9200/sl_demo_page_v1
```
