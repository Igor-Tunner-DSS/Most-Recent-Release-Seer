@echo off
docker build -t app .

docker run -ti -v "%~dp0demo/data:/demo/data" app
