package com.task.batchsample;

import com.task.batchsample.common.BatchUtils;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 테스트용 Job Runner다.
 */
//@Component // 테스트 시에만 활성화
public class TestRunner implements ApplicationRunner {
    
    @Autowired
    private JobLauncher jobLauncher;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 출력 디렉토리 생성
        BatchUtils.createOutputDirectory("output");
        
        // 테스트할 Job 목록
        String[] jobNames = {
            "csvProcessingJob",
            "aggregationJob", 
            "parallelJob",
            "conditionalJob",
            "faultTolerantJob"
        };
        
        System.out.println("==========================================");
        System.out.println("Spring Batch 테스트 시나리오 실행");
        System.out.println("==========================================\n");
        
        for (String jobName : jobNames) {
            try {
                System.out.printf("\n[테스트] %s 실행\n", jobName);
                System.out.println("------------------------------------------");
                
                // Job 가져오기
                Job job = applicationContext.getBean(jobName, Job.class);
                
                // Job 파라미터 생성
                JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
                
                // Job 실행
                JobExecution jobExecution = jobLauncher.run(job, jobParameters);
                
                // 실행 결과
                System.out.printf("결과: %s (Exit: %s)\n", 
                    jobExecution.getStatus(), 
                    jobExecution.getExitStatus().getExitCode());
                
                // Step 통계
                jobExecution.getStepExecutions().forEach(step -> {
                    System.out.printf("  - Step [%s]: Read=%d, Write=%d, Skip=%d\n",
                        step.getStepName(),
                        step.getReadCount(),
                        step.getWriteCount(),
                        step.getReadSkipCount() + step.getProcessSkipCount() + step.getWriteSkipCount()
                    );
                });
                
            } catch (Exception e) {
                System.err.printf("오류 발생: %s - %s\n", jobName, e.getMessage());
            }
        }
        
        System.out.println("\n==========================================");
        System.out.println("모든 테스트 완료");
        System.out.println("==========================================");
    }
}