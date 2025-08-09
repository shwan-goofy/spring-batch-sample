# Spring Batch 완벽 가이드: 초심자부터 실무까지

## 목차
1. [Spring Batch란 무엇인가?](#spring-batch란-무엇인가)
2. [핵심 개념 이해하기](#핵심-개념-이해하기)
3. [프로젝트 구조](#프로젝트-구조)
4. [실행 환경 설정](#실행-환경-설정)
5. [배치 파이프라인 시나리오](#배치-파이프라인-시나리오)
6. [메타데이터 이해하기](#메타데이터-이해하기)
7. [디버깅과 모니터링](#디버깅과-모니터링)
8. [실습 가이드](#실습-가이드)
9. [Best Practices](#best-practices)
10. [FAQ](#faq)

---

## Spring Batch란 무엇인가?

### 배치 처리의 필요성
대용량 데이터를 처리할 때 실시간 처리보다 **배치 처리**가 효율적인 경우가 많습니다:
- 💼 **급여 계산**: 매월 말 전 직원의 급여를 일괄 계산
- 📊 **일일 리포트**: 하루 동안의 거래를 집계하여 보고서 생성
- 🔄 **데이터 동기화**: 시스템 간 대용량 데이터 이관
- 📧 **대량 이메일**: 수만 명의 고객에게 뉴스레터 발송

### Spring Batch의 탄생 배경
2007년 SpringSource와 Accenture가 공동 개발한 Spring Batch는 기업의 배치 처리 요구사항을 해결하기 위해 만들어졌습니다:
- ✅ **대용량 처리**: 수백만 건의 데이터를 안정적으로 처리
- ✅ **재시작 가능**: 실패 지점부터 다시 시작
- ✅ **트랜잭션 관리**: 데이터 일관성 보장
- ✅ **병렬 처리**: 성능 최적화

### 언제 Spring Batch를 사용해야 하나?
| 적합한 경우 | 부적합한 경우 |
|------------|-------------|
| 주기적인 대량 데이터 처리 | 실시간 처리가 필요한 경우 |
| 복잡한 비즈니스 로직 처리 | 간단한 스케줄 작업 |
| 재시작/복구가 중요한 작업 | 단발성 스크립트 |
| 트랜잭션 관리가 필요한 작업 | 스트리밍 데이터 처리 |

---

## 핵심 개념 이해하기

### 🎯 Job: 배치 작업의 전체 흐름

**Job**은 하나의 배치 작업 전체를 나타냅니다. 예를 들어 "월급 계산 Job"은 여러 단계(Step)로 구성됩니다.

```
Job (월급 계산)
├── Step 1: 직원 데이터 읽기
├── Step 2: 급여 계산
├── Step 3: 세금 계산
└── Step 4: 급여 명세서 생성
```

#### Job Instance vs Job Execution
```java
// Job Instance: Job + JobParameters의 유일한 조합
Job: csvProcessingJob
JobParameters: {date=2024-01-01}
→ JobInstance #1

// 같은 파라미터로 재실행하면 같은 Instance
Job: csvProcessingJob  
JobParameters: {date=2024-01-01}
→ JobInstance #1 (동일)

// 다른 파라미터면 새로운 Instance
Job: csvProcessingJob
JobParameters: {date=2024-01-02}
→ JobInstance #2 (신규)

// Job Execution: 실제 실행 시도
JobInstance #1
├── JobExecution #1 (실패)
├── JobExecution #2 (재시도, 실패)
└── JobExecution #3 (재시도, 성공)
```

### 📦 Step: 작업의 단위

**Step**은 Job을 구성하는 독립적인 작업 단계입니다.

#### Chunk 방식 vs Tasklet 방식

**1. Chunk 방식**: 데이터를 묶음 단위로 처리
```java
Step csvProcessingStep:
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│   Reader    │ --> │   Processor  │ --> │    Writer   │
└─────────────┘     └──────────────┘     └─────────────┘
  1개씩 읽기          1개씩 처리           10개씩 쓰기
                                         (chunk size=10)

실행 흐름:
1. Reader가 데이터 1개 읽음
2. Processor가 데이터 1개 처리
3. 10개가 될 때까지 1-2 반복
4. Writer가 10개를 한 번에 저장
5. 트랜잭션 커밋
```

**2. Tasklet 방식**: 단순한 작업을 한 번에 처리
```java
Step cleanupStep:
┌─────────────────────────────┐
│         Tasklet             │
│   (임시 파일 삭제 작업)        │
└─────────────────────────────┘
        한 번에 실행 완료
```

### 🔄 ItemReader, ItemProcessor, ItemWriter

배치의 핵심 3요소는 데이터 흐름을 담당합니다:

```
데이터 흐름 예시 (CSV 처리):

[products.csv]
id,name,price
1,노트북,1000
2,마우스,30
3,키보드,80
      ↓
┌─────────────────────────────────┐
│ ItemReader (FlatFileItemReader)│
│ - 한 줄씩 읽기                   │
│ - Product 객체로 변환            │
└─────────────────────────────────┘
      ↓ Product{id=1, name="노트북", price=1000}
┌─────────────────────────────────┐
│ ItemProcessor                   │
│ - 10% 할인 적용                  │
│ - finalPrice = price * 0.9      │
└─────────────────────────────────┘
      ↓ Product{id=1, name="노트북", price=1000, finalPrice=900}
┌─────────────────────────────────┐
│ ItemWriter                      │
│ - 처리된 데이터 저장              │
│ - products_processed.csv 생성   │
└─────────────────────────────────┘
      ↓
[products_processed.csv]
id,name,price,finalPrice
1,노트북,1000,900
```

### 💾 JobRepository와 메타데이터

**JobRepository**는 배치 실행 정보를 데이터베이스에 저장합니다. 이 프로젝트는 H2 인메모리 DB를 사용합니다.

#### 왜 메타데이터를 저장하나?
1. **재시작**: 실패한 지점부터 다시 시작
2. **모니터링**: 실행 상태와 진행률 확인
3. **이력 관리**: 과거 실행 내역 조회
4. **중복 방지**: 같은 작업 중복 실행 방지

#### 메타데이터 저장 흐름
```
Job 실행 시작
    ↓
BATCH_JOB_INSTANCE 테이블에 기록
    ↓
BATCH_JOB_EXECUTION 테이블에 실행 정보 기록
    ↓
각 Step 실행마다
    ↓
BATCH_STEP_EXECUTION 테이블에 기록
    ↓
처리 중 상태 정보는
    ↓
BATCH_STEP_EXECUTION_CONTEXT에 저장
```

### 📝 ExecutionContext: 상태 관리

**ExecutionContext**는 배치 실행 중 상태를 저장하는 Key-Value 저장소입니다.

```java
// Step 1에서 데이터 저장
executionContext.put("processedCount", 100);
executionContext.put("lastProcessedId", 1234);

// Step 2에서 데이터 읽기
int count = executionContext.getInt("processedCount");

// 재시작 시에도 상태가 유지됨!
```

---

## 프로젝트 구조

```
batch-sample/
├── 📁 src/main/java/com/task/batchsample/
│   ├── 🚀 BatchSampleApplication.java      # 메인 클래스
│   ├── 🏃 CsvJobRunner.java               # CSV Job 실행기
│   ├── 🎯 AllJobsRunner.java              # 모든 Job 실행기
│   │
│   ├── 📁 config/
│   │   └── BatchConfig.java               # Spring Batch 인프라 설정
│   │       ├── DataSource (H2 DB)
│   │       ├── TransactionManager
│   │       └── TaskExecutor
│   │
│   ├── 📁 common/
│   │   ├── BatchListener.java             # Job/Step 실행 리스너
│   │   └── BatchUtils.java                # 유틸리티 함수
│   │
│   └── 📁 job/
│       ├── 📁 csv/                        # 시나리오 1: CSV 처리
│       │   ├── CsvBatchJob.java          # Job 설정
│       │   ├── Product.java              # 도메인 모델
│       │   └── ProductProcessor.java     # 비즈니스 로직
│       │
│       ├── 📁 aggregation/               # 시나리오 2: 집계
│       ├── 📁 parallel/                  # 시나리오 3: 병렬 처리
│       ├── 📁 conditional/               # 시나리오 4: 조건부 분기
│       └── 📁 fault/                     # 시나리오 5: 실패 처리
│
├── 📁 src/main/resources/
│   ├── application.properties            # 애플리케이션 설정
│   └── 📁 data/
│       └── products.csv                  # 샘플 데이터
│
└── 📁 output/                            # 출력 파일 디렉토리
    └── products_processed.csv           # 처리 결과
```

---

## 실행 환경 설정

### 필수 요구사항
- ☕ Java 17 이상
- 🐘 Gradle 7.x 이상
- 🍃 Spring Boot 3.5.4
- 🔄 Spring Batch 5.x

### 빌드 및 실행

```bash
# 프로젝트 빌드
./gradlew build

# 테스트 실행
./gradlew test

# CSV 처리 Job 실행 (기본)
./gradlew bootRun

# 특정 Job 실행
./gradlew bootRun -PmainClass=com.task.batchsample.AllJobsRunner --args="csvProcessingJob"

# 모든 Job 순차 실행
./gradlew bootRun -PmainClass=com.task.batchsample.AllJobsRunner
```

---

## 배치 파이프라인 시나리오

### 📊 시나리오 1: CSV 파일 처리 파이프라인

**목적**: 상품 데이터를 읽어 할인가를 계산하고 새 CSV 파일로 저장

#### 🔄 동작 순서 (Step-by-Step)

```
1. Job 시작
   └─> JobLauncher.run(csvProcessingJob, jobParameters)
       └─> JobInstance 생성 또는 조회
           └─> JobExecution 생성 (실행 시도 기록)

2. Step 실행 준비
   └─> csvProcessingStep 초기화
       ├─> Reader 설정: products.csv 파일 오픈
       ├─> Processor 설정: ProductProcessor 인스턴스 생성
       └─> Writer 설정: products_processed.csv 준비

3. Chunk 처리 시작 (chunk size = 10)
   ┌─────────────────────────────────────┐
   │ 반복: 데이터가 없을 때까지            │
   │                                     │
   │  for (i = 1 to 10) {               │
   │    1) Reader.read() → Product      │
   │    2) Processor.process(Product)   │
   │       - 카테고리 확인               │
   │       - 할인율 적용                 │
   │       - finalPrice 계산            │
   │    3) 처리된 Product를 리스트에 추가 │
   │  }                                  │
   │                                     │
   │  4) Writer.write(List<Product>)    │
   │     - 10개 항목을 파일에 기록        │
   │  5) 트랜잭션 커밋                   │
   │  6) 메타데이터 업데이트              │
   └─────────────────────────────────────┘

4. Step 완료
   └─> StepExecution 상태 업데이트
       ├─> readCount: 30
       ├─> writeCount: 30
       └─> status: COMPLETED

5. Job 완료
   └─> JobExecution 상태 업데이트
       └─> status: COMPLETED
```

#### 💻 코드 실행 흐름

```java
// CsvJobRunner.main() 실행
SpringApplication.run(CsvJobRunner.class)
    ↓
// Spring Context 초기화
@Configuration 클래스들 로드
    ├─> BatchConfig: 인프라 빈 생성
    └─> CsvBatchJob: Job/Step 빈 생성
    ↓
// Job 실행
JobLauncher.run(csvProcessingJob, jobParameters)
    ↓
// Step 실행 (csvProcessingStep)
while (hasMoreData) {
    // Chunk 처리
    List<Product> chunk = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
        Product item = reader.read();      // 1개 읽기
        if (item == null) break;
        Product processed = processor.process(item); // 처리
        chunk.add(processed);
    }
    writer.write(chunk);                   // 10개 쓰기
    commitTransaction();
}
```

#### 📋 실행 로그 예시와 해석

```log
[INFO] Job: [csvProcessingJob] launched
       → Job이 시작됨, JobExecution 생성

[DEBUG] Opening FlatFileItemReader
       → CSV 파일 열기 시작

[DEBUG] Reading item 1: Product{id=1, name='Laptop Pro 15'}
       → Reader가 첫 번째 상품 읽음

[DEBUG] Processing item: applying discount for ELECTRONICS
       → Processor가 전자제품 카테고리 10% 할인 적용

[DEBUG] Chunk complete, writing 10 items
       → 10개 처리 완료, Writer 호출

[INFO] Step: [csvProcessingStep] executed in 234ms
       → Step 실행 완료, 소요시간 234ms

[INFO] Job: [csvProcessingJob] completed with status [COMPLETED]
       → Job 성공적으로 완료
```

#### 🎯 실행 결과 확인

```bash
# 입력 파일 (products.csv)
id,name,category,originalPrice
1,Laptop Pro 15,ELECTRONICS,1299.99
2,Java Programming Guide,BOOKS,39.99

# 출력 파일 (products_processed.csv)
id,name,category,originalPrice,discountRate,finalPrice,status
1,Laptop Pro 15,ELECTRONICS,1299.99,10.0,1169.99,PROCESSED
2,Java Programming Guide,BOOKS,39.99,15.0,33.99,PROCESSED
```

### 📈 시나리오 2: 다단계 데이터 집계 파이프라인

**목적**: 판매 데이터를 일별, 월별로 집계하여 리포트 생성

#### 🔄 Step 실행 순서

```
aggregationJob
    │
    ├─> Step 1: validationStep
    │   └─> 데이터 유효성 검증
    │       - 날짜 형식 확인
    │       - 금액 유효성 체크
    │       - 중복 거래 확인
    │
    ├─> Step 2: dailyAggregationStep
    │   └─> 일별 판매 집계
    │       - 일자별 거래 건수
    │       - 일자별 총 매출
    │       - ExecutionContext에 저장
    │
    ├─> Step 3: monthlyAggregationStep
    │   └─> 월별 판매 집계
    │       - Step 2의 결과 읽기
    │       - 월별 합계 계산
    │       - 월별 평균 계산
    │
    └─> Step 4: reportGenerationStep
        └─> 최종 리포트 생성
            - PDF/Excel 생성
            - 이메일 발송
```

#### 💾 Step 간 데이터 전달

```java
// Step 2: 일별 집계에서 데이터 저장
@Bean
public Tasklet dailyAggregationTasklet() {
    return (contribution, chunkContext) -> {
        Map<String, Double> dailySales = calculateDailySales();
        
        // ExecutionContext에 저장 (Job 레벨)
        chunkContext.getStepContext()
            .getStepExecution()
            .getJobExecution()
            .getExecutionContext()
            .put("dailySales", dailySales);
            
        return RepeatStatus.FINISHED;
    };
}

// Step 3: 월별 집계에서 데이터 읽기
@Bean
public Tasklet monthlyAggregationTasklet() {
    return (contribution, chunkContext) -> {
        // 이전 Step의 데이터 읽기
        Map<String, Double> dailySales = 
            (Map<String, Double>) chunkContext.getStepContext()
                .getStepExecution()
                .getJobExecution()
                .getExecutionContext()
                .get("dailySales");
                
        // 월별 집계 수행
        Map<String, Double> monthlySales = 
            aggregateToMonthly(dailySales);
            
        return RepeatStatus.FINISHED;
    };
}
```

### ⚡ 시나리오 3: 병렬 처리 파이프라인

**목적**: 대용량 데이터를 파티션으로 나누어 병렬 처리

#### 🔀 파티셔닝 동작 원리

```
데이터: 1-1000번 상품

Master Step (파티션 관리자)
    │
    ├─> 파티션 전략 실행
    │   └─> 데이터를 4개 파티션으로 분할
    │
    ├─> Worker Thread 1: 상품 1-250 처리
    ├─> Worker Thread 2: 상품 251-500 처리
    ├─> Worker Thread 3: 상품 501-750 처리
    └─> Worker Thread 4: 상품 751-1000 처리
         │
         └─> 모든 Worker 완료 대기
             └─> 결과 병합
```

#### 🏗️ Master-Slave Step 구조

```java
// Master Step 설정
@Bean
public Step partitionStep() {
    return stepBuilderFactory.get("partitionStep")
        .partitioner("workerStep", partitioner())
        .step(workerStep())
        .gridSize(4)  // 4개 파티션
        .taskExecutor(taskExecutor())  // 병렬 실행
        .build();
}

// Partitioner: 데이터 분할 전략
@Bean
public Partitioner partitioner() {
    return gridSize -> {
        Map<String, ExecutionContext> partitions = new HashMap<>();
        
        for (int i = 0; i < gridSize; i++) {
            ExecutionContext context = new ExecutionContext();
            context.putInt("minValue", i * 250 + 1);
            context.putInt("maxValue", (i + 1) * 250);
            context.putInt("partitionNumber", i);
            
            partitions.put("partition" + i, context);
        }
        
        return partitions;
    };
}

// Worker Step: 각 파티션 처리
@Bean
@StepScope  // 각 스레드별로 독립적인 인스턴스
public ItemReader<Product> partitionReader(
    @Value("#{stepExecutionContext['minValue']}") int min,
    @Value("#{stepExecutionContext['maxValue']}") int max) {
    
    // min ~ max 범위의 데이터만 읽기
    return new CustomRangeReader(min, max);
}
```

#### 📊 실행 흐름도

```
시간 →
T0: Job 시작
T1: |-- Master Step 시작 --|
T2:     |-- Partition 0 --|=====> products_partition_0.csv
T3:     |-- Partition 1 --|=====> products_partition_1.csv
T4:     |-- Partition 2 --|=====> products_partition_2.csv
T5:     |-- Partition 3 --|=====> products_partition_3.csv
T6: |-- 모든 파티션 완료 --|
T7: Job 완료

[범례]
|--| : 실행 중
===> : 출력 파일 생성
```

### 🔀 시나리오 4: 조건부 분기 파이프라인

**목적**: 데이터 검증 결과에 따라 다른 처리 경로 실행

#### 🎯 JobExecutionDecider 동작

```java
@Component
public class DataValidator implements JobExecutionDecider {
    
    @Override
    public FlowExecutionStatus decide(
            JobExecution jobExecution, 
            StepExecution stepExecution) {
        
        // 이전 Step의 결과 확인
        int errorCount = getErrorCount(stepExecution);
        int warningCount = getWarningCount(stepExecution);
        
        if (errorCount > 0) {
            return new FlowExecutionStatus("FAILURE");
        } else if (warningCount > 0) {
            return new FlowExecutionStatus("WARNING");
        } else {
            return new FlowExecutionStatus("SUCCESS");
        }
    }
}
```

#### 🌳 분기 흐름도

```
                validationStep
                      │
                      ▼
              DataValidator.decide()
                      │
        ┌─────────────┼─────────────┐
        │             │             │
     FAILURE       WARNING      SUCCESS
        │             │             │
        ▼             ▼             ▼
errorProcessingStep warningStep normalProcessingStep
        │             │             │
        │             └─────┬───────┘
        │                   │
        ▼                   ▼
    Job 종료          completionStep
                            │
                            ▼
                        Job 완료
```

#### 📝 각 경로별 실행 시나리오

**시나리오 A: 모든 데이터 정상**
```
1. validationStep: 100개 데이터 검증
   - 오류: 0건
   - 경고: 0건
2. DataValidator → "SUCCESS"
3. normalProcessingStep 실행
4. completionStep 실행
5. Job 성공 완료
```

**시나리오 B: 경고 발생**
```
1. validationStep: 100개 데이터 검증
   - 오류: 0건
   - 경고: 5건 (날짜 형식 불일치)
2. DataValidator → "WARNING"
3. warningProcessingStep 실행
   - 기본값으로 보정
4. completionStep 실행
5. Job 성공 완료 (경고 포함)
```

**시나리오 C: 오류 발생**
```
1. validationStep: 100개 데이터 검증
   - 오류: 3건 (필수 필드 누락)
   - 경고: 2건
2. DataValidator → "FAILURE"
3. errorProcessingStep 실행
   - 오류 리포트 생성
   - 관리자 알림
4. Job 실패로 종료
```

### 🛡️ 시나리오 5: 실패 처리 및 재시작 파이프라인

**목적**: 오류 발생 시 Skip, Retry, Restart 전략 적용

#### ⏭️ Skip 메커니즘

```java
@Bean
public Step faultTolerantStep() {
    return stepBuilderFactory.get("faultTolerantStep")
        .<Product, Product>chunk(10)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .faultTolerant()
        .skip(DataValidationException.class)  // 이 예외는 건너뜀
        .skipLimit(5)  // 최대 5개까지만 스킵
        .build();
}

// 실행 예시
Chunk 1: [상품1, 상품2, 에러3, 상품4, ... 상품10]
         → 에러3 스킵, 9개만 처리

Chunk 2: [상품11, 에러12, 에러13, 상품14, ... 상품20]
         → 에러12, 에러13 스킵, 8개 처리

// 스킵 카운트 = 3/5
```

#### 🔄 Retry 동작 과정

```java
@Bean
public Step retryStep() {
    return stepBuilderFactory.get("retryStep")
        .<Product, Product>chunk(10)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .faultTolerant()
        .retry(NetworkException.class)  // 네트워크 오류는 재시도
        .retryLimit(3)  // 최대 3번 시도
        .backOffPolicy(backOffPolicy())  // 1초 대기 후 재시도
        .build();
}

// 실행 시나리오
시도 1: NetworkException 발생
        ↓ (1초 대기)
시도 2: NetworkException 발생
        ↓ (1초 대기)
시도 3: 성공!
        → 다음 아이템 처리

// 3번 모두 실패 시
시도 1: 실패
시도 2: 실패
시도 3: 실패
        → Skip 또는 Job 실패
```

#### 🔄 Restart 시나리오

```java
// 첫 번째 실행 (실패)
Job: processLargeFileJob
JobInstance: #1
JobExecution: #1
├─> Step 1: 완료 (1000개 처리)
├─> Step 2: 완료 (1000개 처리)
└─> Step 3: 실패 (500개 처리 후 오류)
    Status: FAILED
    ExecutionContext: {lastProcessedId: 2500}

// 재시작
Job: processLargeFileJob
JobInstance: #1 (동일)
JobExecution: #2 (새로운 실행)
├─> Step 1: 스킵 (이미 완료)
├─> Step 2: 스킵 (이미 완료)
└─> Step 3: 재시작 (ID 2501부터)
    - ExecutionContext에서 lastProcessedId 읽기
    - 2501번부터 처리 재개
    Status: COMPLETED
```

---

## 메타데이터 이해하기

### 📊 H2 데이터베이스 테이블 구조

Spring Batch는 실행 정보를 다음 테이블에 저장합니다:

#### BATCH_JOB_INSTANCE
Job의 논리적 실행 단위를 저장합니다.

| 컬럼명 | 설명 | 예시 |
|-------|------|------|
| JOB_INSTANCE_ID | 기본키 | 1 |
| JOB_NAME | Job 이름 | csvProcessingJob |
| JOB_KEY | JobParameters의 해시값 | d41d8cd98f00b204 |

```sql
-- 조회 예시
SELECT * FROM BATCH_JOB_INSTANCE WHERE JOB_NAME = 'csvProcessingJob';
```

#### BATCH_JOB_EXECUTION
실제 Job 실행 시도를 기록합니다.

| 컬럼명 | 설명 | 예시 |
|-------|------|------|
| JOB_EXECUTION_ID | 기본키 | 1 |
| JOB_INSTANCE_ID | Job Instance 참조 | 1 |
| CREATE_TIME | 시작 시간 | 2024-01-01 10:00:00 |
| START_TIME | 실행 시작 시간 | 2024-01-01 10:00:01 |
| END_TIME | 종료 시간 | 2024-01-01 10:05:30 |
| STATUS | 실행 상태 | COMPLETED |
| EXIT_CODE | 종료 코드 | COMPLETED |
| EXIT_MESSAGE | 종료 메시지 | |

#### BATCH_JOB_EXECUTION_PARAMS
Job 실행 시 전달된 파라미터를 저장합니다.

| 컬럼명 | 설명 | 예시 |
|-------|------|------|
| JOB_EXECUTION_ID | Job 실행 ID | 1 |
| TYPE_CD | 파라미터 타입 | STRING |
| KEY_NAME | 파라미터 키 | date |
| STRING_VAL | 문자열 값 | 2024-01-01 |

#### BATCH_STEP_EXECUTION
각 Step의 실행 정보를 저장합니다.

| 컬럼명 | 설명 | 예시 |
|-------|------|------|
| STEP_EXECUTION_ID | 기본키 | 1 |
| STEP_NAME | Step 이름 | csvProcessingStep |
| JOB_EXECUTION_ID | Job 실행 참조 | 1 |
| START_TIME | 시작 시간 | 2024-01-01 10:00:01 |
| END_TIME | 종료 시간 | 2024-01-01 10:00:30 |
| STATUS | 상태 | COMPLETED |
| COMMIT_COUNT | 커밋 횟수 | 3 |
| READ_COUNT | 읽은 아이템 수 | 30 |
| FILTER_COUNT | 필터된 아이템 수 | 0 |
| WRITE_COUNT | 쓴 아이템 수 | 30 |
| READ_SKIP_COUNT | 읽기 스킵 수 | 0 |
| PROCESS_SKIP_COUNT | 처리 스킵 수 | 0 |
| WRITE_SKIP_COUNT | 쓰기 스킵 수 | 0 |
| ROLLBACK_COUNT | 롤백 횟수 | 0 |

#### BATCH_STEP_EXECUTION_CONTEXT
Step 실행 중 상태 정보를 저장합니다.

| 컬럼명 | 설명 | 예시 |
|-------|------|------|
| STEP_EXECUTION_ID | Step 실행 ID | 1 |
| SHORT_CONTEXT | 직렬화된 컨텍스트 | {"lastId":100,...} |

### 🔍 테이블 관계도

```
BATCH_JOB_INSTANCE (1)
        │
        └──→ BATCH_JOB_EXECUTION (N)
                    │
                    ├──→ BATCH_JOB_EXECUTION_PARAMS (N)
                    │
                    └──→ BATCH_STEP_EXECUTION (N)
                                │
                                └──→ BATCH_STEP_EXECUTION_CONTEXT (1)
```

### 📈 실행 이력 조회 방법

```sql
-- 최근 실행된 Job 조회
SELECT 
    ji.JOB_NAME,
    je.JOB_EXECUTION_ID,
    je.START_TIME,
    je.END_TIME,
    je.STATUS,
    je.EXIT_CODE
FROM BATCH_JOB_EXECUTION je
JOIN BATCH_JOB_INSTANCE ji ON je.JOB_INSTANCE_ID = ji.JOB_INSTANCE_ID
ORDER BY je.START_TIME DESC
LIMIT 10;

-- 특정 Job의 Step 실행 정보
SELECT 
    STEP_NAME,
    START_TIME,
    END_TIME,
    STATUS,
    READ_COUNT,
    WRITE_COUNT,
    READ_SKIP_COUNT + PROCESS_SKIP_COUNT + WRITE_SKIP_COUNT as TOTAL_SKIP
FROM BATCH_STEP_EXECUTION
WHERE JOB_EXECUTION_ID = 1
ORDER BY STEP_EXECUTION_ID;

-- 실패한 Job 찾기
SELECT * FROM BATCH_JOB_EXECUTION
WHERE STATUS = 'FAILED'
ORDER BY START_TIME DESC;
```

---

## 디버깅과 모니터링

### 📝 로그 레벨 설정

application.properties에서 로그 레벨을 조정할 수 있습니다:

```properties
# Spring Batch 로그
logging.level.org.springframework.batch=DEBUG
logging.level.com.task.batchsample=DEBUG

# SQL 로그
logging.level.org.springframework.jdbc=DEBUG
logging.level.org.hibernate.SQL=DEBUG
```

### 🔍 로그 해석 가이드

```log
# Job 시작
[INFO] Job: [SimpleJob: [name=csvProcessingJob]] launched
→ Job이 시작되었음을 알림

# Step 시작
[INFO] Executing step: [csvProcessingStep]
→ Step 실행 시작

# Chunk 처리
[DEBUG] Attempting to read from reader
→ Reader에서 데이터 읽기 시도

[DEBUG] Processing item: Product{id=1}
→ Processor가 아이템 처리 중

[DEBUG] Chunk of size 10 will be written
→ 10개 아이템을 Writer로 전달

# 트랜잭션
[DEBUG] Starting transaction
→ 트랜잭션 시작

[DEBUG] Committing transaction
→ 트랜잭션 커밋

# Step 완료
[INFO] Step: [csvProcessingStep] executed in 234ms
→ Step 실행 시간

# Job 완료
[INFO] Job: [csvProcessingJob] completed with status [COMPLETED]
→ Job 정상 완료
```

### ⚠️ 일반적인 오류와 해결 방법

#### 1. FlatFileParseException
```log
org.springframework.batch.item.file.FlatFileParseException: 
Parsing error at line: 2
```
**원인**: CSV 파일 형식 오류
**해결**: 
- 파일 인코딩 확인 (UTF-8)
- 구분자 확인 (쉼표, 탭 등)
- 헤더 라인 스킵 설정 확인

#### 2. ItemStreamException
```log
org.springframework.batch.item.ItemStreamException: 
Failed to initialize the reader
```
**원인**: 파일을 찾을 수 없음
**해결**:
- 파일 경로 확인
- 파일 권한 확인
- ClassPath vs FileSystem 리소스 구분

#### 3. JobInstanceAlreadyCompleteException
```log
A job instance already exists and is complete
```
**원인**: 동일한 JobParameters로 완료된 Job 재실행
**해결**:
- JobParameters 변경 (예: timestamp 추가)
- RunIdIncrementer 사용

#### 4. DeadlockLoserDataAccessException
```log
Deadlock found when trying to get lock
```
**원인**: 병렬 처리 시 데이터베이스 락 충돌
**해결**:
- 트랜잭션 격리 수준 조정
- Chunk 크기 줄이기
- 파티션 수 줄이기

### 📊 성능 모니터링 포인트

#### 1. 처리 속도 모니터링
```java
@Component
public class PerformanceListener implements StepExecutionListener {
    
    @Override
    public void afterStep(StepExecution stepExecution) {
        long duration = stepExecution.getEndTime().getTime() 
                      - stepExecution.getStartTime().getTime();
        int itemCount = stepExecution.getReadCount();
        
        double itemsPerSecond = itemCount / (duration / 1000.0);
        
        System.out.printf("처리 속도: %.2f items/sec%n", itemsPerSecond);
    }
}
```

#### 2. 메모리 사용량 확인
```bash
# JVM 힙 메모리 모니터링
java -Xmx2g -XX:+PrintGCDetails -XX:+PrintGCTimeStamps \
     -jar batch-sample.jar
```

#### 3. 데이터베이스 연결 풀
```properties
# HikariCP 설정
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
```

---

## 실습 가이드

### 🎯 실습 1: 첫 번째 배치 Job 실행

**목표**: CSV 파일 처리 Job을 실행하고 결과 확인

#### Step 1: 프로젝트 빌드
```bash
cd batch-sample
./gradlew clean build
```

#### Step 2: CSV Job 실행
```bash
./gradlew bootRun
```

#### Step 3: 결과 확인
```bash
# 출력 파일 확인
ls -la output/
cat output/products_processed.csv

# 처리된 레코드 수 확인
wc -l output/products_processed.csv
```

**예상 결과**:
- products_processed.csv 파일 생성
- 30개 상품 데이터 처리 완료
- 각 상품에 할인율 적용됨

### 🎯 실습 2: 병렬 처리 성능 비교

**목표**: 순차 처리와 병렬 처리의 성능 차이 확인

#### Step 1: 순차 처리 실행
```bash
# application.properties 수정
spring.batch.job.names=csvProcessingJob

# 실행
time ./gradlew bootRun
```

#### Step 2: 병렬 처리 실행
```bash
# application.properties 수정
spring.batch.job.names=parallelJob

# 실행
time ./gradlew bootRun
```

#### Step 3: 결과 비교
```bash
# 파티션별 출력 파일 확인
ls -la output/products_partition_*.csv

# 처리 시간 비교
# 순차: ~5초
# 병렬: ~2초 (4개 스레드)
```

### 🎯 실습 3: 실패 처리 테스트

**목표**: Skip과 Retry 메커니즘 동작 확인

#### Step 1: 실패 Job 실행
```bash
./gradlew bootRun -PmainClass=com.task.batchsample.AllJobsRunner \
                  --args="faultTolerantJob"
```

#### Step 2: 로그 분석
```bash
# 로그에서 Skip 확인
grep "Skipping" logs/batch.log

# Retry 확인
grep "Retrying" logs/batch.log
```

#### Step 3: 메타데이터 조회
```sql
-- H2 Console 접속
-- http://localhost:8080/h2-console

-- Skip 수 확인
SELECT STEP_NAME, 
       READ_SKIP_COUNT,
       PROCESS_SKIP_COUNT,
       WRITE_SKIP_COUNT
FROM BATCH_STEP_EXECUTION
WHERE JOB_EXECUTION_ID = (
    SELECT MAX(JOB_EXECUTION_ID) 
    FROM BATCH_JOB_EXECUTION
);
```

### 🎯 실습 4: Job 재시작

**목표**: 실패한 Job을 재시작하여 완료

#### Step 1: Job 실패 시뮬레이션
```java
// FaultTolerantBatchJob.java 수정
// skipLimit을 0으로 변경하여 실패 유도
.skipLimit(0)
```

#### Step 2: Job 실행 (실패)
```bash
./gradlew bootRun --args="--job.name=faultTolerantJob"
# 중간에 실패함
```

#### Step 3: Job 재시작
```bash
# 동일한 JobParameters로 재실행
./gradlew bootRun --args="--job.name=faultTolerantJob --restart=true"
```

#### Step 4: 결과 확인
```sql
-- 재시작 이력 확인
SELECT JOB_INSTANCE_ID,
       JOB_EXECUTION_ID,
       STATUS,
       EXIT_CODE
FROM BATCH_JOB_EXECUTION
ORDER BY JOB_EXECUTION_ID DESC;
```

---

## Best Practices

### 📏 Chunk 크기 결정 방법

#### 고려 사항
1. **메모리 사용량**: Chunk 크기 × 아이템 크기
2. **트랜잭션 시간**: 너무 크면 락 시간 증가
3. **재시작 효율성**: 작을수록 재시작 지점 세밀

#### 권장 크기
| 데이터 유형 | Chunk 크기 | 이유 |
|-----------|-----------|------|
| 단순 레코드 | 100-1000 | 빠른 처리 |
| 복잡한 객체 | 10-100 | 메모리 관리 |
| 외부 API 호출 | 1-10 | 타임아웃 방지 |
| 대용량 파일 | 50-200 | 균형잡힌 처리 |

```java
// 동적 Chunk 크기 설정
@Bean
public Step dynamicChunkStep() {
    int chunkSize = calculateOptimalChunkSize();
    
    return stepBuilderFactory.get("dynamicChunkStep")
        .<Input, Output>chunk(chunkSize)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .build();
}

private int calculateOptimalChunkSize() {
    long availableMemory = Runtime.getRuntime().maxMemory();
    int itemSize = 1024; // 예상 아이템 크기 (bytes)
    int maxChunk = (int) (availableMemory * 0.1 / itemSize);
    
    return Math.min(maxChunk, 1000); // 최대 1000
}
```

### 🔄 트랜잭션 관리

#### 트랜잭션 경계 설정
```java
@Bean
public Step transactionalStep() {
    return stepBuilderFactory.get("transactionalStep")
        .<Input, Output>chunk(100)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .transactionManager(transactionManager())
        .transactionAttribute(
            DefaultTransactionAttribute.PROPAGATION_REQUIRED
        )
        .build();
}
```

#### 트랜잭션 격리 수준
```java
@Bean
public PlatformTransactionManager transactionManager() {
    JpaTransactionManager tm = new JpaTransactionManager();
    tm.setDefaultIsolationLevel(
        TransactionDefinition.ISOLATION_READ_COMMITTED
    );
    return tm;
}
```

### 🛡️ 오류 처리 전략

#### 1. Skip 전략
```java
// 비즈니스 예외는 Skip
.skip(BusinessException.class)
.skipLimit(100)

// 시스템 예외는 Skip하지 않음
.noSkip(SystemException.class)
```

#### 2. Retry 전략
```java
// 네트워크 오류는 재시도
.retry(NetworkException.class)
.retryLimit(3)
.backOffPolicy(exponentialBackOff())

// 지수 백오프
@Bean
public BackOffPolicy exponentialBackOff() {
    ExponentialBackOffPolicy policy = new ExponentialBackOffPolicy();
    policy.setInitialInterval(1000);
    policy.setMultiplier(2.0);
    policy.setMaxInterval(10000);
    return policy;
}
```

#### 3. 복합 전략
```java
@Bean
public Step robustStep() {
    return stepBuilderFactory.get("robustStep")
        .<Input, Output>chunk(100)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .faultTolerant()
        
        // Skip 설정
        .skip(ValidationException.class)
        .skipLimit(10)
        
        // Retry 설정
        .retry(NetworkException.class)
        .retryLimit(3)
        
        // 리스너
        .listener(skipListener())
        .listener(retryListener())
        
        .build();
}
```

### 🚀 성능 최적화

#### 1. 병렬 처리
```java
@Bean
public Step parallelStep() {
    return stepBuilderFactory.get("parallelStep")
        .<Input, Output>chunk(100)
        .reader(reader())
        .processor(processor())
        .writer(writer())
        .taskExecutor(taskExecutor())
        .throttleLimit(4) // 최대 4개 스레드
        .build();
}
```

#### 2. 페이징 Reader
```java
@Bean
public JdbcPagingItemReader<Product> pagingReader() {
    return new JdbcPagingItemReaderBuilder<Product>()
        .name("pagingReader")
        .dataSource(dataSource)
        .pageSize(1000) // 한 번에 1000개씩
        .queryProvider(queryProvider())
        .rowMapper(new ProductRowMapper())
        .build();
}
```

#### 3. 비동기 처리
```java
@Bean
public AsyncItemProcessor<Input, Output> asyncProcessor() {
    AsyncItemProcessor<Input, Output> processor = 
        new AsyncItemProcessor<>();
    processor.setDelegate(itemProcessor());
    processor.setTaskExecutor(taskExecutor());
    return processor;
}
```

---

## FAQ

### ❓ 자주 묻는 질문

#### Q1: Spring Batch와 Quartz의 차이점은?
**A**: Quartz는 스케줄러, Spring Batch는 배치 처리 프레임워크입니다.
- Quartz: 작업 스케줄링 (언제 실행?)
- Spring Batch: 배치 처리 (어떻게 처리?)
- 함께 사용 가능: Quartz로 Spring Batch Job 스케줄링

#### Q2: 메모리 부족 오류가 발생합니다
**A**: 다음을 확인하세요:
1. Chunk 크기 줄이기 (100 → 10)
2. JVM 힙 메모리 늘리기 (-Xmx4g)
3. Paging Reader 사용
4. 스트리밍 방식으로 변경

#### Q3: Job이 중복 실행됩니다
**A**: JobParameters에 고유값을 추가하세요:
```java
JobParameters params = new JobParametersBuilder()
    .addLong("time", System.currentTimeMillis())
    .toJobParameters();
```

#### Q4: 트랜잭션이 너무 오래 걸립니다
**A**: 
1. Chunk 크기 줄이기
2. 트랜잭션 격리 수준 낮추기
3. 인덱스 최적화
4. 배치 Insert/Update 사용

#### Q5: 재시작이 작동하지 않습니다
**A**: 
1. Job이 restartable인지 확인
2. JobRepository 데이터 확인
3. ExecutionContext 저장 여부 확인
4. Step의 allowStartIfComplete 설정 확인

#### Q6: 병렬 처리 시 데이터 중복이 발생합니다
**A**: 
1. 파티션 키가 겹치지 않는지 확인
2. 동시성 제어 추가
3. 트랜잭션 격리 수준 상향
4. Synchronized Writer 사용

#### Q7: 로그가 너무 많이 출력됩니다
**A**: application.properties에서 조정:
```properties
logging.level.org.springframework.batch=WARN
logging.level.com.task.batchsample=INFO
```

#### Q8: 특정 Step만 실행하고 싶습니다
**A**: Job을 조건부로 구성:
```java
.start(step1)
.next(decider)
.on("SKIP").to(step3)
.from(decider)
.on("*").to(step2)
```

---

## 참고 자료

### 📚 추가 학습 자료
- [Spring Batch 공식 문서](https://docs.spring.io/spring-batch/reference/)
- [Spring Batch 5.2 신규 기능](https://docs.spring.io/spring-batch/reference/whatsnew.html)
- [Spring Batch 샘플 프로젝트](https://github.com/spring-projects/spring-batch/tree/main/spring-batch-samples)

### 🛠️ 유용한 도구
- [H2 Console](http://localhost:8080/h2-console): 메타데이터 조회
- [Spring Batch Admin](https://github.com/spring-attic/spring-batch-admin): 관리 UI (deprecated)
- [Spring Cloud Data Flow](https://dataflow.spring.io/): 최신 관리 도구

### 💡 팁
- 개발 환경에서는 H2, 운영 환경에서는 MySQL/PostgreSQL 사용
- 큰 파일은 스트리밍 방식으로 처리
- 외부 시스템 연동 시 Circuit Breaker 패턴 적용
- 배치 실행 이력은 주기적으로 정리

---

## 프로젝트 기여

이 프로젝트는 Spring Batch 학습을 위한 오픈소스 프로젝트입니다.
- 버그 리포트: [GitHub Issues](https://github.com/your-repo/issues)
- 개선 제안: Pull Request 환영

---

*마지막 업데이트: 2024-01-09*