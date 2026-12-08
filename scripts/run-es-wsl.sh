#!/usr/bin/env bash
# 在 WSL(Ubuntu) 中运行 Elasticsearch 9.5.7 + IK + 拼音插件。
# 适用场景：Docker Hub / docker.elastic.co 下载过慢时，用阿里云镜像站直下 deb。
#
# 用法（Windows 下调用）：
#   wsl -d Ubuntu -e bash /mnt/c/Users/qingq/Desktop/smart_learing/scripts/run-es-wsl.sh
#
# 首次执行会下载约 800MB deb 并解包，之后直接启动。
set -euo pipefail

ES_VERSION="${ES_VERSION:-9.5.7}"
ES_BASE="${ES_BASE:-$HOME/es}"
PROJECT_DIR="${PROJECT_DIR:-/mnt/c/Users/qingq/Desktop/smart_learing}"
ES_HOME="$ES_BASE/root/usr/share/elasticsearch"
ES_CONF="$ES_BASE/root/etc/elasticsearch"
DEB="$ES_BASE/elasticsearch.deb"
DEB_URL="https://mirrors.aliyun.com/elasticstack/9.x/apt/pool/main/e/elasticsearch/elasticsearch-${ES_VERSION}-amd64.deb"
PLUGIN_DIR="$PROJECT_DIR/docker/elasticsearch/plugins"

mkdir -p "$ES_BASE/data" "$ES_BASE/logs"

# 1. 下载并解包 deb（只做一次）
if [ ! -x "$ES_HOME/bin/elasticsearch" ]; then
  if [ ! -f "$DEB" ]; then
    echo "下载 Elasticsearch ${ES_VERSION} deb ..."
    curl -L --retry 3 -o "$DEB" "$DEB_URL"
  fi
  rm -rf "$ES_BASE/root"
  mkdir -p "$ES_BASE/root"
  dpkg-deb -x "$DEB" "$ES_BASE/root"
fi

# 2. deb 脚本会无条件 source /etc/default/elasticsearch，解包运行时会失败，这里改成条件加载
sed -i 's|^source /etc/default/elasticsearch$|[ -f /etc/default/elasticsearch ] \&\& source /etc/default/elasticsearch|' \
  "$ES_HOME/bin/elasticsearch-env"

# 3. 配置（幂等）
if ! grep -q '^discovery.type' "$ES_CONF/elasticsearch.yml"; then
  cat >> "$ES_CONF/elasticsearch.yml" <<EOF
discovery.type: single-node
xpack.security.enabled: false
xpack.security.http.ssl.enabled: false
network.host: 0.0.0.0
http.port: 9200
path.data: $ES_BASE/data
path.logs: $ES_BASE/logs
EOF
fi
printf '%s\n' '-Xms4g' '-Xmx4g' > "$ES_CONF/jvm.options.d/heap.options"

# 4. 安装插件（幂等）
export ES_PATH_CONF="$ES_CONF"
if ! "$ES_HOME/bin/elasticsearch-plugin" list 2>/dev/null | grep -q '^analysis-ik$'; then
  "$ES_HOME/bin/elasticsearch-plugin" install --batch \
    "file://$PLUGIN_DIR/elasticsearch-analysis-ik-${ES_VERSION}.zip"
fi
if ! "$ES_HOME/bin/elasticsearch-plugin" list 2>/dev/null | grep -q '^analysis-pinyin$'; then
  "$ES_HOME/bin/elasticsearch-plugin" install --batch \
    "file://$PLUGIN_DIR/elasticsearch-analysis-pinyin-${ES_VERSION}.zip"
fi

# 5. 启动
if curl -sf --max-time 2 http://localhost:9200 >/dev/null 2>&1; then
  echo "Elasticsearch 已在运行：$(curl -s http://localhost:9200 | grep number | head -1)"
  exit 0
fi
ulimit -n 65535
cd "$ES_HOME"
nohup bin/elasticsearch -d -p "$ES_BASE/es.pid" > "$ES_BASE/start.log" 2>&1
echo "Elasticsearch 启动中，日志：$ES_BASE/start.log"

for _ in $(seq 1 60); do
  if curl -sf --max-time 2 http://localhost:9200/_cluster/health >/dev/null 2>&1; then
    echo "Elasticsearch 已就绪：http://localhost:9200"
    exit 0
  fi
  sleep 2
done
echo "启动超时，请查看 $ES_BASE/start.log" >&2
exit 1
