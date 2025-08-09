package com.task.batchsample;

import com.task.batchsample.common.BatchListener;
import com.task.batchsample.common.BatchUtils;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * 명령줄에서 Job을 실행하는 Runner다.
 */
//@Component  // TestRunner와 충돌 방지를 위해 주석 처리
public class JobRunner implements CommandLineRunner {
    
    @Autowired
    private JobLauncher jobLauncher;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Autowired
    private BatchListener batchListener;
    
    @Override
    public void run(String... args) throws Exception {
        // 출력 디렉토리 생성
        BatchUtils.createOutputDirectory("output");
        
        if (args.length == 0) {
            System.out.println("Job 이름을 지정하세요.");
            System.out.println("사용 가능한 Job:");
            System.out.println("  - csvProcessingJob");
            System.out.println("  - aggregationJob");
            System.out.println("  - parallelJob");
            System.out.println("  - conditionalJob");
            System.out.println("  - faultTolerantJob");
            return;
        }
        
        String jobName = args[0];
        
        try {
            // Job 빈을 가져온다
            Job job = applicationContext.getBean(jobName, Job.class);
            
            // Job 파라미터 생성
            JobParameters jobParameters = BatchUtils.createUniqueJobParameters();
            
            // Job 실행
            System.out.printf("========== %s 실행 시작 ==========\n", jobName);
            JobExecution jobExecution = jobLauncher.run(job, jobParameters);
            
            // 실행 결과 출력
            System.out.printf("========== %s 실행 완료 ==========\n", jobName);
            System.out.printf("최종 상태: %s\n", jobExecution.getStatus());
            System.out.printf("종료 코드: %s\n", jobExecution.getExitStatus().getExitCode());
            
        } catch (Exception e) {
            System.err.printf("Job 실행 실패: %s\n", e.getMessage());
            e.printStackTrace();
        }
    }
}