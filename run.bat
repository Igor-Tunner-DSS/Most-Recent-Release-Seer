@echo off
docker build -t app .

docker run -p 8080:8080 -ti -v "%~dp0demo/data:/demo/data" app
