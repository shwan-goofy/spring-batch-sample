package com.task.batchsample;

import com.task.batchsample.common.BatchUtils;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * CSV Processing Job을 실행하는 메인 클래스다.
 */
@SpringBootApplication
public class CsvJobRunner {
    
    public static void main(String[] args) {
        // Spring Boot 애플리케이션 시작
        ConfigurableApplicationContext context = SpringApplication.run(CsvJobRunner.class,
            "--spring.batch.job.enabled=false",
            "--spring.main.web-application-type=none",
            "--logging.level.org.springframework.batch=DEBUG",
            "--logging.level.com.task.batchsample=DEBUG");
        
        try {
            // 필요한 빈 가져오기
            JobLauncher jobLauncher = context.getBean(JobLauncher.class);
            Job csvProcessingJob = context.getBean("csvProcessingJob", Job.class);
            
            // output 디렉토리 생성
            BatchUtils.createOutputDirectory("output");
            
            System.out.println("==========================================");
            System.out.println("CSV Processing Job 실행");
            System.out.println("==========================================");
            
            // Job 실행
            JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
            JobExecution jobExecution = jobLauncher.run(csvProcessingJob, jobParameters);
            
            // 실행 결과
            System.out.println("\n실행 결과:");
            System.out.println("- 상태: " + jobExecution.getStatus());
            System.out.println("- 종료 코드: " + jobExecution.getExitStatus().getExitCode());
            
            // Step 실행 정보
            jobExecution.getStepExecutions().forEach(step -> {
                System.out.println("\nStep: " + step.getStepName());
                System.out.println("  - 상태: " + step.getStatus());
                System.out.println("  - 읽기: " + step.getReadCount() + "건");
                System.out.println("  - 쓰기: " + step.getWriteCount() + "건");
                System.out.println("  - 스킵: " + (step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount()) + "건");
                
                // 예외 정보 출력
                if (!step.getFailureExceptions().isEmpty()) {
                    System.out.println("  - 예외:");
                    step.getFailureExceptions().forEach(ex -> 
                        System.out.println("    " + ex.getMessage()));
                }
            });
            
            // 출력 파일 확인
            System.out.println("\n출력 파일 확인:");
            java.io.File outputFile = new java.io.File("output/products_processed.csv");
            if (outputFile.exists()) {
                System.out.println("✅ 파일 생성됨: " + outputFile.getAbsolutePath());
                System.out.println("   파일 크기: " + outputFile.length() + " bytes");
            } else {
                System.out.println("❌ 파일이 생성되지 않음!");
            }
            
        } catch (Exception e) {
            System.err.println("Job 실행 중 오류 발생:");
            e.printStackTrace();
        } finally {
            context.close();
        }
    }
}