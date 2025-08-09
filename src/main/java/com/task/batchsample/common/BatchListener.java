package com.task.batchsample.common;

import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.ExitStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 배치 실행 이벤트를 처리하는 리스너다.
 * Job과 Step의 시작/종료 시점에 로깅과 통계를 수행한다.
 */
public class BatchListener implements JobExecutionListener, StepExecutionListener {
    
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * Job 실행 전에 호출된다.
     * 초기화 작업을 수행한다.
     */
    @Override
    public void beforeJob(JobExecution jobExecution) {
        System.out.println("==================================================");
        System.out.printf("Job 시작: %s%n", jobExecution.getJobInstance().getJobName());
        System.out.printf("Job ID: %d%n", jobExecution.getId());
        System.out.printf("시작 시각: %s%n", formatDateTime(jobExecution.getStartTime()));
        System.out.println("Job 파라미터:");
        jobExecution.getJobParameters().getParameters().forEach((key, value) -> 
            System.out.printf("  - %s: %s%n", key, value));
        System.out.println("==================================================");
    }
    
    /**
     * Job 실행 후에 호출된다.
     * 실행 결과와 통계를 출력한다.
     */
    @Override
    public void afterJob(JobExecution jobExecution) {
        System.out.println("==================================================");
        System.out.printf("Job 종료: %s%n", jobExecution.getJobInstance().getJobName());
        System.out.printf("종료 상태: %s%n", jobExecution.getStatus());
        System.out.printf("종료 코드: %s%n", jobExecution.getExitStatus().getExitCode());
        
        // 실행 시간 계산
        if (jobExecution.getStartTime() != null && jobExecution.getEndTime() != null) {
            Duration duration = Duration.between(
                jobExecution.getStartTime(),
                jobExecution.getEndTime()
            );
            System.out.printf("실행 시간: %d초%n", duration.getSeconds());
        }
        
        // Step 실행 통계
        System.out.println("Step 실행 결과:");
        for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
            printStepStatistics(stepExecution);
        }
        
        // 실패 시 예외 정보 출력
        if (jobExecution.getAllFailureExceptions().size() > 0) {
            System.out.println("발생한 예외:");
            jobExecution.getAllFailureExceptions().forEach(throwable ->
                System.out.printf("  - %s: %s%n", 
                    throwable.getClass().getSimpleName(), 
                    throwable.getMessage()));
        }
        
        System.out.println("==================================================");
    }
    
    /**
     * Step 실행 전에 호출된다.
     */
    @Override
    public void beforeStep(StepExecution stepExecution) {
        System.out.println("--------------------------------------------------");
        System.out.printf("Step 시작: %s%n", stepExecution.getStepName());
        System.out.printf("시작 시각: %s%n", formatDateTime(stepExecution.getStartTime()));
        System.out.println("--------------------------------------------------");
    }
    
    /**
     * Step 실행 후에 호출된다.
     */
    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        System.out.println("--------------------------------------------------");
        System.out.printf("Step 종료: %s%n", stepExecution.getStepName());
        System.out.printf("종료 상태: %s%n", stepExecution.getStatus());
        
        // Step 통계 출력
        printStepStatistics(stepExecution);
        
        System.out.println("--------------------------------------------------");
        
        return stepExecution.getExitStatus();
    }
    
    /**
     * Step 실행 통계를 출력한다.
     */
    private void printStepStatistics(StepExecution stepExecution) {
        System.out.printf("  [%s]%n", stepExecution.getStepName());
        System.out.printf("    - 상태: %s%n", stepExecution.getStatus());
        System.out.printf("    - 읽기: %d건%n", stepExecution.getReadCount());
        System.out.printf("    - 쓰기: %d건%n", stepExecution.getWriteCount());
        System.out.printf("    - 필터: %d건%n", stepExecution.getFilterCount());
        System.out.printf("    - 커밋: %d회%n", stepExecution.getCommitCount());
        System.out.printf("    - 롤백: %d회%n", stepExecution.getRollbackCount());
        
        // 스킵 통계
        long totalSkip = stepExecution.getReadSkipCount() + 
                        stepExecution.getProcessSkipCount() + 
                        stepExecution.getWriteSkipCount();
        if (totalSkip > 0) {
            System.out.printf("    - 스킵: 총 %d건 (읽기:%d, 처리:%d, 쓰기:%d)%n",
                totalSkip,
                stepExecution.getReadSkipCount(),
                stepExecution.getProcessSkipCount(),
                stepExecution.getWriteSkipCount());
        }
        
        // 실행 시간
        if (stepExecution.getStartTime() != null && stepExecution.getEndTime() != null) {
            Duration duration = Duration.between(
                stepExecution.getStartTime(),
                stepExecution.getEndTime()
            );
            System.out.printf("    - 실행 시간: %d초%n", duration.getSeconds());
        }
    }
    
    /**
     * LocalDateTime을 포맷팅한다.
     */
    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(formatter) : "N/A";
    }
}