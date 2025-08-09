package com.task.batchsample;

import com.task.batchsample.common.BatchUtils;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Job 실행을 위한 메인 클래스다.
 */
@Component
@Profile("execute")
public class JobExecutor implements CommandLineRunner {
    
    @Autowired
    private JobLauncher jobLauncher;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Override
    public void run(String... args) throws Exception {
        // 출력 디렉토리 생성
        BatchUtils.createOutputDirectory("output");
        
        // 실행할 Job 이름 결정
        String jobName = "csvProcessingJob"; // 기본값
        if (args.length > 0) {
            jobName = args[0];
        }
        
        System.out.println("==========================================");
        System.out.printf("Job 실행: %s%n", jobName);
        System.out.println("==========================================");
        
        try {
            // Job 실행
            Job job = applicationContext.getBean(jobName, Job.class);
            JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
            JobExecution jobExecution = jobLauncher.run(job, jobParameters);
            
            // 결과 출력
            System.out.println("==========================================");
            System.out.printf("실행 완료: %s%n", jobExecution.getStatus());
            System.out.printf("종료 코드: %s%n", jobExecution.getExitStatus().getExitCode());
            
            // Step 통계
            jobExecution.getStepExecutions().forEach(step -> {
                System.out.printf("Step [%s]: Status=%s, Read=%d, Write=%d, Skip=%d%n",
                    step.getStepName(),
                    step.getStatus(),
                    step.getReadCount(),
                    step.getWriteCount(),
                    step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount()
                );
            });
            System.out.println("==========================================");
            
        } catch (Exception e) {
            System.err.printf("Job 실행 실패: %s%n", e.getMessage());
            e.printStackTrace();
        }
    }
}