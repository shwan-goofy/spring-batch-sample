# 프로젝트의 목적
- 스프링 배치 최신 버전으로 학습 중
- 스프링 핵심 인터페이스 기반으로 시나리오를 만들어서 데모 프로젝트를 진행해보려고 함

# 요구사항
- "수업 자료" 를 바탕으로 빠트리는 내용 없이 예제 코드를 작성해 줘야 함
- 객체 지향적으로 코드가 작성되어있어야 함
- builder 기반으로 job, step , item 인터페이스들이 명시적으로 드러나야 함
- 단위 테스트가 가능하게 작성되어있어야 함
- rdb, db 등은 사용하지 말고, 인메모리 혹은 csv 파일 write i/o 만 으로 예제 수행
- 아이템에 대한 집계도 예제에 추가해주고, item repository 등 여러 지원 도구도 활용 사례 사용
- 각 클래스들에 대해서 batch 핵심 개념과 함께, 주석으로 수업 자료처럼 설명이 되어있어야 함
- "한다" 와 같은 간결한 말투만 사용하고, javadoc 스타일로 작성할 것
- 컴파일 에러가 발생하지 않아야 함
- 도커 파일 만들지 말 것
- 배치 파이프라인 시나리오를 README.md 를 생성하여 만들 것

# 수업 자료

## 🌱 Spring Batch 소개

기업 환경에서는 **대량 데이터를 주기적으로 자동 처리**해야 하는 요구가 빈번하다. 이 때 사용하는 것이 바로 **Batch 처리**이며, Spring Batch는 이를 위한 프레임워크다.

### ✅ 어떤 작업에 쓰는가?

Spring Batch는 아래와 같은 **대량 처리 작업**에 사용한다.

1. **대규모 정보의 자동 처리**
    - 예: 월말 정산, 고지서 발송, 자동 알림 등
    - 특징: 사용자 개입 없이 실행되며, 시간 기반으로 트리거된다.
2. **복잡한 비즈니스 로직의 반복 적용**
    - 예: 보험료 산정, 혜택 결정, 정기 요율 조정 등
    - 특징: 대량의 데이터셋을 기준으로 동일한 로직을 반복 수행한다.
3. **내부/외부 시스템과의 통합 처리**
    - 예: 타 시스템에서 전송된 파일을 파싱하여 DB에 반영
    - 특징: 검증, 변환, 트랜잭션 기반의 저장이 중요

이처럼 Spring Batch는 하루 수십억 건의 트랜잭션을 처리하는 **대규모 기업 환경에서 필수적**이다.

---

## 🧱 Spring Batch란?

Spring Batch는 다음과 같은 특징을 갖는 **경량화 배치 처리 프레임워크**다.

- Spring 기반으로 제작됨
    - 만약, 스프링이 기본 개발 스택이 아닌 조직일 수록 쓸 필요가 없는 도구겠구나… 생각했습니다.
- POJO(Plain Old Java Object) 스타일 개발 가능
- 확장성과 재사용성이 뛰어남
- 고성능 대량 처리에 적합

**주의**: Spring Batch는 **스케줄러가 아니다.**

Quartz, Control-M, AWS Step Functions 같은 스케줄러와 **연동**하여 사용한다.

---

## 🔁 Spring Batch의 주요 기능

| 기능 | 설명 |
| --- | --- |
| **로깅 & 트레이싱** | 처리 내역과 예외를 기록한다 |
| **트랜잭션 관리** | 데이터 일관성을 보장한다 |
| **Job 통계 & 리스타트** | 실패한 Job을 이어서 실행 가능 |
| **스킵 처리** | 특정 레코드 실패 시 건너뛰기 가능 |
| **리소스 관리** | 커넥션 풀, 파일 핸들 등을 효율적으로 관리 |
| **파티셔닝 / 멀티스레딩** | 성능 최적화를 위한 병렬 처리 지원 |

---

## 💡 적용 예시 ( 이후 나옴)

1. **단순 파일 → DB 저장**

```java
@Bean
public Job simpleJob(JobRepository jobRepository, Step step) {
    return new JobBuilder("simpleJob", jobRepository)
            .start(step)
            .build();
}

@Bean
public Step step(JobRepository jobRepository, PlatformTransactionManager txManager) {
    return new StepBuilder("fileToDbStep", jobRepository)
            .<String, Entity>chunk(100, txManager)
            .reader(fileReader())
            .processor(processor())
            .writer(jpaWriter()) // kakaoWriter implements ItemWriter { ... }
            .build();
}

```

1. **대용량 DB → DB 전환 (멀티스레드 처리)**

   `TaskExecutor`, `Partitioner` 등을 활용하여 병렬 처리할 수 있다.


---

## 🛠 Spring Batch는 언제 유용한가?

- 반복적이며 대량 데이터 처리 로직이 있을 때
- 실패 후 **재시작**이 중요한 배치 시스템이 필요할 때
- 트랜잭션 기반의 안전한 처리 필요
- 복잡한 데이터 처리 흐름(Job → Step → Tasklet or Chunk) 필요

---

## 🏗️ Spring Batch의 탄생 배경

### 📌 왜 필요한가?

웹 기반, 마이크로서비스 기반 아키텍처에는 많은 오픈소스 프레임워크가 존재한다. 하지만 **Java 기반 배치 처리**를 위한 **표준 아키텍처 프레임워크**는 부족했다.

이로 인해 많은 기업이 자체적으로 만든 **비표준 배치 솔루션**에 의존했고, 결과적으로 다음과 같은 문제를 겪었다:

- 유지보수 어려움
- 재사용 불가
- 아키텍처 품질 편차
- 비표준 코드의 확산

### 💡 누가 만들었는가?

이를 해결하기 위해 **SpringSource**(현재 VMware)와 **Accenture**가 협력하여 **Spring Batch**를 개발했다.

- **SpringSource**
    - Spring Framework의 제작사
    - 경량화, 생산성, POJO 중심 개발 경험 풍부
- **Accenture**
    - 글로벌 IT 컨설팅 기업
    - 수십 년간 메인프레임(COBOL) → UNIX(C++) → Java에 이르기까지 다양한 배치 아키텍처 경험 보유
    - 자체 개발했던 **배치 프레임워크 소스와 인력**을 Spring Batch에 기여함

이들은 수많은 고객사와의 실제 프로젝트 경험을 바탕으로 **현실적인 요구사항**을 반영했고, Spring의 철학에 부합하는 구조로 프레임워크를 설계했다.

---

## 🎯 목표

이 협업은 다음과 같은 목표를 가지고 있었다:

- 배치 처리를 위한 **표준 아키텍처와 API 제공**
- 기업이 **일관성 있게** 배치 애플리케이션을 개발할 수 있도록 함
- 민간 기업 및 정부 기관이 사용할 수 있는 **검증된 솔루션** 제공

---

## 🧩 정리

| 구분 | 내용 |
| --- | --- |
| 문제 | Java 배치 처리에 표준화된 아키텍처 부재 |
| 영향 | 기업마다 내부 커스텀 솔루션 남발 |
| 해결 | Accenture + SpringSource가 Spring Batch 공동 개발 |
| 강점 | 실제 기업 요구사항 기반, 검증된 아키텍처, Spring 생태계 통합 |

---

## 📚 사용 시나리오 (Usage Scenarios)

Spring Batch는 다음과 같은 기본 동작 패턴을 자동화한다:

1. **대량 데이터 읽기**
    - DB, 파일(csv, xml), 메시지 큐 등
2. **데이터 처리**
    - *변환, 계산, 필터링, 검증* 등
3. **수정된 데이터 저장(어디로 데이터를 보낼지)**
    - DB 저장, 파일 출력, 다른 시스템 전송 등

즉, **읽기 → 처리 → 쓰기** 과정을 반복하는 오프라인 대량 처리 작업에 적합하다.

---

## 🏢 비즈니스 시나리오 (Business Scenarios)

Spring Batch는 아래와 같은 실무 요구를 만족한다:

| 시나리오 | 설명 |
| --- | --- |
| **정기 커밋 처리** | 예: 100건 단위로 트랜잭션 커밋 |
| **병렬 처리** | 하나의 Job을 다수의 Thread나 Process로 나눠 실행 |
| **메시지 기반 처리** | MQ나 Kafka 같은 이벤트 기반 처리와 통합 가능 |
| **대규모 병렬 처리** | 수천만 건 이상의 데이터 처리 지원 |
| **실패 후 재시작** | Job 중단 시 중단 지점부터 이어서 실행 가능 |
| **순차적 Step 실행** | 여러 Step 간의 의존 관계 기반 실행 흐름 정의 가능 |
| **부분 처리 (스킵)** | 오류 발생한 레코드는 건너뛰고 계속 진행 가능 |
| **전체 배치 트랜잭션 처리** | 작은 단위 배치나 저장 프로시저 기반 처리에 적합 |

---

## 🎯 기술적 설계 목표 (Technical Objectives)

Spring Batch는 다음과 같은 **아키텍처 철학**을 따른다:

### ✅ 1. **Spring 프로그래밍 모델 사용**

- 개발자는 **비즈니스 로직**에 집중한다.
- 트랜잭션, 로깅, 재시작 처리 등 **인프라 로직은 프레임워크가 처리**한다.

### ✅ 2. **관심사의 명확한 분리**

| 영역 | 역할 |
| --- | --- |
| Infrastructure Layer | 트랜잭션, 리소스 관리 등 시스템 기반 서비스 (보통 spring 서버, domain 모듈 에서 개발한 것들…) |
| Execution Layer | Job, Step 실행 관리 |
| Application Layer | 비즈니스 처리 로직 담당 (`ItemReader`, `Processor`, `Writer`) |

### ✅ 3. **공통 실행 서비스 인터페이스 제공**

- `JobRepository`, `JobLauncher`, `JobExplorer`, `JobOperator` 등
    - 어떤 인터페이스를 (1) 언제 쓸지 (2) 어떻게 쓸지
- 모두 인터페이스 기반으로 제공되며, 필요 시 교체 가능

### ✅ 4. **기본 구현 제공**

- 대부분 기능은 설정만으로 바로 사용 가능
- XML 또는 Java 기반 설정 가능 (Java Config 방식 권장)

### ✅ 5. **확장성 확보**

- Spring DI, AOP를 통해 필요한 모든 레이어에서 **손쉬운 확장/교체** 가능

### ✅ 6. **단순한 배포 모델**

- Spring Batch는 **아키텍처 라이브러리(JAR)**와 **비즈니스 애플리케이션 코드**를 명확히 분리한다
- Maven 기반으로 쉽게 빌드 및 배포 가능

---

## 🧠 핵심 요약

- Spring Batch는 **기업 환경에 필요한 대량 처리 기능**을 풍부하게 지원한다
- **실패 복구, 병렬 처리, 스킵 처리** 등의 시나리오를 고려한 구조이다
- **Spring의 DI와 AOP를 적극 활용**하여 확장성과 유지보수성을 확보하였다

---

## 🏗 Spring Batch 아키텍처 구조

Spring Batch는 **3계층 구조**로 구성되어 있다:

```
┌────────────────────┐
│    Application     │ ← 개발자가 구현하는 영역
└────────────────────┘
┌────────────────────┐
│       Core         │ ← Job 실행과 제어를 담당
└────────────────────┘
┌────────────────────┐
│   Infrastructure   │ ← 공통 서비스 및 유틸 제공
└────────────────────┘

```

---

### 1️⃣ Application Layer

- **개발자가 구현하는 영역 (bean 으로 등록하는 영역)**
- 실제로 배치 처리를 구성하는 `Job`, `Step`, `Reader`, `Processor`, `Writer` 등이 위치한다.
- 비즈니스 로직을 포함한다.

예시:

```java
@Bean
public Job sampleJob(JobRepository jobRepository, Step sampleStep) {
    return new JobBuilder("sampleJob", jobRepository)
            .start(sampleStep)
            .build();
}

```

---

### 2️⃣ Core Layer (Batch Core)

- 배치 실행에 필요한 핵심 클래스를 포함한다
- 대표 컴포넌트:
    - `JobLauncher`: Job 실행 트리거
    - `Job`: 전체 작업 정의 (여러 step 의 묶음)
    - `Step`: 작업 단위 (하나의 job 에 대해서 가장 작은 작업 단위…JpaWriter…)
    - `JobRepository`: 실행 상태 저장
    - `JobParameters`: 실행 시 전달되는 파라미터

이 레이어는 개발자가 작성한 Job/Step을 **제어하고 관리하는 역할**을 한다.

---

### 3️⃣ Infrastructure Layer

- 공통 기능을 제공하는 기반 서비스 레이어 (repository사용하는 영역)
- 예시:
    - `ItemReader`, `ItemWriter`: 파일/DB 입출력 처리
    - `RetryTemplate`: 실패 재시도 로직 제공
    - 트랜잭션, 로그, 오류 처리 기능 포함
- **Core와 Application 양쪽에서 모두 사용**된다.

---

## 🔄 레이어 간 관계

| 레이어 | 주요 구성 | 사용하는 대상 |
| --- | --- | --- |
| Application | Reader/Writer/Processor, Job/Step 정의 | 개발자 |
| Core | JobLauncher, Job, Step | 프레임워크 |
| Infrastructure | Retry, ItemReader/Writer, 트랜잭션 | Core + Application 모두 |

---

## 🧩 핵심 요약

- Spring Batch는 **Application / Core / Infrastructure**의 3계층 구조로 설계되었다
- 개발자는 **Application 레이어에만 집중**하면 되고, 나머지는 Spring Batch가 처리한다
- 모든 구성 요소는 **Spring 기반 설정**으로 손쉽게 확장 가능하다

---

## 🧭 일반 배치 설계 원칙 (General Batch Principles)

### ✅ 1. **온라인과 배치 아키텍처는 서로 영향을 준다**

- 예: 같은 DB를 사용하므로 배치 Job의 I/O는 온라인 트랜잭션 성능에 영향을 준다
    - replication 을 잘 사용했는지 확인해라 (secondary db 를 사용하는게 좋을 것이다!!)
- **공통 모듈과 일관된 모델**을 사용하는 것이 유지보수에 유리하다

---

### ✅ 2. **단순하게 설계하라**

- 하나의 배치 Job에 **너무 많은 역할**을 담지 말 것
- 로직이 복잡하면 Step 또는 Job 단위로 분리한다
- 단일 책임 원칙(SRP)을 지켜야 재시작·에러 복구·테스트가 쉬워진다

---

### ✅ 3. **데이터는 가능한 한 가까운 곳에서 처리하라**

- **"데이터가 있는 곳에서 처리하라"**
    - 예: DB의 데이터를 다른 서버로 전송한 후 처리하는 대신, DB 근처에서 처리한다
- 네트워크 전송, 디스크 I/O는 성능 병목의 주 원인이다

---

### ✅ 4. **시스템 자원은 아껴 써라**

- 가능하면 **메모리 내 처리**를 우선 고려하라
- 외부 I/O(DB, 파일) 호출을 최소화하라

---

## 🔍 I/O 최적화 체크리스트

아래 네 가지는 흔한 성능 저하의 원인이다. 반드시 검토하라:

| 문제 유형 | 설명 |
| --- | --- |
| ❌ 반복 읽기 | 매 트랜잭션마다 동일한 마스터 데이터를 다시 읽는 경우 |
| ❌ 중복 읽기 | 이미 읽은 데이터를 동일 트랜잭션 내에서 또 읽는 경우 |
| ❌ 전체 스캔 | 인덱스를 사용하지 않고 테이블 전체를 스캔하는 SQL |
| ❌ 키 누락 | `WHERE`절에 인덱스 키 누락으로 쿼리 비효율 발생 |

---

## 🧠 효율적인 배치 설계 팁

- **한 번 처리한 데이터를 다시 처리하지 마라**
    - 예: 리포트용 합계가 필요하다면 처리 시점에 누적 합계값을 함께 저장한다
- **초기 메모리 할당을 넉넉하게 하라**
    - 배치 도중 메모리 재할당은 성능 저하와 GC 유발 가능

---

## 🔐 데이터 무결성과 검증

- 항상 **데이터가 망가졌다고 가정하라**
- 레코드 단위 유효성 검사, 누락 검출 로직을 포함하라
- **체크섬**을 활용하라
    - 예: Flat File의 Trailer에 총 레코드 수 및 합계값을 기록한다

---

## ⚙️ 운영 전 고려 사항

- **스트레스 테스트를 조기 수행**하라
    - 실제 데이터 양과 유사한 환경에서 테스트할 것
- **백업 전략을 세워라**
    - 특히 Flat File을 사용하는 경우, 파일 백업 로직과 복구 테스트를 자동화한다
    - 24/7 시스템에서는 Online과 Batch의 백업 전략이 다를 수 있으므로 구분 관리한다

---

## 🧩 요약

| 분류 | 핵심 지침 |
| --- | --- |
| 설계 | 단순하게, 책임 분리, 공통 구조 활용 |
| 성능 | 메모리 우선, 중복 I/O 제거, 인덱스 사용 |
| 검증 | 유효성 검사 필수, 체크섬/트레일러 활용 |
| 운영 | 조기 테스트, 백업 정책 명확화 |

---

## 🧱 배치 처리 전략 개요

배치 시스템은 일반적으로 다음을 포함한다:

- **기본 처리 블록 (building blocks)**
- **입력 유형별 처리 방식**
- **처리 전략 (전통적, 병렬, 파티셔닝 등)**

각 처리 단위는 **비즈니스 로직을 명확히 나누고**, Spring Batch의 `Step` 단위로 설계할 수 있다.

---

## 🔨 주요 배치 처리 유형 (Building Block 유형)

| 유형 | 설명 |
| --- | --- |
| **Conversion**  | 외부 시스템의 파일을 내부 표준 포맷으로 변환 |
| **Validation**  | 헤더/트레일러, 체크섬 등으로 데이터 유효성 검사 |
| **Extract**  | 조건에 따라 DB/파일에서 데이터 추출 후 출력 |
| **Extract/Update**  | 데이터 추출과 동시에 DB 갱신 수행 |
| **Processing/Updating**  | 비즈니스 로직 수행 후 DB 갱신 또는 출력 생성 |
| **Output/Format**  | 출력 포맷에 맞게 데이터를 재구성하여 생성 |

→ Spring Batch에서는 위 역할을 `Step`, `ItemReader`, `Processor`, `Writer` 조합으로 쉽게 구현할 수 있다.

---

## ⚙️ 유틸리티 Step 예시

| 유틸리티 | 설명 |
| --- | --- |
| **Sort** | 특정 필드를 기준으로 레코드 정렬 |
| **Split** | 필드 값에 따라 여러 파일로 분기 출력 |
| **Merge** | 여러 입력 파일을 하나로 병합 |

→ 대부분 OS 유틸리티 또는 별도 스텝에서 수행되며, Spring Batch에서도 Tasklet으로 구현 가능하다.

---

## 🔌 입력 소스에 따른 구분 (`ItemReader`)

| 유형 | 설명 |
| --- | --- |
| **DB 기반 (database-driven)** | DB 쿼리로부터 데이터를 읽고 처리 |
| **파일 기반 (file-driven)** | CSV, XML 등의 파일을 읽고 처리 |
| **메시지 기반 (message-driven)** | Kafka, JMS 등 큐에서 메시지를 읽고 처리 |

→ Spring Batch는 이 모든 입력 유형을 위한 `ItemReader` 구현체를 기본 제공한다.

---

## ⚙️ 배치 처리 전략 유형

다음은 구현 복잡도 순서대로 나열한 전략이다:

| 전략 | 설명 |
| --- | --- |
| ✅ **오프라인 배치** | 배치 전용 시간대(batch window) 동안 실행. 가장 단순 |
| ✅ **동시 처리** | 온라인 서비스와 동시에 실행되는 배치 |
| ✅ **병렬 Job 처리** | 서로 다른 여러 Job을 동시에 실행 |
| ✅ **파티셔닝 (Partitioning)** | 하나의 Job을 여러 파티션으로 나눠 병렬 실행 |
| ✅ **혼합 전략** | 위 전략들을 복합적으로 사용 |

---

### 🧠 전략 선택 시 고려 요소

- **전체 데이터 양**
- **온라인 시스템과의 충돌 가능성**
- **동시 실행 가능한 자원**
- **Batch window 존재 여부**
- **트랜잭션 커밋 주기 및 락 전략**

> 참고: 현대 시스템은 24/7 가동이 일반적이므로 명확한 배치 전용 시간대는 거의 존재하지 않는다.
>
>
> → 설계 초기부터 배치와 온라인이 **공존할 수 있도록 아키텍처를 고려**해야 한다.
>

---

## 🧩 요약

| 범주 | 요약 |
| --- | --- |
| 처리 유형 | 변환, 유효성 검증, 추출, 갱신, 출력 등으로 분리 |
| 처리 전략 | 오프라인 → 병렬 → 파티셔닝 등으로 점진적 고도화 |
| 설계 팁 | Step을 재사용 가능하도록 나누고, 전략에 따라 조합 |
| 주의점 | 데이터 일관성, 락 충돌, 자원 분산 고려 필수 |

---

## 🔒 배치 처리 시 Locking 전략

### 1️⃣ 단순 배치 처리 (Offline Batch in Batch Window)

- 온라인 사용자와 자원 충돌이 없는 경우
- Job 전체 실행 후 **단일 커밋** 가능
- **주의**: 초기에는 단순해도, 점차 Job이 커지고 복잡해질 수 있음

  → 항상 **부분 커밋, 재시작 가능성**을 염두에 두고 설계할 것


---

### 2️⃣ 온라인/동시 배치 처리 (Concurrent Batch or Online Processing)

- 온라인 사용자와 동시에 자원(파일, 테이블 등)을 공유
- 전략:
    - **짧은 시간 안에만 락을 점유**해야 함 (몇 초 이내)
    - **수 건 처리마다 커밋** (ex: 100건마다 커밋)
    - 락 충돌 시 **Retry 로직** 필수
    - **락 회피 전략** 필요: 논리적 락(logical lock)

### 🅰️ 낙관적 락 (Optimistic Locking)

- 충돌 가능성이 낮을 때 사용
- `timestamp` 컬럼을 기준으로 갱신 충돌 검출

```sql
UPDATE account
SET balance = ?, last_updated = CURRENT_TIMESTAMP
WHERE account_id = ? AND last_updated = ?

```

### 🅱️ 비관적 락 (Pessimistic Locking)

- 충돌 가능성이 높을 때 사용
- `lock_flag` 같은 컬럼 활용
- `SELECT FOR UPDATE` 등 사용
- 타임아웃 메커니즘과 연동 필요

---

## ⚠️ 단일 레코드 이상의 락

- 논리적으로 연결된 레코드 그룹이 있을 경우, **락 매니저**가 필요
- 락 매니저는 별도 테이블로 **락 상태, 점유 주체, 타임아웃 정보** 등을 관리함
- Spring에서는 이 역할을 `JobRepository`, `ExecutionContext`, 또는 **커스텀 테이블**로 설계 가능

---

## ⚙️ 병렬 처리 전략 (Parallel Processing)

- **여러 Job 또는 Step을 동시에 실행**하여 처리 시간 단축
- 전제 조건: 서로 다른 자원(DB 테이블, 파일 등)을 사용해야 충돌 없음

### 🎛 제어 테이블 (Control Table) 활용

- 공유 자원에 대해 사용 가능 여부 관리
- 자원명, 사용 여부, 마지막 사용자 등 컬럼 포함

```sql
| resource_name | in_use | updated_by |
|---------------|--------|------------|
| user_file     | true   | jobA       |

```

→ 병렬 Job은 이 테이블을 확인 후 실행 여부 판단

---

## 🧩 파티셔닝 전략 (Partitioning)

### 📌 목적

- 단일 Job이 처리해야 할 데이터 양이 방대할 때
- 입력 파일 또는 DB 데이터를 **분할**하여 동시에 실행

### 🛠 구현 방식 (Spring Batch 기준)

```java
@Bean
public Step partitionedStep(Step slaveStep, TaskExecutor executor) {
    return new StepBuilder("masterStep", jobRepository)
        .partitioner(slaveStep.getName(), partitioner())
        .step(slaveStep)
        .taskExecutor(executor) // 멀티스레드 처리
        .build();
}

```

---

### 4.1 📂 파티셔닝 방법

| 방법 | 설명 |
| --- | --- |
| **Fixed & Even 분할** | 레코드 수를 10등분, 각각의 Job에 처리 범위 지정 |
| **Range-Based Partitioning** | `id BETWEEN 1000 AND 1999` 식으로 범위 나눔 |
| **Hash-Based Partitioning** | 해시값 기준으로 데이터 나누기 |
| **Key-Based Routing** | 특정 필드 값에 따라 처리 대상 분기 |

> 💡 사전 정렬, 인덱스 활용, 데이터 균형 고려가 중요
>
>
> → Spring Batch는 `Partitioner`, `MultiResourceItemReader`, `JdbcPagingItemReader` 등으로 구현 가능
>

---

## 🧠 전략 선택 시 체크리스트

| 항목 | 고려 사항 |
| --- | --- |
| 데이터 양 | 수십만 ~ 수천만 건? |
| Job 실행 시간 | 수 시간 이상 소요되는가? |
| 온라인 사용자와 충돌 여부 | 실시간 DB 사용 중인가? |
| 데이터 분할 가능성 | 파티셔닝 가능한 필드가 존재하는가? |
| 커밋 전략 | 건 단위 커밋 가능한가? (chunking) |

---

## 🔚 요약

| 전략 | 설명 |
| --- | --- |
| **낙관적 락** | Timestamp로 충돌 탐지 (온라인에 적합) |
| **비관적 락** | Flag로 선점, 락 해제까지 블로킹 (배치에 적합) |
| **병렬 처리** | Job 또는 Step을 동시에 실행, 자원 충돌 주의 |
| **파티셔닝** | 하나의 Job을 N개로 분할, 병렬 실행 |
| **제어 테이블** | 자원 사용 상태를 기록하여 충돌 제어 |

---

## 🧩 파티셔닝 전략 요약

| 전략 | 장점 | 단점 |
| --- | --- | --- |
| 고정 범위 분할 | 단순하고 예측 가능 | 데이터 분포 불균형 시 성능 저하 |
| 키 컬럼 기준 분할 | 의미 있는 분할 기준 가능 | 재설정/리밸런싱 어려움 |
| View 분할 | DB 레벨 분리 가능 | 확장 시 View 재구성 필요 |
| 처리 상태 플래그 | 유연하고 동적 실행 가능 | 지속적인 업데이트로 인한 I/O 부담 |
| Flat 파일 추출 후 분할 | 시스템 자원 독립적 | 파일 처리 오버헤드 발생 |
| 해시 컬럼 추가 | 분산 및 리밸런싱 유연 | 설계·운영 복잡성 증가 |

---

## 1️⃣ 고정 범위 분할 (Fixed & Even Break-Up)

- 입력 데이터를 개수 기준으로 N등분
- 각 배치 인스턴스는 특정 범위만 처리

```java
// 예: id BETWEEN 1 AND 10000

```

> 📌 Preprocessing 필요, 범위 계산 오버헤드 존재
>

---

## 2️⃣ 키 컬럼 기준 분할 (Break Up by a Key Column)

- 예: 지역 코드(location_code), 고객 유형 등
- 방식 1: 키 값을 **정적 맵핑 테이블**로 관리
- 방식 2: 키 값의 범위 기준으로 나눔 (ex: 0000~0999)

```sql
SELECT * FROM orders WHERE location_code BETWEEN 0000 AND 0999

```

> ✔ 의미 있는 단위로 분할 가능
>
>
> ❌ 불균형한 데이터 분포 시 성능 불균형
>
> ❌ 새로운 키 추가 시 재설정 필요
>

---

## 3️⃣ View 기준 분할 (Breakup by Views)

- 각 인스턴스는 **하나의 View**를 통해 분할된 데이터만 조회
- 예: `orders_view_regionA`, `orders_view_regionB`

> ✔ DB 보안, 접근 제어와 연계 가능
>
>
> ❌ 유연하지 않음, View 수 증가 시 관리 어려움
>

---

## 4️⃣ 처리 상태 플래그 사용 (Processing Indicator)

- 입력 테이블에 `status` 컬럼 추가: `UNPROCESSED`, `IN_PROGRESS`, `COMPLETED`
- 실행 중인 인스턴스가 각 레코드를 Lock + 상태 업데이트

```sql
-- 처리 전
UPDATE records
SET status = 'IN_PROGRESS'
WHERE status = 'UNPROCESSED'
AND ROWNUM <= 1000

```

> ✔ 동적 병렬 처리 가능, 인스턴스 수와 무관
>
>
> ❌ I/O 증가, Index 필수
>
> 💡 Spring Batch에서는 `JdbcPagingItemReader` + `WHERE status = 'UNPROCESSED'`로 구현 가능
>

---

## 5️⃣ Flat File 추출 후 분할

- 입력 테이블을 Flat 파일로 추출 → 파일 분할 → 병렬 처리

```
split -l 100000 data.csv data_part_

```

> ✔ DB 부하 없이 처리 가능
>
>
> ❌ 파일 추출 및 분할 오버헤드
>
> ❌ 실시간성 떨어짐
>

---

## 6️⃣ 해시 컬럼 기반 분할 (Hashing Column)

- 테이블에 `partition_marker` 컬럼 추가

  → A, B, C 등으로 마킹


```sql
SELECT * FROM orders WHERE partition_marker = 'B'

```

- 신규 데이터가 많이 쌓이면, 재분배 Job을 통해 마커 재할당

```sql
UPDATE orders
SET partition_marker = 'C'
WHERE order_id IN (SELECT ... LIMIT 10000)

```

> ✔ 동적 리밸런싱 가능, 인스턴스 수 변경 용이
>
>
> ❌ 컬럼 관리 필요, 설계 복잡성 증가
>

---

## 🧠 전략 선택 기준

| 기준 | 고려 내용 |
| --- | --- |
| 데이터 분포 | 키 값이 균등한가? 쏠림 현상 있는가? |
| 인스턴스 수 | 고정된가? 변경 가능한가? |
| 유연성 | 실행 중 인스턴스 추가 가능한가? |
| 구현 복잡도 | Preprocessing, DB 변경 필요 여부 |
| 장애 대응 | 실패 시 Resume 처리 가능한가? |

---

## 🧩 정리

| 전략 유형 | Spring Batch 적용 포인트 |
| --- | --- |
| 고정/범위 기반 | `Partitioner`에서 범위 지정 |
| 키/해시 기반 | `JdbcPagingItemReader`에서 `WHERE partition_marker = ?` |
| 플래그 기반 | 상태값 기준으로 분할 + 병렬 처리 |
| View 기반 | Reader에서 `view` 별 Reader 구성 |
| Flat 파일 | `MultiResourceItemReader` 활용 |

---

## 🧱 4.2 데이터베이스 및 애플리케이션 설계 원칙

### 📌 중앙 파티션 테이블 (Partition Repository)

멀티 파티션 처리를 설계할 경우, 다음 정보를 담는 **중앙 파티션 테이블**이 필요하다.

| 컬럼 | 설명 |
| --- | --- |
| `program_id` | Job 또는 애플리케이션 ID |
| `partition_number` | 파티션 논리 ID |
| `key_column_low` | 이 파티션의 키 컬럼 범위 시작값 |
| `key_column_high` | 이 파티션의 키 컬럼 범위 끝값 |

> ✅ 정적 데이터로 유지
>
>
> ✅ **DBA가 관리**
>
> ✅ **Job 실행 전 파라미터로 로딩**하여 Reader/Writer에 범위 전달
>

예:

```sql
SELECT key_column_low, key_column_high
FROM partition_table
WHERE program_id = 'sales_job'
AND partition_number = :partitionId

```

### ✳ 처리 흐름 요약

1. **Control Tasklet**이 시작 시 `partitionId`, `programId`를 받아옴
2. 파티션 테이블에서 처리 범위 조회
3. 범위를 Reader에 전달하여 해당 데이터만 처리
4. Writer는 출력 시에도 파티션 번호를 함께 기록

---

## 🔒 4.3 데드락 최소화 전략

### 💥 데드락 위험 요소

- 로그 테이블, 컨트롤 테이블, 락 테이블 등의 **공용 리소스**
- 동일 인덱스나 동일 PK에 다수 프로세스가 접근

### ✅ 방지 방법

| 방법 | 설명 |
| --- | --- |
| 인덱스 설계 최적화 | 클러스터링 키 또는 파티션 키 활용 |
| 파티션 간 자원 충돌 제거 | 동일 테이블에 접근하지 않도록 데이터 분산 |
| 공통 테이블 사용 최소화 | 로그/제어 테이블도 파티션 별로 분리 고려 |
| `retry + wait` 구현 | 데드락 시 즉시 실패 대신 일정 시간 대기 후 재시도 |

예: Spring Batch에서 `RetryTemplate`을 통해 구현

```java
RetryTemplate retryTemplate = new RetryTemplate();
retryTemplate.execute(context -> {
    jdbcTemplate.update("...");
    return null;
});

```

> 💡 반드시 스트레스 테스트로 데드락, 핫스팟 검증 필요
>

---

## 🧩 4.4 파라미터 전달 및 유효성 검증

### 🎯 아키텍처가 해야 할 일

| 기능 | 설명 |
| --- | --- |
| 파라미터 로딩 | `program_id`, `partition_number` 기반으로 범위 조회 |
| 파라미터 검증 | 범위 누락, 중복, 비정상 데이터 검출 |
| 파라미터 전달 | Job 실행 시 Reader/Writer/Step에 전달 |

```java
ExecutionContext context = stepExecution.getExecutionContext();
String low = context.getString("key_column_low");
String high = context.getString("key_column_high");

```

---

## 🤔 병렬 처리 시 주의 사항

### ✔ 파티션 병합 여부

- 다음 Step으로 넘어가기 전에 **모든 파티션이 완료되어야 하는가?**
    - 예: 전체 데이터의 집계 결과가 필요한 경우

```java
.flow(parallelStep())
.next(consolidationStep()) // 파티션 처리 결과 병합

```

- 하나의 파티션이 실패했을 때,
    - 전체 Job을 실패 처리할지?
    - 실패한 파티션만 재시작할지?

> Spring Batch의 JobExecutionDecider 또는 JobOperator를 통해 제어 가능
>

---

## 🧠 요약

| 항목 | 핵심 내용 |
| --- | --- |
| 파티션 테이블 | 범위 관리, 애플리케이션 유연성 확보 |
| 데드락 방지 | 공용 리소스 최소화, 인덱스 최적화, Retry 도입 |
| 파라미터 전달 | ExecutionContext로 각 Step에 전달 |
| 검증 | 파티션 누락/중복/범위 충돌 방지 필수 |
| 병합 로직 | 전체 파티션 완료 후 다음 Step 실행 여부 설계 필요 |

---

## Spring Batch 5.2 신규 기능!!

- https://docs.spring.io/spring-batch/reference/whatsnew.html

---

## 🗂 Spring Batch의 도메인 언어란?

Spring Batch는 기존 배치 시스템(COBOL, JCL 등)에서 널리 사용된 **표준적 개념을 현대 자바 환경에 맞게 재구성**한 프레임워크다.

다음과 같은 특성을 갖는다:

- 명확한 **관심사 분리 (Separation of Concerns)**
- 각 기능은 **인터페이스로 추상화**
- **기본 구현체 제공** → 즉시 사용 가능
- 높은 **확장성** → 커스텀 구현도 쉽게 가능

---

## 🧭 Spring Batch의 기본 구성

```
Job
└── Step(s)
     └── ItemReader → ItemProcessor → ItemWriter

```

| 구성 요소 | 역할 |
| --- | --- |
| `Job` | 전체 배치 작업 단위, 여러 Step 포함 |
| `Step` | 하나의 처리 단계, Reader → Processor → Writer 흐름 포함 |
| `ItemReader` | 입력 데이터를 읽음 |
| `ItemProcessor` | 데이터 변환, 필터링 등 비즈니스 로직 |
| `ItemWriter` | 변환된 데이터를 출력(DB 저장, 파일 기록 등) |
| `JobLauncher` | Job을 실행하는 트리거 |
| `JobRepository` | Job의 실행 상태, 메타데이터 저장소 |

---

## 📦 Job: 배치 작업의 최상위 단위

- `Job`은 **여러 Step을 논리적으로 묶는 컨테이너**다
- 글로벌 속성(재시작 여부 등)을 설정할 수 있다

### Java 기반 Job 구성 예시

```java
@Bean
public Job footballJob(JobRepository jobRepository) {
    return new JobBuilder("footballJob", jobRepository)
            .start(playerLoad())             // 첫 번째 Step
            .next(gameLoad())               // 두 번째 Step
            .next(playerSummarization())    // 세 번째 Step
            .build();
}

```

### 주요 속성

| 속성 | 설명 |
| --- | --- |
| `name` | Job의 고유 이름 |
| `restartable` | 중단된 Job을 다시 실행할 수 있는지 여부 |
| `incrementer` | 동일 Job의 다중 실행 구분 ID를 생성 |
| `validator` | JobParameter 유효성 검사 설정 가능 |

> ✅ Spring에서는 SimpleJob 구현체로 기본 기능을 제공함
>

---

## 🧩 구성 요소 간 연계 흐름

```
[JobLauncher] → [Job] → [Step] → [Reader] → [Processor] → [Writer]
                               ↑                 ↓
                        ExecutionContext ← JobRepository

```

- `JobLauncher`: Job 실행 트리거
- `JobRepository`: 실행 이력과 상태를 저장
- `ExecutionContext`: Job/Step 간 파라미터 공유

---

## 🧠 구조적 강점

| 강점 | 설명 |
| --- | --- |
| **관심사 분리** | Reader/Processor/Writer로 역할이 명확히 분리됨 |
| **재사용성** | Reader/Writer는 다양한 Job에서 재사용 가능 |
| **확장성** | 인터페이스 기반 → 사용자 정의 구현체 작성 가능 |
| **상태 추적** | JobRepository가 실행 이력 및 실패 지점 관리 |

---

## 🧩 `JobInstance`: 논리적 Job 실행 단위

- `JobInstance`는 특정 Job의 **하나의 논리적 실행 단위**를 의미한다.
- 예: 하루 한 번 실행되는 `EndOfDay` Job이 있다면
    - `2025-07-22` 실행: JobInstance ①
    - `2025-07-23` 실행: JobInstance ②
- 하나의 JobInstance는 **여러 번 실행될 수 있다**

  → 실패 후 재시도한 실행도 모두 같은 JobInstance에 속한다


### 📌 정리

| 개념 | 설명 |
| --- | --- |
| `Job` | 전체 Job 정의 |
| `JobInstance` | Job + 고유 `JobParameters` 조합 |
| `JobExecution` | 실제 실행 시도 단위 (여러 개 가능) |

```
[ Job ]
  └── JobInstance (for 2025-07-22)
        └── JobExecution #1 (실패)
        └── JobExecution #2 (재실행 → 성공)

```

---

## 🎛 `JobParameters`: JobInstance를 식별하는 기준

- `JobParameters`는 **Job을 실행할 때 전달되는 키-값 쌍**이다
- JobParameters가 다르면 → **다른 JobInstance로 간주**
- 대표적인 사용 예:
    - 날짜 기준: `runDate=2025-07-22`
    - 특정 ID: `campaignId=1234`

```java
JobParameters jobParameters = new JobParametersBuilder()
    .addString("runDate", "2025-07-22")
    .toJobParameters();

```

### ✳ 동작 예시

```
Job: EndOfDay
JobParameter: runDate=2025-07-22 → JobInstance A
JobParameter: runDate=2025-07-23 → JobInstance B

```

→ **하나의 Job 정의로 여러 개의 JobInstance를 생성 가능**

---

## 💡 중요 개념: 동일 JobInstance vs 새 JobInstance

| 실행 방식 | 동작 설명 |
| --- | --- |
| **기존 JobInstance 사용** | 중단된 작업을 이어서 실행 (재시작) |
| **새로운 JobInstance** | 완전히 처음부터 실행 |

> Spring Batch는 기본적으로 같은 JobParameters로 같은 Job을 실행하면 중복 실행을 막는다.
>

```java
jobLauncher.run(myJob, jobParameters); // 동일 JobInstance 중복 실행 불가

```

→ 동일 JobParameters로 실행 시 이미 실행되었다면 `JobInstanceAlreadyCompleteException` 발생

---

## 🧠 고급 팁

### ✅ 선택적으로 JobInstance 식별에 포함되지 않는 파라미터 설정

```java
.addString("fileName", "data.csv", false) // 식별에 포함되지 않음

```

- 위처럼 `identify=false` 옵션을 주면 JobInstance 구분에는 사용되지 않지만, 내부 로직에서는 참조 가능하다

---

## 🧪 예제 요약

```java
@Bean
public Job importJob(JobRepository jobRepository, Step step) {
    return new JobBuilder("importJob", jobRepository)
            .start(step)
            .build();
}

```

```java
JobParameters parameters = new JobParametersBuilder()
    .addString("runDate", "2025-07-23")
    .toJobParameters();

jobLauncher.run(importJob, parameters); // JobInstance 생성 및 실행

```

---

## 📦 요약

| 개념 | 설명 |
| --- | --- |
| `JobInstance` | Job + JobParameters 조합으로 식별되는 논리적 실행 단위 |
| `JobExecution` | JobInstance의 실행 시도 (실패/성공 포함) |
| `JobParameters` | JobInstance 식별 기준이 되는 실행 파라미터 |

---

## 🧪 `JobExecution`: Job 실행 시도의 단위

- `JobExecution`은 **하나의 Job 실행 시도(run attempt)** 를 의미한다.
- 하나의 `JobInstance`에 대해 **여러 번의 실행 시도**(실패 → 재시도)를 가질 수 있다.
- 실행 상태, 예외, 시작/종료 시각, 결과 코드 등을 모두 담고 있다.

### 🔁 예시: EndOfDayJob

```
JobInstance: 2017-01-01 기준 실행
└── JobExecution #1 → 실패
└── JobExecution #2 → 재시작 → 성공

JobInstance: 2017-01-02 기준 실행
└── JobExecution #3 → 성공

```

---

## 🧩 주요 구성 요소 (JobExecution 속성)

| 속성 | 설명 |
| --- | --- |
| `status` | 실행 상태 (`STARTED`, `COMPLETED`, `FAILED` 등) |
| `startTime`, `endTime` | 시작 시각, 종료 시각 |
| `exitStatus` | 종료 코드 (성공, 실패, 사용자 정의 메시지 등) |
| `createTime` | JobExecution 객체가 처음 저장된 시각 |
| `lastUpdated` | 가장 최근 업데이트된 시각 |
| `executionContext` | Job 간 상태 공유를 위한 key-value 저장소 |
| `failureExceptions` | 실행 중 발생한 예외 목록 |

> 📌 status와 exitStatus는 가장 중요하며, 실패 여부 판단의 기준이 된다.
>

---

## 📊 Spring Batch 메타 테이블 연계

Spring Batch는 실행 정보를 내부적으로 다음 테이블에 저장한다:

| 테이블 | 역할 |
| --- | --- |
| `BATCH_JOB_INSTANCE` | Job + JobParameters 조합 |
| `BATCH_JOB_EXECUTION` | 각 Job 실행 시도에 대한 정보 |
| `BATCH_JOB_EXECUTION_PARAMS` | 실행 시 전달된 JobParameters |

### 🧾 실행 예시 (정리)

| JOB_EXEC_ID | JOB_INST_ID | START_TIME | END_TIME | STATUS |
| --- | --- | --- | --- | --- |
| 1 | 1 | 01-01 21:00 | 01-01 21:30 | FAILED |
| 2 | 1 | 01-02 21:00 | 01-02 21:30 | COMPLETED |
| 3 | 2 | 01-02 21:31 | 01-02 22:29 | COMPLETED |

---

## 🚨 중복 실행 방지

- 동일한 JobInstance가 이미 실행 중이면 `JobExecutionAlreadyRunningException` 발생
- → Spring Batch는 **하나의 JobInstance에 대해 동시 실행 방지**를 보장함

```java
// 동일 JobParameters로 이미 실행 중이라면 예외 발생
jobLauncher.run(endOfDayJob, jobParameters);

```

---

## 💡 JobExecution 활용 팁

| 목적 | 활용 방법 |
| --- | --- |
| 재시작 | 실패한 JobExecution의 상태에서 이어 실행 |
| 실행 추적 | `JobExplorer` 또는 DB를 통해 이력 조회 |
| 실패 원인 분석 | `failureExceptions` 조회 |
| 재시도 제어 | `RetryTemplate`이나 Step 수준에서 구현 가능 |
| 조건 분기 | `ExitStatus`에 따라 Step 흐름 제어 가능 |

---

## 🔄 상태 판단 기준 요약

| 상태 | 설명 |
| --- | --- |
| `STARTED` | Job이 실행 중 |
| `COMPLETED` | 정상 완료 |
| `FAILED` | 실패 |
| `STOPPED` | 수동 중단됨 |
| `ABANDONED` | 실패 후 더 이상 재시작 불가 상태로 표시 |

---

## 📦 요약

| 개념 | 설명 |
| --- | --- |
| `JobExecution` | Job 실행 시도 단위, 성공/실패 정보 포함 |
| `JobInstance` | 동일 Job + 동일 JobParameters 조합 |
| `JobExecution`은 여러 개일 수 있음 | 재시작/재실행 시 마다 새로운 Execution 생성 |
| 메타 테이블로 상태 추적 가능 | `BATCH_JOB_EXECUTION`, `BATCH_JOB_INSTANCE` 등 |

---

## 🧱 Step: 배치 작업의 기본 실행 단위

- `Step`은 **Job을 구성하는 하나의 단계**다.
- Job은 반드시 하나 이상의 Step으로 구성된다.
- Step은 다음 세 구성요소를 가질 수 있다:

```java
reader → processor → writer

```

> Step은 단순 파일 입력 → DB 저장일 수도 있고,
>
>
> 복잡한 비즈니스 로직을 포함한 처리 단계일 수도 있다.
>

---

## 🧪 StepExecution: Step 실행 시도 단위

- `StepExecution`은 하나의 Step 실행 시도를 나타낸다.
- `JobExecution`이 실행될 때, 각 Step마다 개별 `StepExecution`이 생성된다.
- `StepExecution`은 DB에 저장되어 **실패 시 재시작 기준**, **모니터링 대상**, **로그 분석 기준**이 된다.

### 주요 속성

| 속성 | 설명 |
| --- | --- |
| `status` | 실행 상태 (`STARTED`, `COMPLETED`, `FAILED`) |
| `startTime`, `endTime` | 실행 시간 |
| `exitStatus` | 종료 결과 코드 |
| `readCount`, `writeCount` | 읽은/쓴 건수 |
| `commitCount`, `rollbackCount` | 커밋/롤백 횟수 |
| `readSkipCount`, `processSkipCount`, `writeSkipCount` | 실패하여 건너뛴 횟수 |
| `filterCount` | Processor에서 걸러낸 건수 |
| `executionContext` | 상태 정보를 저장하는 key-value 공간 |

---

## 🧠 ExecutionContext: 상태 저장소

- `ExecutionContext`는 Step 또는 Job 실행 중 필요한 **상태 정보를 key-value로 저장**한다.
- 재시작 시 이전 상태에서 이어서 실행할 수 있도록 저장된다.
- 각 `StepExecution`, `JobExecution`에 각각 **하나의 ExecutionContext**가 존재한다.

### ✔ 재시작 예제

```java
if (executionContext.containsKey("lines.read")) {
    long lineCount = executionContext.getLong("lines.read");
    while (reader.getPosition() < lineCount) {
        reader.readLine(); // Skip until last position
    }
}

```

### ✔ 상태 저장 예제

```java
executionContext.putLong("lines.read", reader.getPosition());

```

> Spring Batch는 커밋 포인트마다 ExecutionContext를 자동 저장한다.
>

---

## 📊 테이블 예시

| 테이블 | 예시 값 | 설명 |
| --- | --- | --- |
| `BATCH_STEP_EXECUTION` | `loadData`, `FAILED` | 실패한 Step 기록 |
| `BATCH_STEP_EXECUTION_CONTEXT` | `{piece.count=40321}` | 처리한 라인 수 저장 |

---

## 📌 ExecutionContext 주의 사항

- 모든 값은 **`Serializable`** 해야 한다.
    - 그렇지 않으면 **재시작 불가**
- StepContext와 JobContext는 별개

```java
ExecutionContext ecStep = stepExecution.getExecutionContext();
ExecutionContext ecJob = jobExecution.getExecutionContext();

```

- 공유 key 공간 → key 충돌에 유의해야 한다.

---

## 🧩 실행 흐름 요약

```
JobExecution
 ├── StepExecution 1 (loadData)
 │    └── ExecutionContext 1 (lines.read = 40321)
 └── StepExecution 2 (summarize)
      └── ExecutionContext 2

```

> JobContext는 여러 StepContext 간에 공통으로 사용하는 값을 저장할 수 있다.
>

---

## 💡 활용 예

| 목적 | 사용 방식 |
| --- | --- |
| 재시작 시 마지막 읽은 위치 복원 | `lines.read` 저장 후 복원 |
| 처리 건수, 실패 건수 통계 | `processed.orders.count` 저장 |
| 중간 상태 스냅샷 | Job 중단 후 재개 시 복원용 |

---

## 📦 요약

| 개념 | 설명 |
| --- | --- |
| `Step` | Job을 구성하는 처리 단위 |
| `StepExecution` | Step 실행 시도 (실패/성공 모두 기록) |
| `ExecutionContext` | 실행 중 상태 정보 저장 공간 (재시작, 통계, 공유값 등) |
| 상태 저장 | 커밋 시 자동 저장됨, 직접 수정 가능 |
| 주의사항 | Serializable 필수, key 충돌 방지 필요 |

---

## 🗃️ `JobRepository`: 상태 저장소

- **Job, Step, Execution 상태를 DB에 저장**하는 저장소
- Spring Batch의 모든 실행 이력은 `JobRepository`를 통해 저장된다.
- 주요 역할:
    - `JobExecution` / `StepExecution` 객체 생성
    - 실행 상태 저장 및 갱신
    - 재시작 시 이전 상태 복원

### Java Config 예시

```java
@Configuration
@EnableBatchProcessing
public class BatchConfig {
    // JobRepository, JobLauncher 등 자동 구성됨
}

```

> 💡 @EnableBatchProcessing를 사용하면 Spring이 JobRepository, JobLauncher, JobExplorer 등을 자동으로 등록함
>

---

## 🚀 `JobLauncher`: Job 실행기

- `Job`을 실행하는 트리거 역할
- 파라미터를 받아 `JobExecution`을 생성하고 실행을 시작한다

### 인터페이스 정의

```java
public interface JobLauncher {
    JobExecution run(Job job, JobParameters params)
        throws JobExecutionAlreadyRunningException,
               JobRestartException,
               JobInstanceAlreadyCompleteException,
               JobParametersInvalidException;
}

```

### 실행 예시

```java
JobParameters params = new JobParametersBuilder()
    .addString("runDate", "2025-07-23")
    .toJobParameters();

jobLauncher.run(myJob, params);

```

---

## 📥 `ItemReader`: 입력 처리

- Step에서 **하나의 Item 단위로 데이터를 읽는 역할**
- 데이터 소스: 파일, DB, 큐, API 등

### 인터페이스 정의

```java
public interface ItemReader<T> {
    T read() throws Exception;
}

```

- `null`을 반환하면 **입력 종료**로 간주

> 예: FlatFileItemReader, JdbcCursorItemReader, JpaPagingItemReader 등
>

---

## 🔧 `ItemProcessor`: 비즈니스 로직 처리

- Reader에서 읽은 데이터를 **가공/검증/필터링**하는 역할
- `null` 반환 시 Writer로 전달되지 않음 → **필터 효과**

### 인터페이스 정의

```java
public interface ItemProcessor<I, O> {
    O process(I item) throws Exception;
}

```

> 💡 비즈니스 로직 위치로 활용됨
>
>
> ex: 금액 계산, 포맷 변환, 유효성 검증 등
>

---

## 📤 `ItemWriter`: 출력 처리

- Processor에서 나온 데이터를 **배치 단위로 출력**
- Writer는 한 번에 `List<T>` 형태로 여러 건 처리 가능

### 인터페이스 정의

```java
public interface ItemWriter<T> {
    void write(List<? extends T> items) throws Exception;
}

```

> 예: JdbcBatchItemWriter, JpaItemWriter, FlatFileItemWriter 등
>

---

## ⚙️ XML 기반 구성 (Batch Namespace)

Spring Batch는 XML 기반 설정도 지원한다.

```xml
<beans:beans xmlns="http://www.springframework.org/schema/batch"
             xmlns:beans="http://www.springframework.org/schema/beans"
             xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
             xsi:schemaLocation="
                http://www.springframework.org/schema/beans
                https://www.springframework.org/schema/beans/spring-beans.xsd
                http://www.springframework.org/schema/batch
                https://www.springframework.org/schema/batch/spring-batch.xsd">

    <job id="ioSampleJob">
        <step id="step1">
            <tasklet>
                <chunk reader="itemReader" writer="itemWriter" commit-interval="2"/>
            </tasklet>
        </step>
    </job>

</beans:beans>

```

> chunk는 Reader → Processor → Writer 구조로 데이터를 처리하며, commit-interval 단위로 트랜잭션 커밋한다.
>

---

## 🧠 요약

| 구성 요소 | 역할 |
| --- | --- |
| `JobRepository` | 실행 이력 저장, 상태 관리 |
| `JobLauncher` | Job 실행 트리거 |
| `ItemReader` | 입력 데이터 읽기 |
| `ItemProcessor` | 중간 처리 (검증, 필터 등) |
| `ItemWriter` | 출력 처리 (DB 저장, 파일 쓰기 등) |

---

## 🧱 Job 구성과 실행 흐름 요약

```
[JobLauncher] → run(Job, JobParameters)
     ↓
[JobRepository] → JobExecution 생성 및 상태 저장
     ↓
[Job] → 순차적으로 [Step] 실행
     ↓
[StepExecution], [ExecutionContext] 저장

```

---

## ⚙️ 1. Job 구성 (Java Config 방식)

Spring Batch는 Java 기반 구성 방식을 기본으로 지원한다.

다음은 하나의 `Job`과 `Step`을 구성하는 간단한 예시다:

```java
@Configuration
@RequiredArgsConstructor
public class BatchJobConfig {

    private final JobRepository jobRepository;

    @Bean
    public Job sampleJob(Step sampleStep) {
        return new JobBuilder("sampleJob", jobRepository)
                .start(sampleStep)
                .build();
    }

    @Bean
    public Step sampleStep(PlatformTransactionManager transactionManager) {
        return new StepBuilder("sampleStep", jobRepository)
                .<String, String>chunk(100, transactionManager)
                .reader(itemReader())
                .processor(itemProcessor())
                .writer(itemWriter())
                .build();
    }

    @Bean
    public ItemReader<String> itemReader() {
        return new FlatFileItemReaderBuilder<String>()
                .name("stringReader")
                .resource(new ClassPathResource("data.csv"))
                .lineMapper(new DefaultLineMapper<>())
                .build();
    }

    @Bean
    public ItemProcessor<String, String> itemProcessor() {
        return item -> item.toUpperCase(); // 단순 변환
    }

    @Bean
    public ItemWriter<String> itemWriter() {
        return items -> items.forEach(System.out::println);
    }
}

```

---

## 🗃️ 2. JobRepository 설정

`JobRepository`는 실행 상태, 로그, 실패 이력 등을 저장하는 구성 요소다.

Spring Boot에서는 `@EnableBatchProcessing`을 사용하면 자동 설정된다.

```java
@EnableBatchProcessing
@Configuration
public class BatchInfraConfig {
    // JobRepository 자동 주입
}

```

커스터마이징이 필요하면 `JobRepositoryFactoryBean`을 직접 설정할 수도 있다.

---

## 🚀 3. JobLauncher 설정

`JobLauncher`는 Job 실행을 트리거하는 구성 요소다.

```java
@Bean
public JobLauncher jobLauncher(JobRepository jobRepository) {
    SimpleJobLauncher launcher = new SimpleJobLauncher();
    launcher.setJobRepository(jobRepository);
    return launcher;
}

```

실행 시:

```java
JobParameters params = new JobParametersBuilder()
    .addString("runDate", "2025-07-23")
    .toJobParameters();

jobLauncher.run(sampleJob, params);

```

> 📌 동일 JobParameters로 실행 시 중복 방지를 위해 JobInstanceAlreadyCompleteException이 발생할 수 있음
>

---

## 📊 4. 고급 메타데이터 활용 (Advanced Metadata Usage)

Spring Batch는 다음과 같은 **자동 메타데이터 관리** 기능을 제공한다:

| 메타 정보 | 설명 |
| --- | --- |
| `BATCH_JOB_INSTANCE` | Job 정의 + 파라미터 조합 |
| `BATCH_JOB_EXECUTION` | Job 실행 시도 기록 |
| `BATCH_STEP_EXECUTION` | 각 Step 실행 정보 |
| `BATCH_EXECUTION_CONTEXT` | 상태 저장 (재시작, 통계 등) |

> Spring Boot 사용 시, 기본적으로 내장 DB(H2)가 설정되며, 운영 환경에서는 MySQL, PostgreSQL, Oracle 등과 연동 필요
>

---

## 🧠 실전 팁

| 상황 | 전략 |
| --- | --- |
| 반복 실행 가능한 Job | `RunIdIncrementer` 사용 → 매번 다른 JobParameters 생성 |
| 재시작 가능한 Job | `restartable(true)` 설정 및 ExecutionContext 활용 |
| Step 단위 분기 처리 | `Flow`, `JobExecutionDecider` 사용 |

---

## 🧩 요약

| 구성 요소 | 설명 |
| --- | --- |
| `Job` | Step으로 구성된 배치 작업 정의 |
| `JobRepository` | 실행 상태를 저장하는 핵심 저장소 |
| `JobLauncher` | Job 실행 트리거 |
| 실행 방식 | Java Config 방식 권장 |
| 메타데이터 저장 | 자동으로 DB 테이블에 기록됨 |
| 고급 설정 | 재시작, 파라미터 처리, 상태 복구 등 확장 가능 |

---

## ⚙️ 1. Job 구성 예시 (Java 기반)

```java
@Bean
public Job footballJob(JobRepository jobRepository) {
    return new JobBuilder("footballJob", jobRepository)
            .start(playerLoad())
            .next(gameLoad())
            .next(playerSummarization())
            .build();
}

```

- `start()` → 첫 번째 Step 지정
- `next()` → 이후 Step 연결

> Step은 별도로 Bean으로 정의되어 있어야 한다
>

---

## 🔁 2. 재시작 설정 (`restartable`)

Job은 기본적으로 실패 시 **재시작 가능**하다.

하지만 필요 시 아래와 같이 재시작을 **금지**할 수 있다:

```java
@Bean
public Job footballJob(JobRepository jobRepository) {
    return new JobBuilder("footballJob", jobRepository)
            .preventRestart()
            .start(playerLoad())
            .build();
}

```

- `preventRestart()` 사용 시

  → 동일 `JobInstance`로 다시 실행하면 `JobRestartException` 발생


### 예외 발생 예시

```java
job.setRestartable(false); // 명시적 금지

JobExecution first = jobRepository.createJobExecution(job, params); // OK
JobExecution second = jobRepository.createJobExecution(job, params); // ❌ 예외

```

---

## 🧭 3. Job 실행 리스너 (`JobExecutionListener`)

Job 전후로 이벤트를 받아 **로깅, 알림, 조건 처리** 등에 활용 가능

### 인터페이스 정의

```java
public interface JobExecutionListener {
    void beforeJob(JobExecution jobExecution);
    void afterJob(JobExecution jobExecution);
}

```

### 등록 방법 (Java)

```java
@Bean
public Job footballJob(JobRepository jobRepository) {
    return new JobBuilder("footballJob", jobRepository)
            .listener(sampleListener())
            .start(playerLoad())
            .build();
}

```

### 예시 구현

```java
@Bean
public JobExecutionListener sampleListener() {
    return new JobExecutionListener() {
        public void beforeJob(JobExecution jobExecution) {
            System.out.println(">>> Job 시작");
        }

        public void afterJob(JobExecution jobExecution) {
            if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
                System.out.println(">>> Job 성공 종료");
            } else {
                System.out.println(">>> Job 실패 종료");
            }
        }
    };
}

```

---

## 🧬 4. 부모 Job 상속 (XML 전용)

공통 리스너, 속성 등을 상속할 수 있는 추상 Job 정의가 가능하다.

```xml
<job id="baseJob" abstract="true">
    <listeners>
        <listener ref="listenerOne"/>
    </listeners>
</job>

<job id="job1" parent="baseJob">
    <step id="step1" parent="standaloneStep"/>
    <listeners merge="true">
        <listener ref="listenerTwo"/>
    </listeners>
</job>

```

- `abstract="true"` → 인스턴스화되지 않는 베이스 Job
- `merge="true"` → 리스너 리스트 병합

---

## ✅ 5. JobParameters 유효성 검사

Job 실행 시 필수 파라미터를 검증할 수 있다.

### 기본 제공 Validator 사용 예

```java
@Bean
public JobParametersValidator parametersValidator() {
    return new DefaultJobParametersValidator(
        new String[]{"fileName"}, // 필수 파라미터
        new String[]{"runDate"}   // 선택 파라미터
    );
}

```

### Job에 Validator 등록

```java
@Bean
public Job job1(JobRepository jobRepository) {
    return new JobBuilder("job1", jobRepository)
            .validator(parametersValidator())
            .start(step1())
            .build();
}

```

> 파라미터 누락 시 JobParametersInvalidException 발생
>

---

## 🧠 요약

| 항목 | 설명 |
| --- | --- |
| JobBuilder | Java 기반으로 Job 구성 |
| preventRestart() | Job 재시작 금지 |
| listener() | 실행 전후 콜백 처리 |
| parent="..." | XML 기반 구성 재사용 |
| validator() | 파라미터 유효성 검증 기능 |

---

## ✅ Spring Batch Java Configuration 구성 방식

Spring Batch는 두 가지 방식 중 **하나만 선택하여 사용**해야 한다:

| 방식 | 특징 |
| --- | --- |
| `@EnableBatchProcessing` | 선언적 설정 방식, 설정 간단 |
| `DefaultBatchConfiguration` 상속 | 프로그래밍 방식, 완전한 제어 가능 |

---

## 1️⃣ `@EnableBatchProcessing` 방식 (기본 설정 자동 등록)

### 💡 주요 기능

- 내부적으로 다음 Bean을 자동 등록한다:

| Bean 이름 | 설명 |
| --- | --- |
| `jobRepository` | Job 실행 이력 저장소 |
| `jobLauncher` | Job 실행기 |
| `jobExplorer` | Job/Step 상태 조회용 |
| `jobOperator` | 실행 제어 (중지, 재시작 등) |
| `jobRegistry` | Job 목록 레지스트리 |
| `stepScope`, `jobScope` | Scope 기반 Bean 지원 |

### 📄 예시 코드

```java
@Configuration
@EnableBatchProcessing(dataSourceRef = "batchDataSource", transactionManagerRef = "batchTransactionManager")
public class MyJobConfiguration {

    @Bean
    public DataSource batchDataSource() {
        return new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.HSQL)
                .addScript("/org/springframework/batch/core/schema-hsqldb.sql")
                .generateUniqueName(true)
                .build();
    }

    @Bean
    public PlatformTransactionManager batchTransactionManager(DataSource dataSource) {
        return new JdbcTransactionManager(dataSource);
    }

    @Bean
    public Job myJob(JobRepository jobRepository) {
        return new JobBuilder("myJob", jobRepository)
                .start(step1())
                .build();
    }

    @Bean
    public Step step1(JobRepository jobRepository, PlatformTransactionManager txManager) {
        return new StepBuilder("step1", jobRepository)
                .tasklet((contribution, context) -> {
                    System.out.println("Hello from step1");
                    return RepeatStatus.FINISHED;
                }, txManager)
                .build();
    }
}

```

---

## 2️⃣ `DefaultBatchConfiguration` 상속 방식 (Spring Batch 5.x 이상)

- Spring Batch 5부터 도입된 **프로그래밍 방식 구성 방법**
- `@EnableBatchProcessing` 없이도 **직접 Bean을 설정**할 수 있음
- 보다 세밀한 커스터마이징 가능 (예: Charset 설정 등)

### 📄 기본 사용 예시

```java
@Configuration
class MyJobConfiguration extends DefaultBatchConfiguration {

    @Bean
    public Job job(JobRepository jobRepository) {
        return new JobBuilder("job", jobRepository)
                .start(step1(jobRepository, getTransactionManager()))
                .build();
    }

    @Bean
    public Step step1(JobRepository jobRepository, PlatformTransactionManager txManager) {
        return new StepBuilder("step1", jobRepository)
                .tasklet((contribution, context) -> {
                    System.out.println("Step1 executed");
                    return RepeatStatus.FINISHED;
                }, txManager)
                .build();
    }

    // 예: Charset 커스터마이징
    @Override
    protected Charset getCharset() {
        return StandardCharsets.ISO_8859_1;
    }
}

```

---

## ⚠️ 주의: 두 방식을 **동시에 사용하면 안 된다**

```
✔ @EnableBatchProcessing           OR
✔ extends DefaultBatchConfiguration
✘ 둘 다 동시에 사용 ❌

```

---

## 🧠 요약

| 항목 | 설명 |
| --- | --- |
| `@EnableBatchProcessing` | 간편한 선언형 설정 방식, 대부분의 경우 충분 |
| `DefaultBatchConfiguration` | 완전 수동 제어, Spring Batch 5 이상 권장 방식 |
| 자동 생성 Bean | `JobRepository`, `JobLauncher`, `JobExplorer`, `JobOperator` 등 |
| DB, 트랜잭션 설정 | `dataSourceRef`, `transactionManagerRef`로 지정 가능 |
| Spring Boot 사용 시 | 대부분 자동 구성되며, 추가 설정 없이도 동작 가능 |

---

## 🗃️ JobRepository란?

- Spring Batch의 실행 이력을 저장하는 **메타데이터 저장소**
- 다음 정보들을 관리함:
    - `JobExecution`, `StepExecution`, `JobInstance`
    - `ExecutionContext`, `Failure Logs`
- 트랜잭션 기반으로 동작하며, **정확한 상태 저장과 복구**를 책임짐

---

## ⚙️ 기본 사용 방법: `@EnableBatchProcessing`

```java
@EnableBatchProcessing(
  dataSourceRef = "batchDataSource",
  transactionManagerRef = "batchTransactionManager",
  tablePrefix = "BATCH_",
  maxVarCharLength = 1000,
  isolationLevelForCreate = "SERIALIZABLE"
)
public class MyBatchConfig {
    // Job, Step 정의
}

```

### 속성 설명

| 속성 | 설명 |
| --- | --- |
| `dataSourceRef` | 사용할 DataSource 지정 |
| `transactionManagerRef` | 사용할 트랜잭션 관리자 지정 |
| `tablePrefix` | 메타데이터 테이블 접두어 설정 |
| `maxVarCharLength` | VARCHAR 길이 제한 조정 |
| `isolationLevelForCreate` | Job 생성 시 트랜잭션 격리 수준 |

> 기본 값: SERIALIZABLE (충돌 방지에 강함),
>
>
> 실무에서는 `REPEATABLE_READ` 또는 `READ_COMMITTED`도 자주 사용됨
>

---

## 🔐 트랜잭션 설정

`JobRepository`는 **반드시 트랜잭션으로 보호**되어야 한다.

그렇지 않으면 상태가 중간에 유실되어 **재시작 불가능**해질 수 있다.

### AOP 방식 수동 설정 예

```java
@Bean
public TransactionProxyFactoryBean jobRepositoryProxy() {
    TransactionProxyFactoryBean proxy = new TransactionProxyFactoryBean();
    proxy.setTransactionManager(transactionManager());
    proxy.setTarget(jobRepository());
    Properties txAttributes = new Properties();
    txAttributes.setProperty("*", "PROPAGATION_REQUIRED");
    proxy.setTransactionAttributes(txAttributes);
    return proxy;
}

```

---

## 🏷 테이블 접두어 변경

메타데이터 테이블의 접두어를 변경할 수 있다 (기본은 `BATCH_`).

```java
@EnableBatchProcessing(tablePrefix = "SYSTEM.TEST_")

```

→ `BATCH_JOB_EXECUTION` → `SYSTEM.TEST_JOB_EXECUTION`

> 📌 테이블명/컬럼명은 변경 불가
>
>
> 📌 접두어만 설정 가능
>

---

## 🛠 비표준 DB 사용 시

- Spring Batch는 일반적으로 **표준 RDBMS**(MySQL, PostgreSQL 등)을 지원함
- 비표준 DB를 사용할 경우 `JobRepositoryFactoryBean`을 직접 설정해야 함

```java
@Bean
public JobRepository jobRepository() throws Exception {
    JobRepositoryFactoryBean factory = new JobRepositoryFactoryBean();
    factory.setDataSource(dataSource);
    factory.setDatabaseType("db2"); // 또는 oracle, mysql, h2 등
    factory.setTransactionManager(transactionManager);
    return factory.getObject();
}

```

> 💡 필요한 경우 incrementerFactory도 커스터마이징해야 함
>

---

## ❗ 커스텀 DB 또는 NoSQL 사용 시

- RDBMS가 아닌 환경에서는 다음을 직접 구현해야 함:

```
JobInstanceDao
JobExecutionDao
StepExecutionDao
ExecutionContextDao

```

→ `SimpleJobRepository`에 수동으로 주입

---

## 📦 요약

| 항목 | 설명 |
| --- | --- |
| 역할 | Job/Step 실행 이력 저장, 상태 복구 지원 |
| 기본 구성 방식 | `@EnableBatchProcessing`로 자동 등록 |
| 트랜잭션 보장 | 반드시 `transactionManager`로 보호 |
| 격리 수준 | 기본: SERIALIZABLE → 변경 가능 |
| 접두어 설정 | `tablePrefix` 속성으로 변경 |
| 비표준 DB 지원 | `JobRepositoryFactoryBean` 사용하여 수동 설정 |

---

## 🚀 JobLauncher란?

- Spring Batch에서 **Job을 실행하는 인터페이스**
- 내부적으로 `JobRepository`를 통해 `JobExecution`을 생성하고, Job을 실행시킴

### 인터페이스 정의

```java
public interface JobLauncher {
    JobExecution run(Job job, JobParameters jobParameters)
        throws JobExecutionAlreadyRunningException,
               JobRestartException,
               JobInstanceAlreadyCompleteException,
               JobParametersInvalidException;
}

```

---

## ⚙️ 기본 구성: `TaskExecutorJobLauncher`

`JobLauncher`의 기본 구현체는 **`TaskExecutorJobLauncher`** 이다.

### ✅ 동기 실행 기본 예시 (스케줄러에서 사용 시)

```java
@Bean
public JobLauncher jobLauncher() throws Exception {
    TaskExecutorJobLauncher jobLauncher = new TaskExecutorJobLauncher();
    jobLauncher.setJobRepository(jobRepository());  // 필수 의존성
    jobLauncher.afterPropertiesSet();               // 초기화
    return jobLauncher;
}

```

> run() 호출 시 해당 Job이 동기적으로 실행됨 → 실행이 끝날 때까지 블로킹됨
>

---

## ⚙️ 비동기 실행: HTTP 요청 기반 처리용

HTTP 요청에서 직접 Job을 실행하는 경우, **비동기 실행 필수**

- 이유: 긴 시간 실행되는 배치 Job을 실행하는 동안 HTTP 응답을 기다리게 하면 안 됨
- 해결 방법: **비동기 TaskExecutor 주입**

```java
@Bean
public JobLauncher jobLauncher() {
    TaskExecutorJobLauncher jobLauncher = new TaskExecutorJobLauncher();
    jobLauncher.setJobRepository(jobRepository());
    jobLauncher.setTaskExecutor(new SimpleAsyncTaskExecutor()); // 비동기 실행
    jobLauncher.afterPropertiesSet();
    return jobLauncher;
}

```

### ✔ 사용 가능한 TaskExecutor 예시

| 구현체 | 특징 |
| --- | --- |
| `SimpleAsyncTaskExecutor` | 새 스레드로 실행 (가볍고 간단함) |
| `ThreadPoolTaskExecutor` | 쓰레드 풀 관리 가능 (운영 환경 추천) |
| `SyncTaskExecutor` | 동기 실행 (테스트용) |

---

## 🧠 동작 시퀀스 요약

### 동기 실행

```
[Caller] → JobLauncher.run() → Job → Step → 종료 → 결과 반환

```

### 비동기 실행

```
[Caller] → JobLauncher.run() → 새 스레드 시작 → 즉시 반환
                            ↘ Job → Step → 종료

```

> Spring Batch는 Job 자체의 실행은 Runnable 기반으로 TaskExecutor 위에서 수행된다.
>

---

## 📦 요약

| 항목 | 설명 |
| --- | --- |
| 기본 구현체 | `TaskExecutorJobLauncher` |
| 필수 구성 | `JobRepository` |
| 동기 실행 | 기본 설정 (스케줄러에서 사용 적합) |
| 비동기 실행 | HTTP 요청 또는 사용자 트리거 시 적합 |
| 실행 전략 설정 | `setTaskExecutor(...)`로 제어 가능 |

---

## 🚀 1. Job 실행 요건

Job 실행에 필요한 최소 요소:

- **Job**: 실행할 배치 작업 정의
- **JobLauncher**: Job 실행을 트리거하는 런처

> Spring Batch에서는 이 두 컴포넌트가 ApplicationContext 내에 있어야 한다
>

---

## 💻 2. 커맨드라인 실행 (CommandLineJobRunner)

### ✔ 개요

`CommandLineJobRunner`는 Spring Batch에서 제공하는 표준 메인 클래스다.

다음 역할을 수행한다:

1. `ApplicationContext` 로딩 (Java Config 또는 XML)
2. 커맨드라인 인자를 `JobParameters`로 파싱
3. Job 이름으로 Job 검색
4. JobLauncher를 통해 실행

### ✔ 실행 형식

```bash
java CommandLineJobRunner \
     <JobConfigClass or XML path> \
     <jobName> \
     param1=value1,param1Type,true \
     param2=value2,param2Type,false

```

### ✔ 예시

```bash
java CommandLineJobRunner io.spring.EndOfDayJobConfiguration endOfDay \
     schedule.date=2025-07-23,java.time.LocalDate,true \
     vendor.id=123,java.lang.Long,false

```

- **identifying=true** → JobInstance 구분에 사용됨
- **false** → 단순 파라미터용

> DefaultJobParametersConverter가 자동 파싱
>

---

## 🧪 실행 예제 (Java Config)

```java
@Configuration
@EnableBatchProcessing
public class EndOfDayJobConfiguration {

    @Bean
    public Job endOfDay(JobRepository jobRepository, Step step1) {
        return new JobBuilder("endOfDay", jobRepository)
                .start(step1)
                .build();
    }

    @Bean
    public Step step1(JobRepository jobRepository, PlatformTransactionManager txManager) {
        return new StepBuilder("step1", jobRepository)
                .tasklet((contribution, context) -> {
                    System.out.println("Processing...");
                    return RepeatStatus.FINISHED;
                }, txManager)
                .build();
    }
}

```

---

## 📥 3. 웹 컨테이너에서 실행 (HTTP 요청 기반)

### ✔ 비동기 실행 필수

웹 요청 기반 실행은 **비동기 JobLauncher** 설정이 필요하다.

동기 실행 시 요청이 블로킹됨 → 실서비스에서는 위험

### ✔ 비동기 JobLauncher 예시

```java
@Bean
public JobLauncher asyncJobLauncher() throws Exception {
    TaskExecutorJobLauncher jobLauncher = new TaskExecutorJobLauncher();
    jobLauncher.setJobRepository(jobRepository());
    jobLauncher.setTaskExecutor(new SimpleAsyncTaskExecutor());
    jobLauncher.afterPropertiesSet();
    return jobLauncher;
}

```

### ✔ Spring MVC Controller 예시

```java
@Controller
public class JobLauncherController {

    @Autowired
    JobLauncher jobLauncher;

    @Autowired
    Job job;

    @RequestMapping("/jobLauncher.html")
    public void handle() throws Exception {
        jobLauncher.run(job, new JobParameters());
    }
}

```

---

## ❌ 4. Exit 코드 처리 (스케줄러용)

스케줄러는 OS 프로세스의 **반환 코드(exit code)** 만 인식함

→ Spring Batch는 `ExitStatus`를 통해 **논리 상태 → 숫자 코드**로 변환함

### ✔ ExitCodeMapper 인터페이스

```java
public interface ExitCodeMapper {
    int intValue(String exitCode);
}

```

### ✔ 기본 구현: `SimpleJvmExitCodeMapper`

| ExitStatus | Exit Code |
| --- | --- |
| `"COMPLETED"` | `0` |
| `"FAILED"` | `1` |
| `"UNKNOWN"` 등 내부 오류 | `2` |

### ✔ 커스텀 ExitCodeMapper 등록

```java
@Bean
public ExitCodeMapper exitCodeMapper() {
    return exitCode -> switch (exitCode) {
        case "COMPLETED" -> 0;
        case "FAILED" -> 1;
        case "CUSTOM_WARNING" -> 4;
        default -> 2;
    };
}

```

> CommandLineJobRunner는 ApplicationContext 로딩 후 BeanFactory에서 이를 자동 주입함
>

---

## 📦 요약

| 항목 | 설명 |
| --- | --- |
| 실행 방식 | 커맨드라인 / HTTP 요청 (비동기) |
| 핵심 컴포넌트 | `Job`, `JobLauncher`, `JobRepository` |
| 커맨드라인 실행 | `CommandLineJobRunner` 사용 |
| JobParameter 처리 | `"key=value,type,isIdentifying"` 형식 |
| Exit Code 반환 | `ExitCodeMapper` 통해 스케줄러와 연동 |
| HTTP 요청 실행 | `SimpleAsyncTaskExecutor`로 비동기 처리 |

---

## 🧭 1. 메타데이터 컴포넌트 역할 비교

| 컴포넌트 | 역할 |
| --- | --- |
| `JobRepository` | Job/StepExecution의 CRUD 및 상태 저장 |
| `JobLauncher` | Job 실행 트리거 |
| `JobExplorer` | 실행 정보 조회 (Read-Only) |
| `JobRegistry` | 등록된 Job 인스턴스 검색 |
| `JobOperator` | Job 실행, 중단, 재시작, 파라미터 조회 등 운영 제어 |

---

## 🔍 2. JobExplorer: 실행 정보 조회

```java
public interface JobExplorer {
    List<JobInstance> getJobInstances(String jobName, int start, int count);
    Set<JobExecution> findRunningJobExecutions(String jobName);
    JobExecution getJobExecution(Long executionId);
    JobInstance getJobInstance(Long instanceId);
    StepExecution getStepExecution(Long jobExecutionId, Long stepExecutionId);
}

```

### Java 설정 예시

```java
@Bean
public JobExplorer jobExplorer() throws Exception {
    JobExplorerFactoryBean factoryBean = new JobExplorerFactoryBean();
    factoryBean.setDataSource(dataSource);
    factoryBean.setTablePrefix("BATCH_");  // 커스터마이징 가능
    return factoryBean.getObject();
}

```

---

## 📚 3. JobRegistry: Job 등록 및 조회

JobRegistry는 `jobName`으로 등록된 `Job` 객체를 찾아 실행하거나 조회할 수 있도록 도와준다.

```java
@Bean
public JobRegistry jobRegistry() {
    return new MapJobRegistry();
}

```

### 등록 방법

- `JobRegistryBeanPostProcessor` (v5.2까지, 이후 deprecated)
- `JobRegistrySmartInitializingSingleton` (권장)
- `AutomaticJobRegistrar` (다중 컨텍스트 등록용)

### SmartInitializingSingleton 예시

```java
@Bean
public JobRegistrySmartInitializingSingleton smartInitializer(JobRegistry jobRegistry) {
    return new JobRegistrySmartInitializingSingleton(jobRegistry);
}

```

---

## 🛠 4. JobOperator: 운영 제어 API

JobLauncher, JobRepository, JobExplorer, JobRegistry의 기능을 통합 제공

```java
public interface JobOperator {
    Long start(String jobName, String parameters);
    Long restart(long executionId);
    boolean stop(long executionId);
    String getSummary(long executionId);
    Set<Long> getRunningExecutions(String jobName);
    List<Long> getJobInstances(String jobName, int start, int count);
}

```

### 설정 예시

```java
@Bean
public SimpleJobOperator jobOperator(JobExplorer explorer, JobRepository repo,
                                     JobRegistry registry, JobLauncher launcher) {
    SimpleJobOperator operator = new SimpleJobOperator();
    operator.setJobExplorer(explorer);
    operator.setJobRepository(repo);
    operator.setJobRegistry(registry);
    operator.setJobLauncher(launcher);
    return operator;
}

```

---

## 🔁 5. JobParametersIncrementer: 자동 실행 인스턴스 생성

JobInstance 구분을 위한 JobParameters 증가 전략 지정

```java
public class SampleIncrementer implements JobParametersIncrementer {
    public JobParameters getNext(JobParameters parameters) {
        long id = parameters.getLong("run.id", 1L) + 1;
        return new JobParametersBuilder().addLong("run.id", id).toJobParameters();
    }
}

```

```java
@Bean
public Job job(JobRepository repo) {
    return new JobBuilder("myJob", repo)
            .incrementer(sampleIncrementer())
            .build();
}

```

---

## ⏹ 6. Job 중단과 상태 수동 변경

### ✔ JobOperator로 중단

```java
Set<Long> executions = jobOperator.getRunningExecutions("sampleJob");
jobOperator.stop(executions.iterator().next());

```

즉시 중단은 불가능하므로, **다음 커밋 타이밍**에서 `BatchStatus.STOPPED`로 마무리됨.

---

### ✔ ABANDONED 수동 설정

`FAILED`는 재시작 가능하지만 `ABANDONED`는 **리스타트 불가**

⇒ 수동으로 상태를 변경해야 함 (DB 직접 조작 or 메타데이터 API 사용)

> 서버 장애 등으로 중단된 Job의 재처리 여부는 전적으로 운영자 판단
>

---

## 🧾 요약

| 기능 | 도구 | 목적 |
| --- | --- | --- |
| 실행 이력/상태 조회 | `JobExplorer` | UI, 로그, API 등 조회 목적 |
| 등록 Job 관리 | `JobRegistry` | 동적 Job 찾기 |
| 운영 제어 | `JobOperator` | 시작, 중단, 재시작, 요약 등 |
| 자동 인스턴스 생성 | `JobParametersIncrementer` | run.id 등의 증가 전략 |
| Job 중단 | `stop()` | graceful stop 처리 |
| 실행 상태 강제 지정 | FAILED/ABANDONED | 수동 관리 필요 (운영자 판단) |

---

## 🔁 Chunk-oriented Processing (청크 지향 처리)

### 정의

하나의 트랜잭션 내에서 **N개의 아이템 단위로 읽고, 처리하고, 기록하는 구조**

```
[ItemReader] → [ItemProcessor] → [ItemWriter]  ← commit

```

### 구성 요소

- `ItemReader<T>`: 입력 소스에서 1개씩 읽음 (`null` 반환 시 종료)
- `ItemProcessor<T, R>`: 읽은 데이터를 가공/변환 (null 반환 시 필터링)
- `ItemWriter<R>`: 처리된 결과를 일괄 저장

### Java 설정 예시

```java
@Bean
public Step step1(JobRepository jobRepository,
                  PlatformTransactionManager transactionManager,
                  ItemReader<MyInput> reader,
                  ItemProcessor<MyInput, MyOutput> processor,
                  ItemWriter<MyOutput> writer) {

    return new StepBuilder("step1", jobRepository)
            .<MyInput, MyOutput>chunk(100, transactionManager)
            .reader(reader)
            .processor(processor)
            .writer(writer)
            .build();
}

```

> chunk(100) = commit 단위로 100개씩 처리
>

### 언제 사용하나?

- 데이터 양이 많고, **일괄성 + 성능**이 중요한 경우
- 트랜잭션 단위로 **정기적 커밋이 필요한 경우**
- `Restart`, `Skip`, `Retry` 정책 활용이 필요한 경우

---

## ⚙️ Tasklet 기반 처리

### 정의

단일 작업 단위(task)를 정의하는 인터페이스로, 반복/분할이 아닌 단순 로직 수행에 적합

```java
@Bean
public Step step2(JobRepository jobRepository,
                  PlatformTransactionManager transactionManager) {

    return new StepBuilder("step2", jobRepository)
            .tasklet((contribution, chunkContext) -> {
                // 단일 작업 로직 수행
                System.out.println("Executing simple tasklet");
                return RepeatStatus.FINISHED;
            }, transactionManager)
            .build();
}

```

### 특징

- 반복 구조 아님: `RepeatStatus.FINISHED` 반환 시 종료
- 파일 압축, FTP 업로드, DB truncate 등 **단일 목적 태스크**에 적합

### 언제 사용하나?

- 단순 처리, 반복 불필요한 작업 (예: 초기화, 정리 작업)
- `while` 루프 없는 논리적 단일 태스크

---

## 🔀 Step 흐름 제어

JobBuilder에서는 Step 간 조건 기반 흐름 제어도 가능

```java
jobBuilder.start(step1)
          .on("FAILED").to(errorHandlingStep)
          .from(step1).on("*").to(step2)
          .end();

```

- `.on("FAILED")`: 특정 ExitStatus에 따라 분기
- `.from(...).on("*")`: 그 외 모든 경우 처리
- `.end()`: 전체 Job 정의 마무리

---

## ⏱ Late Binding of Step Attributes

Job/Step 정의 시점과 실행 시점을 분리할 수 있다. 대표적으로 **속성 값은 실행 시점에 설정** 가능:

### 예시: SpEL을 통한 late binding

```xml
<step id="step1" xmlns="http://www.springframework.org/schema/batch"
      scope="step">
    <tasklet>
        <chunk reader="itemReader" writer="itemWriter" commit-interval="#{jobParameters['chunk.size']}"/>
    </tasklet>
</step>

```

이렇게 하면 `chunk.size` 파라미터는 실행 시점에 동적으로 지정할 수 있다.

---

## 🔚 요약

| 구분 | Chunk 방식 | Tasklet 방식 |
| --- | --- | --- |
| 단위 처리 | 읽기 → 처리 → 쓰기 | 단일 태스크 수행 |
| commit 제어 | commit-interval 설정 | 불가능 (직접 처리) |
| Restart 지원 | 자동 처리 | 직접 구현 |
| Skip/Retry | 기본 제공 | 직접 구현 |
| 사용 예 | 파일 → DB 마이그레이션 | 압축, 정리, 로그 출력 등 |

---

## [✅ 핵심 3대 인터페이스](https://docs.spring.io/spring-batch/reference/readers-and-writers/item-reader.html)

### 1. `ItemReader<T>`

- 하나의 아이템을 **읽어오는 역할**
- `read()` 메서드를 구현
- 더 이상 읽을 데이터가 없을 경우 `null` 반환

```java
public interface ItemReader<T> {
    T read() throws Exception;
}

```

---

### 2. `ItemProcessor<I, O>`

- 읽은 데이터를 가공, 필터링, 변환
- `null` 반환 시 필터 처리됨 (쓰기 생략)

```java
public interface ItemProcessor<I, O> {
    O process(I item) throws Exception;
}

```

---

### 3. `ItemWriter<T>`

- 하나 이상의 아이템을 **일괄로 쓰는 역할**
- 쓰기 실패 시 예외 발생 → 전체 chunk 롤백

```java
public interface ItemWriter<T> {
    void write(List<? extends T> items) throws Exception;
}

```

---

## 📚 ItemStream (상태 저장)

`ItemReader`나 `ItemWriter`가 **재시작 가능한 작업**을 하려면 `ItemStream` 인터페이스를 함께 구현해야 한다. 이 인터페이스는 **ExecutionContext와 상호작용하여 상태를 저장/복원**할 수 있도록 한다.

```java
public interface ItemStream {
    void open(ExecutionContext executionContext);
    void update(ExecutionContext executionContext);
    void close();
}

```

---

## 🔁 위임 패턴과 Step 내 등록

실제 구현 시, ItemReader나 Writer 내부에서 다른 Reader/Writer를 위임하거나 래핑하는 경우가 많다. 이 경우 **`Delegating` 또는 `Composite` 패턴**을 사용할 수 있다.

- `CompositeItemWriter`: 여러 writer를 순차 호출
- `SynchronizedItemStreamReader`: 병렬 실행 시 thread-safe 보장
- `Delegate` 필드를 통해 중첩 구성 가능

---

## 📄 Flat File 처리

- `FlatFileItemReader`: CSV, TSV, 고정 길이 텍스트 등
- `FlatFileItemWriter`: 라인별 텍스트 출력

```java
@Bean
public FlatFileItemReader<Customer> reader() {
    return new FlatFileItemReaderBuilder<Customer>()
        .name("customerItemReader")
        .resource(new ClassPathResource("customers.csv"))
        .delimited()
        .names("id", "name", "email")
        .targetType(Customer.class)
        .build();
}

```

---

## 🗂️ XML 처리

- `StaxEventItemReader`: XML → Object
- `StaxEventItemWriter`: Object → XML

XML 파서로 StAX 기반 사용. JAXB or XStream과 조합 가능.

---

## 🔶 JSON 처리

- `JsonItemReader`: JSON → Object
- `JsonItemWriter`: Object → JSON

Jackson 기반으로 구성 가능.

---

## 📁 Multi-file Input

- `MultiResourceItemReader`: 여러 파일을 순서대로 읽음

```java
@Bean
public MultiResourceItemReader<MyData> multiReader() {
    MultiResourceItemReader<MyData> reader = new MultiResourceItemReader<>();
    reader.setResources(resourceLoader.getResources("classpath*:input/*.csv"));
    reader.setDelegate(flatFileReader());
    return reader;
}

```

---

## 🛢️ Database 연동

- **Reader**:
    - `JdbcCursorItemReader`: 커서 기반
    - `JdbcPagingItemReader`: 페이징 기반
    - `JpaPagingItemReader`, `HibernateCursorItemReader` 등
- **Writer**:
    - `JdbcBatchItemWriter`
    - `JpaItemWriter`
    - `HibernateItemWriter`

---

## 🔁 기존 서비스 재사용

ItemReader/Writer는 기존 Repository, DAO, REST Client 등과도 쉽게 연동 가능.

→ 래퍼 클래스로 감싸서 `read()` / `write()`를 정의하면 됨.

---

## ⚠️ 상태 저장 방지

Step이 재시작 가능하지 않아도 되는 경우, `ItemStream`을 구현하지 않거나 `@StepScope` 없이 Singleton Bean으로 구성 가능.

---

## 🛠️ 커스텀 구현

Reader/Writer가 제공되는 기본 구현만으로 해결되지 않을 경우, 직접 구현하면 됨.

```java
public class MyReader implements ItemReader<MyData>, ItemStream {
    // 내부 상태 저장을 위한 필드
    private int index = 0;

    public MyData read() {
        // 데이터 읽기 로직
    }

    public void open(ExecutionContext ctx) { this.index = ctx.getInt("index", 0); }
    public void update(ExecutionContext ctx) { ctx.putInt("index", this.index); }
    public void close() { }
}

```

---

## 🧩 주요 구현체 목록 요약

| 타입 | 구현체 | 설명 |
| --- | --- | --- |
| Reader | `FlatFileItemReader` | 텍스트 기반 |
| Reader | `JdbcCursorItemReader` | 커서 기반 DB |
| Reader | `StaxEventItemReader` | XML 처리 |
| Reader | `JsonItemReader` | JSON 처리 |
| Writer | `FlatFileItemWriter` | 텍스트 파일 출력 |
| Writer | `JdbcBatchItemWriter` | JDBC 일괄 쓰기 |
| Writer | `JpaItemWriter` | JPA를 통한 DB 저장 |

---

## ✅ 기본 개념: `ItemProcessor<I, O>`

```java
public interface ItemProcessor<I, O> {
    O process(I item) throws Exception;
}

```

- 입력(`I`) → 변환 → 출력(`O`)
- 변환 도중 예외 발생 시: **skip 처리**
- `null` 반환 시: **filter 처리** (Writer로 전달되지 않음)

---

## 🧠 적용 예시: 변환

```java
public class Foo {}
public class Bar {
    public Bar(Foo foo) {}
}

public class FooToBarProcessor implements ItemProcessor<Foo, Bar> {
    public Bar process(Foo foo) {
        return new Bar(foo);
    }
}

```

---

## 🔁 `CompositeItemProcessor`로 다단계 처리

다수의 `ItemProcessor`를 순차 적용할 수 있다.

```java
@Bean
public CompositeItemProcessor<Foo, Foobar> compositeProcessor() {
    CompositeItemProcessor<Foo, Foobar> processor = new CompositeItemProcessor<>();
    processor.setDelegates(List.of(new FooToBarProcessor(), new BarToFoobarProcessor()));
    return processor;
}

```

---

## 🧹 Filtering (null 반환)

```java
public class FilterProcessor implements ItemProcessor<MyItem, MyItem> {
    public MyItem process(MyItem item) {
        if (item.getType().equals("DELETE")) {
            return null; // 필터링 (Writer로 전달되지 않음)
        }
        return item;
    }
}

```

**✅ 용도 구분**

| 처리 방식 | 의도 | 방법 |
| --- | --- | --- |
| Filter | 유효하지만 쓰지 않음 | `return null` |
| Skip | 유효하지 않음 (예외 발생) | `throw Exception` |

---

## ✅ 유효성 검사 (`Validator<T>`)

```java
public interface Validator<T> {
    void validate(T value) throws ValidationException;
}

```

**예시: 음수 나이 거부**

```java
public class PersonValidator implements Validator<Person> {
    public void validate(Person person) {
        if (person.getAge() < 0) {
            throw new ValidationException("Invalid age");
        }
    }
}

```

`ValidatingItemProcessor`에 등록:

```java
@Bean
public ValidatingItemProcessor<Person> processor() {
    ValidatingItemProcessor<Person> processor = new ValidatingItemProcessor<>();
    processor.setValidator(new PersonValidator());
    return processor;
}

```

---

## 🧾 Bean Validation 기반 검증 (JSR-303)

```java
class Person {
    @NotEmpty
    private String name;
}

```

```java
@Bean
public BeanValidatingItemProcessor<Person> beanValidatingProcessor() {
    BeanValidatingItemProcessor<Person> processor = new BeanValidatingItemProcessor<>();
    processor.setFilter(true); // 실패 시 null 처리 (skip 아님)
    return processor;
}

```

---

## 🔁 `ItemWriter` 래핑: 비즈니스 로직 주입

```java
public class CompositeItemWriter<T> implements ItemWriter<T> {
    private ItemWriter<T> delegate;

    public void write(Chunk<? extends T> items) {
        // 비즈니스 로직
        delegate.write(items);
    }
}

```

---

## ⚠️ Fault Tolerance (Idempotency 요구)

`skip`, `retry` 기능이 활성화된 경우, 동일 item이 **여러 번 process()** 될 수 있다. 따라서 Processor는 **순수 함수(idempotent)** 로 작성되어야 한다.

**Bad 예:**

```java
public class SideEffectProcessor implements ItemProcessor<Order, Order> {
    public Order process(Order order) {
        // DB에 저장 ← ❌ Side effect 발생
        return order;
    }
}

```

**Good 예:**

```java
public class MappingProcessor implements ItemProcessor<Order, MappedOrder> {
    public MappedOrder process(Order order) {
        return new MappedOrder(order); // 입력 변경 없음
    }
}

```

---

## 🧩 정리

| 항목 | 설명 |
| --- | --- |
| `ItemProcessor` | Reader → Writer 사이 변환 |
| `CompositeItemProcessor` | 여러 Processor 연결 |
| `null` 반환 | 필터링 |
| 예외 발생 | skip 대상 |
| `Validator` 인터페이스 | 유효성 검사 |
| `BeanValidatingItemProcessor` | JSR-303 기반 |
| Idempotency 요구 | Fault-tolerant 상황 대응 |

---

## ✅ 병렬 처리 개요

- 병렬처리를 고려하기 전, **단일 프로세스 / 단일 쓰레드**로도 충분한지 먼저 확인할 것
- 필요 시 Spring Batch는 다음 네 가지 병렬 처리 모델을 제공한다:

| 처리 방식 | 구성 | 설명 |
| --- | --- | --- |
| Multi-threaded Step | 단일 프로세스 | Step 내 Chunk를 병렬로 처리 |
| Parallel Steps | 단일 프로세스 | Step 자체를 병렬로 실행 |
| Remote Chunking | 다중 프로세스 | Reader만 로컬, Processor/Writer는 원격 |
| Partitioning | 단일 또는 다중 프로세스 | 동일 Step의 인스턴스를 병렬 분산 |

---

## 1️⃣ Multi-threaded Step

**Step 내부의 Chunk 단위 처리를 다중 쓰레드로 수행**

```java
@Bean
public Step step(TaskExecutor taskExecutor, JobRepository jobRepository, PlatformTransactionManager txManager) {
	return new StepBuilder("multiThreadedStep", jobRepository)
		.<String, String>chunk(10, txManager)
		.reader(itemReader())
		.writer(itemWriter())
		.taskExecutor(taskExecutor)
		.build();
}

```

- `SimpleAsyncTaskExecutor` 사용 가능
- `throttleLimit`는 5.0에서 deprecated됨 → 직접 `RepeatOperations` 구현 필요
- 대부분의 기본 `ItemReader`, `ItemWriter`는 **Thread-Safe 하지 않음**

  → `SynchronizedItemStreamReader` 등으로 감싸야 함


---

## 2️⃣ Parallel Steps

**여러 Step을 동시에 실행**

```java
@Bean
public Job parallelStepsJob(JobRepository jobRepository) {
    return new JobBuilder("parallelStepsJob", jobRepository)
        .start(splitFlow())
        .next(step4())
        .build()
        .build();
}

@Bean
public Flow splitFlow() {
    return new FlowBuilder<SimpleFlow>("splitFlow")
        .split(taskExecutor())
        .add(flow1(), flow2())
        .build();
}

@Bean
public Flow flow1() {
    return new FlowBuilder<SimpleFlow>("flow1")
        .start(step1())
        .next(step2())
        .build();
}

@Bean
public Flow flow2() {
    return new FlowBuilder<SimpleFlow>("flow2")
        .start(step3())
        .build();
}

```

- Step 간 책임이 명확히 분리되어야 함
- 병렬 실행 후 `exitStatus` 병합됨

---

## 3️⃣ Remote Chunking

**Reader는 로컬, Processor/Writer는 원격 작업자에게 위임**

### 구성

- **Manager**: Reader 및 Chunk 전송
- **Worker**: Processor + Writer 실행
- 메시지 큐 (예: JMS) 등을 통해 Chunk 전송

> 복잡하지만, 확장성과 부하 분산에 유리
>
>
> `ChunkProcessor`, `MessageListener` 기반 구성 필요
>

---

## 4️⃣ Partitioning

**Step을 여러 개의 Sub-Step으로 나누어 병렬 실행**

```java
@Bean
public Step partitionedStepManager(JobRepository jobRepository) {
    return new StepBuilder("step1.manager", jobRepository)
        .partitioner("step1", partitioner())      // Partitioner 설정
        .partitionHandler(partitionHandler())    // Handler 설정
        .build();
}

```

### 구성 요소

| 구성 요소 | 설명 |
| --- | --- |
| `Partitioner` | 입력 데이터 분할 및 `ExecutionContext` 생성 |
| `PartitionHandler` | Worker Step에게 작업 분배 |
| `TaskExecutorPartitionHandler` | 로컬 Thread 기반 병렬 처리 지원 |
| `gridSize` | 병렬 Step 수 제어 (Thread 수와 매칭) |

### `Partitioner` 예시

```java
public class FilePartitioner implements Partitioner {
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> partitions = new HashMap<>();
        for (int i = 0; i < gridSize; i++) {
            ExecutionContext context = new ExecutionContext();
            context.put("fileName", "/data/part" + i + ".csv");
            partitions.put("step:partition" + i, context);
        }
        return partitions;
    }
}

```

---

## 🔗 Input Binding (Late Binding)

Partitioner로 넘긴 값은 Step 내부에서 `#{stepExecutionContext['key']}` 로 바인딩 가능

```java
@Bean
@StepScope
public FlatFileItemReader<String> reader(
    @Value("#{stepExecutionContext['fileName']}") String fileName) {

    return new FlatFileItemReaderBuilder<String>()
        .name("reader")
        .resource(new FileSystemResource(fileName))
        .lineMapper(lineMapper())
        .build();
}

```

---

## 🧩 정리

| 전략 | 병렬 단위 | 주 사용 시점 |
| --- | --- | --- |
| Multi-threaded Step | Chunk | 단일 Step 성능 향상 |
| Parallel Steps | Step | 독립적인 Step 병렬화 |
| Remote Chunking | Processor/Writer | I/O 병렬화, 확장성 중시 |
| Partitioning | Step + ExecutionContext | 데이터 분할이 명확할 때 |

---

## ✅ 핵심 인터페이스

### `RepeatOperations`

```java
public interface RepeatOperations {
    RepeatStatus iterate(RepeatCallback callback) throws RepeatException;
}

```

- 반복 동작을 추상화한 인터페이스
- 반복 대상인 로직은 `RepeatCallback`으로 전달

---

### `RepeatCallback`

```java
public interface RepeatCallback {
    RepeatStatus doInIteration(RepeatContext context) throws Exception;
}

```

- `RepeatTemplate` 내에서 반복 실행되는 콜백
- `RepeatStatus.CONTINUABLE` 또는 `FINISHED` 반환

---

## ✅ `RepeatTemplate` 예제

```java
RepeatTemplate template = new RepeatTemplate();
template.setCompletionPolicy(new SimpleCompletionPolicy(2));

template.iterate(context -> {
    // 반복할 로직
    System.out.println("processing");
    return RepeatStatus.CONTINUABLE;
});

```

- **2번 반복** 후 종료
- `RepeatStatus.FINISHED` 반환 시 즉시 종료

---

## ✅ `RepeatContext`

- 반복 중 유지되는 **컨텍스트 상태**를 담는 객체
- `Map`처럼 데이터 저장 가능
- 중첩 반복의 경우 부모 컨텍스트 참조 가능

---

## ✅ `RepeatStatus`

| 값 | 설명 |
| --- | --- |
| `CONTINUABLE` | 반복 계속 |
| `FINISHED` | 반복 종료 |
- `RepeatStatus.and()`로 논리 AND 연산 가능

---

## ✅ CompletionPolicy

반복 종료를 판단하는 정책 객체

### 내장 구현체

| 구현체 | 설명 |
| --- | --- |
| `SimpleCompletionPolicy(n)` | `n`회 반복 시 종료 |
| `TimeoutTerminationPolicy(ms)` | 일정 시간 경과 시 종료 |
| `CompositeCompletionPolicy` | 여러 정책 조합 가능 |

---

## ✅ ExceptionHandler

```java
public interface ExceptionHandler {
    void handleException(RepeatContext context, Throwable throwable) throws Throwable;
}

```

- 반복 도중 예외 발생 시, 예외 허용 여부를 결정
- Spring 기본 구현체:
    - `SimpleLimitExceptionHandler`: 특정 예외를 정해진 횟수까지 무시
    - `RethrowOnThresholdExceptionHandler`: 임계치 이상 시 예외 재발생

---

## ✅ Listener

### `RepeatListener`

```java
public interface RepeatListener {
    void open(RepeatContext context);
    void before(RepeatContext context);
    void after(RepeatContext context, RepeatStatus result);
    void onError(RepeatContext context, Throwable e);
    void close(RepeatContext context);
}

```

- 반복 전체 및 각 반복 단계에서 콜백 제공
- `open/close`는 전체 반복 전/후에 호출
- 여러 리스너가 등록되면 순차적(before) + 역순(after, onError) 호출

---

## ✅ 병렬 처리

### `TaskExecutorRepeatTemplate`

- `RepeatCallback`을 병렬로 실행하는 `RepeatTemplate` 구현체
- 내부적으로 `TaskExecutor` 사용
- 기본은 `SynchronousTaskExecutor` (동기 실행)

```java
TaskExecutorRepeatTemplate template = new TaskExecutorRepeatTemplate();
template.setTaskExecutor(new SimpleAsyncTaskExecutor());

```

---

## ✅ 선언적 반복 (AOP)

- 메서드 반복을 자동으로 감싸는 AOP `Interceptor` 제공
- 반환값이 `null`이 될 때 종료, 그 외엔 계속 반복

```java
@Bean
public MyService myService() {
	ProxyFactory factory = new ProxyFactory(new MyService());
	RepeatOperationsInterceptor interceptor = new RepeatOperationsInterceptor();
	factory.addAdvisor(new DefaultPointcutAdvisor(
		new JdkRegexpMethodPointcut() {{
			setPatterns(".*processMessage.*");
		}},
		interceptor
	));
	return (MyService) factory.getProxy();
}

```

---

## 🧩 정리

| 구성 요소 | 역할 |
| --- | --- |
| `RepeatTemplate` | 반복 실행기 |
| `RepeatCallback` | 반복 대상 로직 |
| `CompletionPolicy` | 종료 조건 정의 |
| `ExceptionHandler` | 예외 허용 정책 |
| `RepeatContext` | 반복 중 상태 저장 |
| `RepeatListener` | 부가 이벤트 처리 |
| `TaskExecutorRepeatTemplate` | 병렬 반복 실행 |
| `RepeatOperationsInterceptor` | AOP 기반 선언적 반복 |

---

**활용 예시**:

- 재시도 및 예외 허용 횟수 설정
- chunk 반복 처리에서 내부 제어
- 병렬 로직 내 일부 컨트롤
- 비즈니스 메서드의 AOP 반복 적용

---

## ✅ Retry 가능한 구성 요소

Spring Batch에서 Retry는 다음 위치에서 적용할 수 있다:

- `ItemReader`
- `ItemProcessor`
- `ItemWriter`

---

## ✅ Chunk 기반 Step에서 Retry 설정

가장 일반적인 패턴은 `StepBuilder`에 `.faultTolerant()` 옵션을 사용하고 `.retry()` 또는 `.retryLimit()`을 조합하는 것이다.

### 예제: `ItemWriter`에서 Deadlock 발생 시 최대 3회 재시도

```java
@Bean
public Step step1(JobRepository jobRepository, PlatformTransactionManager transactionManager) {
    return new StepBuilder("step1", jobRepository)
            .<Foo, Bar>chunk(10, transactionManager)
            .reader(itemReader())
            .processor(itemProcessor())
            .writer(itemWriter())
            .faultTolerant()
            .retry(DeadlockLoserDataAccessException.class)
            .retryLimit(3)
            .build();
}

```

---

## ✅ 여러 예외에 대한 Retry

```java
.faultTolerant()
.retry(RemoteAccessException.class)
.retry(DeadlockLoserDataAccessException.class)
.retryLimit(5)

```

---

## ✅ Retry 정책 + Skip 조합 가능

```java
.faultTolerant()
.retry(SomeTemporaryException.class)
.retryLimit(3)
.skip(ParsingException.class)
.skipLimit(10)

```

- **retry**: 같은 데이터를 같은 방식으로 재시도
- **skip**: 해당 데이터를 건너뜀 (주로 validation, parsing 실패 시)

---

## ✅ RetryListener 사용

재시도 동작 전후로 사용자 정의 처리를 추가하고 싶다면 `RetryListener`를 등록할 수 있다.

```java
@Bean
public RetryListener retryListener() {
    return new RetryListenerSupport() {
        @Override
        public <T, E extends Throwable> void onError(RetryContext context,
                                                     RetryCallback<T, E> callback,
                                                     Throwable throwable) {
            System.out.println("Retry attempt: " + context.getRetryCount());
        }
    };
}

```

Step 구성 시 `listener()`로 등록 가능:

```java
.listener(retryListener())

```

---

## ✅ RetryTemplate 직접 사용 (개별 서비스나 Tasklet 등에서)

Spring Retry의 `RetryTemplate`을 사용하여 수동으로 재시도 처리 가능:

```java
RetryTemplate retryTemplate = new RetryTemplate();

retryTemplate.setRetryPolicy(new SimpleRetryPolicy(3));
retryTemplate.setBackOffPolicy(new FixedBackOffPolicy() {{
    setBackOffPeriod(1000); // 1초 대기
}});

String result = retryTemplate.execute(context -> {
    // 재시도할 로직
    return callRemoteService();
});

```

---

## 🧩 정리

| 개념 | 설명 |
| --- | --- |
| `.faultTolerant()` | Chunk 기반 Step에서 재시도/스킵 가능하게 설정 |
| `.retry()` | 특정 예외 발생 시 재시도 |
| `.retryLimit(n)` | 최대 재시도 횟수 지정 |
| `RetryListener` | 재시도 전후 로깅, 사용자 로직 |
| `RetryTemplate` | 재시도 로직을 코드 내에서 직접 제어 |

---

## ✅ 1. 기본 테스트 환경 구성

### 필수 어노테이션

```java
@SpringBatchTest // Spring Batch 테스트 지원 기능 활성화
@SpringJUnitConfig(MyBatchJobConfig.class) // 테스트 대상 설정 클래스 등록

```

### 주요 테스트 유틸리티

- `JobLauncherTestUtils` – Job/Step 실행 및 JobExecution 반환
- `JobRepositoryTestUtils` – JobRepository 초기화 및 정리
- `MetaDataInstanceFactory` – `StepExecution`, `JobExecution` 등 생성 유틸리티

---

## ✅ 2. 전체 배치 Job 테스트 (End-to-End)

```java
@SpringBatchTest
@SpringJUnitConfig(MyJobConfig.class)
class MyBatchJobTest {

    @Autowired
    private JobLauncherTestUtils jobLauncherTestUtils;

    @Test
    void testWholeJob() throws Exception {
        // 실행
        JobExecution jobExecution = jobLauncherTestUtils.launchJob();

        // 검증
        assertEquals(BatchStatus.COMPLETED, jobExecution.getStatus());
        assertEquals("COMPLETED", jobExecution.getExitStatus().getExitCode());
    }
}

```

---

## ✅ 3. 특정 Step만 단위 테스트

```java
@Test
void testOnlyOneStep() throws Exception {
    JobExecution stepExecution = jobLauncherTestUtils.launchStep("myStepName");
    assertEquals(BatchStatus.COMPLETED, stepExecution.getStatus());
}

```

---

## ✅ 4. Step-Scoped Bean 테스트 (late binding 포함)

```java
@SpringBatchTest
@SpringJUnitConfig
class StepScopedReaderTest {

    @Autowired
    ItemReader<String> reader;

    // StepExecutionContext 설정
    public StepExecution getStepExecution() {
        StepExecution exec = MetaDataInstanceFactory.createStepExecution();
        exec.getExecutionContext().putString("input.file", "test.csv");
        return exec;
    }

    @Test
    void testReader() throws Exception {
        assertNotNull(reader.read()); // 실제 context 바인딩 후 테스트
    }
}

```

---

## ✅ 5. `MetaDataInstanceFactory`로 더 간단히 mock 객체 생성

```java
@Test
void testAfterStep() {
    StepExecution stepExecution = MetaDataInstanceFactory.createStepExecution();
    stepExecution.setReadCount(0);

    ExitStatus result = new NoWorkFoundStepExecutionListener().afterStep(stepExecution);

    assertEquals(ExitStatus.FAILED, result);
}

```

---

## ✅ 6. Reader/Writer 수동 검증 with `StepScopeTestUtils`

```java
int count = StepScopeTestUtils.doInStepScope(
    getStepExecution(), () -> {
        int cnt = 0;
        while (reader.read() != null) cnt++;
        return cnt;
    }
);
assertEquals(10, count);

```

---

## ✅ 요약 표

| 목적 | 도구/어노테이션 | 비고 |
| --- | --- | --- |
| 전체 Job 테스트 | `@SpringBatchTest`, `JobLauncherTestUtils.launchJob()` | Entry point 검증 |
| 특정 Step 테스트 | `launchStep("stepName")` | 더 빠르고 좁은 범위의 테스트 |
| StepScope 컴포넌트 테스트 | `MetaDataInstanceFactory`, `StepScopeTestExecutionListener` | context 바인딩 검증 |
| 도메인 모델 간편 생성 | `MetaDataInstanceFactory` | 복잡한 생성자 피하기 |
| 입력 값 세팅 | `StepExecution.getExecutionContext().put...()` | reader, processor 설정용 |
| 상태 검증 | `JobExecution.getStatus()` / `ExitStatus.getExitCode()` | 성공/실패 여부 확인 |

---

## ✅ Item 처리 실패 로깅

```java
public class ItemFailureLoggerListener extends ItemListenerSupport<Object, Object> {

    private static final Log logger = LogFactory.getLog("item.error");

    @Override
    public void onReadError(Exception ex) {
        logger.error("읽기 실패", ex);
    }

    @Override
    public void onWriteError(Exception ex, List<? extends Object> items) {
        logger.error("쓰기 실패 - 아이템: " + items, ex);
    }
}

```

```java
@Bean
public Step step(JobRepository jobRepository) {
    return new StepBuilder("step", jobRepository)
            .<String, String>chunk(10, transactionManager())
            .reader(reader())
            .writer(writer())
            .listener(new ItemFailureLoggerListener())
            .build();
}

```

---

## ✅ 비즈니스 로직에 따라 Job 중단

```java
public class PoisonPillItemProcessor<T> implements ItemProcessor<T, T> {
    public T process(T item) {
        if (isPoisonPill(item)) throw new PoisonPillException("중단됨: " + item);
        return item;
    }
}

```

또는 `ItemReader`에서 null 반환:

```java
public class EarlyCompletionItemReader<T> implements ItemReader<T> {
    private ItemReader<T> delegate;

    public T read() throws Exception {
        T item = delegate.read();
        if (isEndItem(item)) return null;
        return item;
    }
}

```

---

## ✅ 파일에 Footer 작성

```java
public class TradeItemWriter implements ItemWriter<Trade>, FlatFileFooterCallback {

    private BigDecimal total = BigDecimal.ZERO;
    private ItemWriter<Trade> delegate;

    public void write(Chunk<? extends Trade> items) throws Exception {
        BigDecimal chunkSum = items.getItems().stream()
                .map(Trade::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        delegate.write(items);
        total = total.add(chunkSum);
    }

    public void writeFooter(Writer writer) throws IOException {
        writer.write("총 합계: " + total);
    }

    public void setDelegate(ItemWriter<Trade> delegate) {
        this.delegate = delegate;
    }
}

```

ExecutionContext에 저장하여 재시작 가능하게 하려면 `ItemStream` 구현:

```java
public void open(ExecutionContext ctx) {
    total = (BigDecimal) ctx.getOrDefault("total.amount", BigDecimal.ZERO);
}

public void update(ExecutionContext ctx) {
    ctx.put("total.amount", total);
}

```

---

## ✅ Driving Query 패턴

```java
public class IdProcessor implements ItemProcessor<Integer, Foo> {
    private final FooDao dao;

    public IdProcessor(FooDao dao) {
        this.dao = dao;
    }

    public Foo process(Integer id) {
        return dao.findById(id);
    }
}

```

- Reader: ID만 select (예: `select id from foo`)
- Processor: ID로 Foo 전체 조회
- Writer: Foo 출력

---

## ✅ Multi-Line Flat File 처리

```java
public class MultiLineTradeItemReader implements ItemReader<Trade> {

    private FlatFileItemReader<FieldSet> delegate;

    public Trade read() throws Exception {
        Trade t = null;

        for (FieldSet line; (line = delegate.read()) != null; ) {
            String prefix = line.readString(0);
            switch (prefix) {
                case "HEA" -> t = new Trade();
                case "NCU" -> {
                    t.setLast(line.readString(1));
                    t.setFirst(line.readString(2));
                }
                case "BAD" -> {
                    t.setCity(line.readString(4));
                    t.setState(line.readString(6));
                }
                case "FOT" -> { return t; }
            }
        }

        return null;
    }

    public void setDelegate(FlatFileItemReader<FieldSet> delegate) {
        this.delegate = delegate;
    }
}

```

Tokenizer 설정 예:

```java
@Bean
public PatternMatchingCompositeLineTokenizer tokenizer() {
    PatternMatchingCompositeLineTokenizer tokenizer = new PatternMatchingCompositeLineTokenizer();
    tokenizer.setTokenizers(Map.of(
            "HEA*", headerTokenizer(),
            "NCU*", customerTokenizer(),
            "BAD*", addressTokenizer(),
            "FOT*", footerTokenizer()
    ));
    return tokenizer;
}

```

---

## ✅ 외부 시스템 명령 실행

```java
@Bean
public SystemCommandTasklet systemCommandTasklet() {
    var tasklet = new SystemCommandTasklet();
    tasklet.setCommand("echo Hello Spring Batch");
    tasklet.setTimeout(5000);
    return tasklet;
}

```

---

## ✅ No Input 시 Step 실패 처리

```java
public class NoWorkFoundStepExecutionListener implements StepExecutionListener {
    public ExitStatus afterStep(StepExecution stepExecution) {
        return stepExecution.getReadCount() == 0 ? ExitStatus.FAILED : null;
    }
}

```

---

## ✅ 다음 Step으로 데이터 전달

```java
public class SavingItemWriter implements ItemWriter<Object> {

    private StepExecution stepExecution;

    public void write(Chunk<? extends Object> items) {
        stepExecution.getExecutionContext().put("someKey", someValue);
    }

    @BeforeStep
    public void before(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
    }
}

@Bean
public ExecutionContextPromotionListener promotionListener() {
    var listener = new ExecutionContextPromotionListener();
    listener.setKeys(new String[]{"someKey"});
    return listener;
}

```

다음 Step에서 꺼내기:

```java
public class RetrievingItemWriter implements ItemWriter<Object> {
    private Object someObject;

    @BeforeStep
    public void before(StepExecution stepExecution) {
        someObject = stepExecution.getJobExecution().getExecutionContext().get("someKey");
    }

    public void write(Chunk<? extends Object> items) { ... }
}

```

---