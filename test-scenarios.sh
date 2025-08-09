#!/bin/bash

echo "=========================================="
echo "Spring Batch 데모 프로젝트 테스트 시나리오"
echo "=========================================="
echo ""

# 색상 정의
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 테스트 결과 저장
TEST_RESULTS=""

# 함수: 테스트 실행
run_test() {
    local test_name=$1
    local job_name=$2
    
    echo -e "${YELLOW}[테스트] $test_name${NC}"
    echo "Job 실행: $job_name"
    echo "----------------------------------------"
    
    # Job 실행
    java -jar build/libs/batch-sample-0.0.1-SNAPSHOT.jar $job_name
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✓ $test_name 성공${NC}"
        TEST_RESULTS="$TEST_RESULTS\n✓ $test_name: 성공"
    else
        echo -e "${RED}✗ $test_name 실패${NC}"
        TEST_RESULTS="$TEST_RESULTS\n✗ $test_name: 실패"
    fi
    
    echo ""
    echo "=========================================="
    echo ""
}

# 빌드
echo "프로젝트 빌드 중..."
./gradlew build -x test

if [ $? -ne 0 ]; then
    echo -e "${RED}빌드 실패!${NC}"
    exit 1
fi

echo -e "${GREEN}빌드 성공!${NC}"
echo ""

# output 디렉토리 생성
mkdir -p output

# 시나리오 1: CSV 처리 파이프라인
run_test "시나리오 1: CSV 처리 파이프라인" "csvProcessingJob"

# 결과 파일 확인
if [ -f "output/products_processed.csv" ]; then
    echo "출력 파일 생성 확인: output/products_processed.csv"
    echo "처리된 레코드 수: $(wc -l < output/products_processed.csv)"
fi

# 시나리오 2: 집계 파이프라인
run_test "시나리오 2: 다단계 데이터 집계" "aggregationJob"

# 시나리오 3: 병렬 처리
run_test "시나리오 3: 병렬 처리 파이프라인" "parallelJob"

# 병렬 처리 결과 확인
echo "병렬 처리 출력 파일:"
ls -la output/products_partition_*.csv 2>/dev/null

# 시나리오 4: 조건부 분기
run_test "시나리오 4: 조건부 분기 파이프라인" "conditionalJob"

# 시나리오 5: 실패 처리
run_test "시나리오 5: 실패 처리 및 재시작" "faultTolerantJob"

# 오류 리포트 확인
echo "오류 리포트 파일:"
ls -la output/error_report_*.txt 2>/dev/null

# 최종 결과 출력
echo ""
echo "=========================================="
echo "테스트 결과 요약"
echo "=========================================="
echo -e "$TEST_RESULTS"
echo ""
echo "출력 파일 목록:"
ls -la output/
echo ""
echo "테스트 완료!"