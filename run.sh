#!/bin/bash
docker build -t app .
docker run -p 8080:8080 -ti -v "$(pwd)/demo/data:/demo/data" app