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
 * 모든 배치 Job을 실행하는 메인 클래스다.
 */
@SpringBootApplication
public class AllJobsRunner {
    
    public static void main(String[] args) {
        // Job 이름을 인자로 받거나 기본값 사용
        String jobName = args.length > 0 ? args[0] : "all";
        
        // Spring Boot 애플리케이션 시작
        ConfigurableApplicationContext context = SpringApplication.run(AllJobsRunner.class,
            "--spring.batch.job.enabled=false",
            "--spring.main.web-application-type=none",
            "--logging.level.org.springframework.batch=INFO");
        
        try {
            JobLauncher jobLauncher = context.getBean(JobLauncher.class);
            
            // output 디렉토리 생성
            BatchUtils.createOutputDirectory("output");
            
            if ("all".equals(jobName)) {
                // 모든 Job 실행
                String[] jobNames = {
                    "csvProcessingJob",
                    "aggregationJob",
                    "parallelJob",
                    "conditionalJob",
                    "faultTolerantJob"
                };
                
                System.out.println("==========================================");
                System.out.println("모든 Spring Batch Job 실행");
                System.out.println("==========================================\n");
                
                for (String job : jobNames) {
                    runJob(context, jobLauncher, job);
                }
            } else {
                // 특정 Job만 실행
                System.out.println("==========================================");
                System.out.printf("%s 실행%n", jobName);
                System.out.println("==========================================\n");
                runJob(context, jobLauncher, jobName);
            }
            
            // 결과 파일 확인
            System.out.println("\n생성된 파일:");
            java.io.File outputDir = new java.io.File("output");
            if (outputDir.exists() && outputDir.isDirectory()) {
                java.io.File[] files = outputDir.listFiles();
                if (files != null && files.length > 0) {
                    for (java.io.File file : files) {
                        System.out.printf("  ✅ %s (%d bytes)%n", file.getName(), file.length());
                    }
                } else {
                    System.out.println("  (파일 없음)");
                }
            }
            
        } catch (Exception e) {
            System.err.println("실행 중 오류 발생:");
            e.printStackTrace();
        } finally {
            context.close();
        }
    }
    
    private static void runJob(ConfigurableApplicationContext context, 
                               JobLauncher jobLauncher, 
                               String jobName) {
        try {
            System.out.printf("\n[%s] 실행%n", jobName);
            System.out.println("------------------------------------------");
            
            Job job = context.getBean(jobName, Job.class);
            JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
            JobExecution jobExecution = jobLauncher.run(job, jobParameters);
            
            System.out.printf("결과: %s%n", jobExecution.getStatus());
            jobExecution.getStepExecutions().forEach(step -> {
                System.out.printf("  Step [%s]: Read=%d, Write=%d, Skip=%d%n",
                    step.getStepName(),
                    step.getReadCount(),
                    step.getWriteCount(),
                    step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount()
                );
            });
            
        } catch (Exception e) {
            System.err.printf("❌ %s 실행 실패: %s%n", jobName, e.getMessage());
        }
    }
}