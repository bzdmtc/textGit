@echo off
REM 启动本地 bge-m3 ONNX embedding 服务（Windows）
REM 依赖：D:\smart-learning-embed\venv 与 D:\smart-learning-embed\models\bge-m3
set BGE_M3_DIR=D:\smart-learning-embed\models\bge-m3
set EMBEDDING_PORT=11434
D:\smart-learning-embed\venv\Scripts\python.exe "%~dp0embedding-server.py"
