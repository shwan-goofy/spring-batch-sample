package com.task.batchsample;

import com.task.batchsample.common.BatchUtils;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.task.SyncTaskExecutor;

/**
 * 모든 Job을 실행하는 메인 클래스다.
 */
public class RunAllJobs {
    
    public static void main(String[] args) {
        // Spring Boot 애플리케이션 시작
        ConfigurableApplicationContext context = SpringApplication.run(BatchSampleApplication.class, 
            "--spring.profiles.active=execute",
            "--spring.batch.job.enabled=false",
            "--spring.main.web-application-type=none",
            "--spring.main.banner-mode=off");
        
        try {
            JobLauncher jobLauncher = context.getBean(JobLauncher.class);
            
            // 동기 실행을 위한 설정
            if (jobLauncher instanceof TaskExecutorJobLauncher) {
                ((TaskExecutorJobLauncher) jobLauncher).setTaskExecutor(new SyncTaskExecutor());
            }
            
            // output 디렉토리 생성
            BatchUtils.createOutputDirectory("output");
            
            // 실행할 Job 목록
            String[] jobNames = {
                "csvProcessingJob",
                "aggregationJob",
                "parallelJob",
                "conditionalJob",
                "faultTolerantJob"
            };
            
            System.out.println("==========================================");
            System.out.println("Spring Batch 모든 Job 실행");
            System.out.println("==========================================\n");
            
            for (String jobName : jobNames) {
                System.out.printf("\n[%s] 실행 시작\n", jobName);
                System.out.println("------------------------------------------");
                
                try {
                    Job job = context.getBean(jobName, Job.class);
                    JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
                    JobExecution jobExecution = jobLauncher.run(job, jobParameters);
                    
                    System.out.printf("상태: %s\n", jobExecution.getStatus());
                    System.out.printf("종료 코드: %s\n", jobExecution.getExitStatus().getExitCode());
                    
                    jobExecution.getStepExecutions().forEach(step -> {
                        System.out.printf("  Step [%s]: Read=%d, Write=%d, Skip=%d\n",
                            step.getStepName(),
                            step.getReadCount(),
                            step.getWriteCount(),
                            step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount()
                        );
                    });
                    
                } catch (Exception e) {
                    System.err.printf("실행 실패: %s\n", e.getMessage());
                }
            }
            
            System.out.println("\n==========================================");
            System.out.println("모든 Job 실행 완료");
            System.out.println("==========================================");
            
            // 출력 파일 확인
            System.out.println("\n생성된 파일:");
            java.io.File outputDir = new java.io.File("output");
            if (outputDir.exists() && outputDir.isDirectory()) {
                for (java.io.File file : outputDir.listFiles()) {
                    System.out.printf("  - %s (%d bytes)\n", file.getName(), file.length());
                }
            }
            
        } finally {
            context.close();
        }
    }
}