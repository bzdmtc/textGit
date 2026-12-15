# Elasticsearch + 中文分词（IK）+ 拼音分词
# 三个组件版本必须严格一致，升级时同步修改版本号与 plugins 目录下的 zip 文件名。
# 基础镜像走 Docker Hub（本地配置了镜像加速），比 docker.elastic.co 在国内网络更稳定。
FROM elasticsearch:9.5.7

# 容器默认以 elasticsearch(uid 1000) 运行，COPY 需指定所有者，
# 否则 /tmp 的 sticky 位会让非所有者无法删除这些临时文件。
COPY --chown=elasticsearch:root plugins/elasticsearch-analysis-ik-9.5.7.zip /tmp/ik.zip
COPY --chown=elasticsearch:root plugins/elasticsearch-analysis-pinyin-9.5.7.zip /tmp/pinyin.zip

RUN bin/elasticsearch-plugin install --batch file:///tmp/ik.zip \
 && bin/elasticsearch-plugin install --batch file:///tmp/pinyin.zip \
 && (rm -f /tmp/ik.zip /tmp/pinyin.zip || true)
