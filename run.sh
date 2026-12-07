#!/bin/bash
docker build -t app .
docker run -ti -v "$(pwd)/demo/data:/demo/data" app