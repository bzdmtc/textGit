#!/usr/bin/env python3
"""本地 bge-m3 embedding 服务（ONNX Runtime，CPU）。

对外暴露与 Ollama 兼容的 POST /api/embed：
  请求：{"model":"bge-m3","input":["文本1","文本2"]}
  响应：{"model":"bge-m3","embeddings":[[1024 维浮点], ...]}

依赖：onnxruntime、tokenizers、numpy。
模型目录需包含 onnx 导出的 model.onnx、model.onnx_data、tokenizer.json。

启动：
  D:\\smart-learning-embed\\venv\\Scripts\\python.exe scripts/embedding-server.py
"""
import json
import os
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer

MODEL_DIR = os.environ.get("BGE_M3_DIR", r"D:\smart-learning-embed\models\bge-m3")
PORT = int(os.environ.get("EMBEDDING_PORT", "11434"))
MAX_LENGTH = int(os.environ.get("EMBEDDING_MAX_LENGTH", "512"))

print(f"加载 tokenizer: {MODEL_DIR}/tokenizer.json", flush=True)
tokenizer = Tokenizer.from_file(os.path.join(MODEL_DIR, "tokenizer.json"))
tokenizer.enable_truncation(max_length=MAX_LENGTH)
tokenizer.enable_padding(pad_id=1, pad_token="<pad>")

print(f"加载 ONNX 模型: {MODEL_DIR}/model.onnx", flush=True)
session = ort.InferenceSession(
    os.path.join(MODEL_DIR, "model.onnx"),
    providers=["CPUExecutionProvider"],
)
input_names = [item.name for item in session.get_inputs()]
output_names = [item.name for item in session.get_outputs()]
print(f"模型输入: {input_names}", flush=True)
print(f"模型输出: {output_names}", flush=True)

_lock = threading.Lock()


def embed(texts):
    if isinstance(texts, str):
        texts = [texts]
    texts = [str(text) for text in texts]
    encoded = tokenizer.encode_batch(texts)
    input_ids = np.array([item.ids for item in encoded], dtype=np.int64)
    attention_mask = np.array([item.attention_mask for item in encoded], dtype=np.int64)
    feed = {"input_ids": input_ids, "attention_mask": attention_mask}
    if "token_type_ids" in input_names:
        feed["token_type_ids"] = np.zeros_like(input_ids)

    with _lock:
        outputs = session.run(None, feed)

    if "last_hidden_state" in output_names:
        hidden = outputs[output_names.index("last_hidden_state")]
    else:
        hidden = outputs[0]
    # bge-m3 使用 [CLS] 向量作为句向量，再做 L2 归一化
    vectors = hidden[:, 0, :].astype(np.float32)
    norms = np.linalg.norm(vectors, axis=1, keepdims=True)
    norms[norms == 0] = 1.0
    vectors = vectors / norms
    return vectors.tolist()


class Handler(BaseHTTPRequestHandler):

    def _read_body(self):
        length = int(self.headers.get("Content-Length", "0") or 0)
        if length > 0:
            return self.rfile.read(length)
        if self.headers.get("Transfer-Encoding", "").lower() == "chunked":
            chunks = []
            while True:
                line = self.rfile.readline().strip()
                size = int(line.split(b";")[0], 16)
                if size == 0:
                    self.rfile.readline()
                    break
                chunks.append(self.rfile.read(size))
                self.rfile.read(2)
            return b"".join(chunks)
        return b"{}"

    def _send(self, status, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path in ("/", "/health"):
            self._send(200, {"status": "ok", "model": "bge-m3", "dims": 1024})
        else:
            self._send(404, {"error": "not found"})

    def do_POST(self):
        if self.path not in ("/api/embed", "/embed"):
            self._send(404, {"error": "not found"})
            return
        try:
            payload = json.loads(self._read_body() or b"{}")
            texts = payload.get("input", payload.get("texts", ""))
            if not texts:
                self._send(400, {"error": "input is required"})
                return
            embeddings = embed(texts)
            self._send(200, {"model": payload.get("model", "bge-m3"), "embeddings": embeddings})
        except Exception as exc:  # noqa: BLE001
            self._send(500, {"error": str(exc)})


if __name__ == "__main__":
    print(f"embedding 服务启动：http://localhost:{PORT}", flush=True)
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
