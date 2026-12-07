@echo off
docker build -t app .
docker run -ti app