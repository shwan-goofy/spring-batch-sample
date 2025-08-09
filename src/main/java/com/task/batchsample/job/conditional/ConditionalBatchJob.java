package com.task.batchsample.job.conditional;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.flow.FlowExecutionStatus;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 조건부 분기 배치 Job을 구성한다.
 * 데이터 검증 결과에 따라 다른 처리 경로를 실행한다.
 */
@Configuration
public class ConditionalBatchJob {
    
    /**
     * 조건부 Job을 정의한다.
     * 검증 → 분기 → 처리의 흐름을 구성한다.
     */
    @Bean
    public Job conditionalJob(JobRepository jobRepository,
                              Step validationStepForConditional,
                              Step normalProcessingStep,
                              Step warningProcessingStep,
                              Step errorProcessingStep,
                              Step completionStep,
                              DataValidator dataValidator) {
        
        return new JobBuilder("conditionalJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(validationStepForConditional)
                .next(dataValidator) // JobExecutionDecider로 분기
                .on("SUCCESS").to(normalProcessingStep)
                .from(dataValidator)
                .on("WARNING").to(warningProcessingStep)
                .from(dataValidator)
                .on("FAILURE").to(errorProcessingStep)
                .from(normalProcessingStep).on("*").to(completionStep)
                .from(warningProcessingStep).on("*").to(completionStep)
                .from(errorProcessingStep).on("*").end()
                .end()
                .build();
    }
    
    /**
     * 데이터 검증 Step이다.
     * 입력 데이터의 유효성을 검증한다.
     */
    @Bean
    public Step validationStepForConditional(JobRepository jobRepository,
                                             PlatformTransactionManager transactionManager,
                                             DataValidator dataValidator) {
        return new StepBuilder("validationStepForConditional", jobRepository)
                .tasklet(validationTaskletForConditional(dataValidator), transactionManager)
                .listener(dataValidator)
                .build();
    }
    
    /**
     * 검증 Tasklet이다.
     * 실제 데이터 검증 로직을 수행한다.
     */
    @Bean
    public Tasklet validationTaskletForConditional(DataValidator dataValidator) {
        return (contribution, chunkContext) -> {
            System.out.println("========== 데이터 검증 시작 ==========");
            
            // 샘플 데이터 검증
            String[] sampleData = {
                "VALID_DATA_001",
                "VALID_DATA_002",
                "WARNING_DATA",
                "ERROR_DATA",
                "VALID_DATA_003"
            };
            
            for (String data : sampleData) {
                DataValidator.ValidationResult result = dataValidator.validateData(data);
                System.out.printf("데이터 [%s] 검증 결과: %s%n", data, result);
            }
            
            System.out.println("========== 데이터 검증 완료 ==========");
            
            return RepeatStatus.FINISHED;
        };
    }
    
    /**
     * 정상 처리 Step이다.
     * 검증을 통과한 데이터를 처리한다.
     */
    @Bean
    public Step normalProcessingStep(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager) {
        return new StepBuilder("normalProcessingStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("✓ 정상 처리를 수행한다.");
                    System.out.println("  - 데이터 변환 실행");
                    System.out.println("  - 비즈니스 로직 적용");
                    System.out.println("  - 결과 저장");
                    
                    // 처리 통계를 저장한다
                    chunkContext.getStepContext().getStepExecution()
                        .getExecutionContext().putString("processingResult", "SUCCESS");
                    
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
    
    /**
     * 경고 처리 Step이다.
     * 경고가 발생한 데이터를 보정 후 처리한다.
     */
    @Bean
    public Step warningProcessingStep(JobRepository jobRepository,
                                      PlatformTransactionManager transactionManager) {
        return new StepBuilder("warningProcessingStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("⚠ 경고 처리를 수행한다.");
                    System.out.println("  - 데이터 보정 시도");
                    System.out.println("  - 기본값 적용");
                    System.out.println("  - 보정된 데이터 처리");
                    System.out.println("  - 경고 로그 기록");
                    
                    // 경고 내역을 기록한다
                    Integer warningCount = (Integer) chunkContext.getStepContext()
                        .getStepExecution().getExecutionContext().get("warningCount");
                    System.out.printf("  총 %d건의 경고가 발생했다.%n", warningCount);
                    
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
    
    /**
     * 오류 처리 Step이다.
     * 검증 실패한 데이터를 처리한다.
     */
    @Bean
    public Step errorProcessingStep(JobRepository jobRepository,
                                    PlatformTransactionManager transactionManager) {
        return new StepBuilder("errorProcessingStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("✗ 오류 처리를 수행한다.");
                    System.out.println("  - 오류 데이터 격리");
                    System.out.println("  - 오류 리포트 생성");
                    System.out.println("  - 관리자 알림 발송");
                    
                    // 오류 내역을 기록한다
                    Integer errorCount = (Integer) chunkContext.getStepContext()
                        .getStepExecution().getExecutionContext().get("errorCount");
                    System.out.printf("  총 %d건의 오류가 발생했다.%n", errorCount);
                    System.out.println("  처리를 중단한다.");
                    
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
    
    /**
     * 완료 Step이다.
     * 모든 처리가 완료된 후 마무리 작업을 수행한다.
     */
    @Bean
    public Step completionStep(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        return new StepBuilder("completionStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("========== 배치 처리 완료 ==========");
                    System.out.println("√ 최종 정리 작업을 수행한다.");
                    System.out.println("  - 처리 통계 집계");
                    System.out.println("  - 리포트 생성");
                    System.out.println("  - 리소스 정리");
                    
                    // 처리 결과를 출력한다
                    String processingResult = chunkContext.getStepContext()
                        .getStepExecution().getJobExecution()
                        .getExecutionContext().getString("processingResult", "UNKNOWN");
                    System.out.printf("최종 처리 결과: %s%n", processingResult);
                    
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
    
    /**
     * DataValidator 빈을 생성한다.
     */
    @Bean
    public DataValidator dataValidator() {
        DataValidator validator = new DataValidator();
        validator.setValidationLevel(DataValidator.ValidationLevel.NORMAL);
        return validator;
    }
}