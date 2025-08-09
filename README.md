# Spring Batch 데모 프로젝트

## 프로젝트 개요
Spring Batch 5.x 기반의 배치 처리 파이프라인 데모 프로젝트다. 실무에서 자주 사용되는 5가지 배치 시나리오를 구현하여 Spring Batch의 핵심 개념과 패턴을 학습한다.

## 아키텍처
```
Job (전체 배치 작업)
└── Step (작업 단계)
     └── ItemReader → ItemProcessor → ItemWriter
         (데이터 읽기)   (데이터 처리)    (데이터 쓰기)
```

## 배치 파이프라인 시나리오

### 시나리오 1: CSV 파일 처리 파이프라인
**목적**: 상품 데이터를 읽어 가격 계산 후 새로운 CSV 파일로 출력한다.

**처리 흐름**:
1. `products.csv` 파일에서 상품 데이터를 읽는다
2. 카테고리별 할인율을 적용하여 최종 가격을 계산한다
3. 처리된 데이터를 `products_processed.csv`로 출력한다
4. 트레일러 레코드로 총 처리 건수와 체크섬을 기록한다

**실행 방법**:
```bash
# CsvJobRunner를 메인 클래스로 설정 후 실행
./gradlew bootRun

# 또는 build.gradle에서 springBoot.mainClass를 변경하지 않고 실행
./gradlew bootRun -PmainClass=com.task.batchsample.CsvJobRunner
```

### 시나리오 2: 다단계 데이터 집계 파이프라인
**목적**: 판매 거래 데이터를 일별, 월별로 집계한다.

**처리 흐름**:
1. Step 1: 거래 데이터 검증 및 정제
2. Step 2: 일별 판매 집계 계산
3. Step 3: 월별 판매 집계 계산
4. Step 4: 집계 리포트 생성

**실행 방법**:
```bash
./gradlew bootRun --args="--job.name=aggregationJob --date=2024-01-01"
```

### 시나리오 3: 병렬 처리 파이프라인
**목적**: 대용량 데이터를 파티셔닝하여 병렬로 처리한다.

**처리 흐름**:
1. 마스터 Step이 데이터를 N개 파티션으로 분할한다
2. 각 파티션을 별도 스레드에서 병렬 처리한다
3. 모든 파티션 처리 완료 후 결과를 병합한다

**파티션 전략**:
- 범위 기반: ID 1-1000, 1001-2000, ...
- 해시 기반: ID % N = 파티션 번호

**실행 방법**:
```bash
./gradlew bootRun --args="--job.name=parallelJob --partition.size=4"
```

### 시나리오 4: 조건부 분기 파이프라인
**목적**: 데이터 검증 결과에 따라 다른 처리 경로를 실행한다.

**처리 흐름**:
```
시작 → 데이터 검증
         ├─ 성공 → 정상 처리 → 완료
         ├─ 경고 → 보정 처리 → 정상 처리 → 완료  
         └─ 실패 → 오류 처리 → 종료
```

**실행 방법**:
```bash
./gradlew bootRun --args="--job.name=conditionalJob --validation.level=STRICT"
```

### 시나리오 5: 실패 처리 및 재시작 파이프라인
**목적**: 오류 발생 시 복구 전략을 적용하고 재시작을 지원한다.

**복구 전략**:
- **Skip**: 특정 예외 발생 시 해당 레코드를 건너뛴다
- **Retry**: 일시적 오류는 재시도한다
- **Restart**: 실패 지점부터 재시작한다

**실행 방법**:
```bash
# 최초 실행
./gradlew bootRun --args="--job.name=faultTolerantJob"

# 재시작 (실패 지점부터)
./gradlew bootRun --args="--job.name=faultTolerantJob --restart=true"
```

## 프로젝트 구조

```
src/main/java/com/task/batchsample/
├── BatchSampleApplication.java          # 메인 클래스
├── config/
│   └── BatchConfig.java                # 배치 인프라 설정
├── job/
│   ├── csv/
│   │   ├── CsvBatchJob.java           # CSV 처리 Job
│   │   ├── Product.java               # 상품 도메인
│   │   └── ProductProcessor.java      # 상품 처리 로직
│   ├── aggregation/
│   │   ├── AggregationBatchJob.java   # 집계 Job
│   │   ├── SalesTransaction.java      # 거래 도메인
│   │   └── SalesAggregator.java       # 집계 처리기
│   ├── parallel/
│   │   ├── ParallelBatchJob.java      # 병렬 처리 Job
│   │   └── PartitionStrategy.java     # 파티션 전략
│   ├── conditional/
│   │   ├── ConditionalBatchJob.java   # 조건부 Job
│   │   └── DataValidator.java         # 검증 로직
│   └── fault/
│       ├── FaultTolerantBatchJob.java # 실패 처리 Job
│       └── ErrorHandler.java          # 오류 처리기
├── common/
│   ├── BatchListener.java             # 실행 리스너
│   ├── BatchUtils.java                # 유틸리티
│   └── CustomItemWriter.java          # 커스텀 Writer
└── repository/
    └── ItemRepository.java             # 아이템 저장소

src/main/resources/
├── application.properties              # 설정 파일
└── data/
    ├── products.csv                   # 상품 데이터
    ├── sales.csv                      # 판매 데이터
    └── customers.csv                  # 고객 데이터
```

## 실행 환경

### 필수 요구사항
- Java 17 이상
- Gradle 7.x 이상
- Spring Boot 3.5.4
- Spring Batch 5.x

### 빌드 및 실행
```bash
# 빌드
./gradlew build

# 테스트
./gradlew test

# 특정 Job 실행
./gradlew bootRun --args="--job.name=csvProcessingJob"

# 모든 Job 순차 실행
./gradlew bootRun --args="--job.name=all"
```

## 주요 개념 설명

### Job
전체 배치 작업의 최상위 단위다. 하나 이상의 Step으로 구성된다.

### Step
Job을 구성하는 독립적인 작업 단계다. Chunk 또는 Tasklet 방식으로 구현한다.

### Chunk 처리
데이터를 일정 단위(chunk)로 묶어서 처리한다:
- Reader: 데이터를 하나씩 읽는다
- Processor: 읽은 데이터를 변환한다
- Writer: 변환된 데이터를 chunk 단위로 쓴다

### JobRepository
Job 실행 정보와 메타데이터를 저장한다. 재시작과 모니터링에 사용된다.

### ExecutionContext
Job/Step 실행 중 상태 정보를 저장한다. 재시작 시 이전 상태를 복원한다.

## 모니터링

### 실행 로그
```bash
tail -f logs/batch-sample.log
```

### 메타데이터 조회
H2 콘솔을 통해 배치 실행 이력을 확인한다:
```
http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:testdb
```

주요 테이블:
- `BATCH_JOB_INSTANCE`: Job 인스턴스 정보
- `BATCH_JOB_EXECUTION`: Job 실행 이력
- `BATCH_STEP_EXECUTION`: Step 실행 이력

## 성능 튜닝

### Chunk 크기 조정
```java
.chunk(100) // 100건씩 처리
```

### 병렬 처리
```java
.taskExecutor(taskExecutor())
.throttleLimit(4) // 최대 4개 스레드
```

### 트랜잭션 설정
```java
.transactionManager(transactionManager)
.startLimit(3) // 최대 3번 시작 시도
```

## 문제 해결

### OutOfMemoryError
- Chunk 크기를 줄인다
- JVM 힙 메모리를 늘린다: `-Xmx2g`

### 데드락
- 파티션 간 자원 충돌을 확인한다
- 트랜잭션 격리 수준을 조정한다

### 재시작 실패
- JobRepository의 메타데이터를 확인한다
- `BATCH_JOB_EXECUTION` 테이블의 STATUS를 확인한다

## 참고 자료
- [Spring Batch 공식 문서](https://docs.spring.io/spring-batch/reference/)
- [Spring Batch 5.2 신규 기능](https://docs.spring.io/spring-batch/reference/whatsnew.html)