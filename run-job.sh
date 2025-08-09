#!/bin/bash

# 색상 정의
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Job 이름 받기
JOB_NAME=${1:-csvProcessingJob}

echo -e "${BLUE}===========================================${NC}"
echo -e "${BLUE}Spring Batch Job 실행${NC}"
echo -e "${BLUE}Job: $JOB_NAME${NC}"
echo -e "${BLUE}===========================================${NC}"

# output 디렉토리 생성
mkdir -p output

# Job 실행
echo -e "${YELLOW}실행 중...${NC}"
java -cp "build/libs/batch-sample-0.0.1-SNAPSHOT.jar:build/libs/*" \
     -Dspring.profiles.active=execute \
     -Dspring.main.banner-mode=off \
     org.springframework.boot.loader.launch.JarLauncher \
     $JOB_NAME

echo -e "${GREEN}실행 완료!${NC}"