#!/usr/bin/env python3
"""深分页实验造数脚本：向本地 Elasticsearch 写入 N 条模拟数据。

用法（Windows、WSL 或 Linux 均可）：
  python scripts/seed-demo-es.py --count 10000000 --threads 4 --batch 5000

只依赖 Python 标准库，不占用后端登录态。
"""
import argparse
import json
import threading
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor

INDEX = "sl_demo_page_v1"
CATEGORIES = ["英语", "数学", "政治", "专业课", "综合"]

MAPPING = {
    "settings": {
        "number_of_shards": 3,
        "number_of_replicas": 0,
        "refresh_interval": "1s",
    },
    "mappings": {
        "properties": {
            "id": {"type": "long"},
            "title": {"type": "text"},
            "content": {"type": "text"},
            "category": {"type": "keyword"},
        }
    },
}


def request(method, url, data=None, headers=None, timeout=180):
    req = urllib.request.Request(url, data=data, method=method, headers=headers or {})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read()


def recreate_index(base, index):
    try:
        request("DELETE", f"{base}/{index}")
    except urllib.error.HTTPError as exc:
        if exc.code != 404:
            raise
    body = json.dumps(MAPPING, ensure_ascii=False).encode("utf-8")
    request("PUT", f"{base}/{index}", body, {"Content-Type": "application/json"})
    settings = {"index": {"refresh_interval": "-1"}}
    request("PUT", f"{base}/{index}/_settings", json.dumps(settings).encode(),
            {"Content-Type": "application/json"})


def build_doc(doc_id):
    category = CATEGORIES[doc_id % len(CATEGORIES)]
    return {
        "id": doc_id,
        "title": f"考研{category}高频考点 第{doc_id}讲",
        "content": (
            f"第{doc_id}条模拟数据：本讲覆盖考研英语阅读理解、数学公式推导、"
            "政治时政热点与专业课核心概念，用于验证 Elasticsearch 千万级数据下的深分页性能。"
        ),
        "category": category,
    }


def seed_range(base, index, start, end, batch, progress, lock):
    current = start
    while current <= end:
        chunk_end = min(current + batch - 1, end)
        lines = []
        for doc_id in range(current, chunk_end + 1):
            lines.append(json.dumps({"index": {"_index": index, "_id": str(doc_id)}},
                                    ensure_ascii=False))
            lines.append(json.dumps(build_doc(doc_id), ensure_ascii=False))
        payload = ("\n".join(lines) + "\n").encode("utf-8")
        request("POST", f"{base}/_bulk?refresh=false", payload,
                {"Content-Type": "application/x-ndjson"})
        with lock:
            progress[0] += chunk_end - current + 1
            if progress[0] % 1_000_000 < (chunk_end - current + 1):
                print(f"进度：{progress[0]:,}", flush=True)
        current = chunk_end + 1


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--es", default="http://localhost:9200")
    parser.add_argument("--index", default=INDEX)
    parser.add_argument("--count", type=int, default=10_000_000)
    parser.add_argument("--threads", type=int, default=4)
    parser.add_argument("--batch", type=int, default=5000)
    args = parser.parse_args()

    base = args.es.rstrip("/")
    start_time = time.time()
    recreate_index(base, args.index)
    print(f"索引已重建：{args.index}，目标 {args.count:,} 条", flush=True)

    progress = [0]
    lock = threading.Lock()
    segment = args.count // args.threads
    ranges = []
    for t in range(args.threads):
        start = t * segment + 1
        end = args.count if t == args.threads - 1 else (t + 1) * segment
        ranges.append((start, end))

    with ThreadPoolExecutor(max_workers=args.threads) as pool:
        futures = [pool.submit(seed_range, base, args.index, s, e, args.batch, progress, lock)
                   for s, e in ranges]
        for future in futures:
            future.result()

    request("PUT", f"{base}/{args.index}/_settings",
            json.dumps({"index": {"refresh_interval": "1s"}}).encode(),
            {"Content-Type": "application/json"})
    request("POST", f"{base}/{args.index}/_refresh")
    count = json.loads(request("GET", f"{base}/{args.index}/_count"))["count"]
    elapsed = time.time() - start_time
    print(f"完成：ES 文档数 {count:,}，耗时 {elapsed:.1f}s", flush=True)


if __name__ == "__main__":
    main()
