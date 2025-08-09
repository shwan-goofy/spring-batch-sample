package com.task.batchsample;

import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SyncTaskExecutor;

/**
 * 테스트용 설정이다.
 * 동기 실행을 위한 JobLauncher를 구성한다.
 */
@TestConfiguration
public class TestConfig {
    
    @Bean
    @Primary
    public JobLauncher testJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher jobLauncher = new TaskExecutorJobLauncher();
        jobLauncher.setJobRepository(jobRepository);
        jobLauncher.setTaskExecutor(new SyncTaskExecutor()); // 동기 실행
        jobLauncher.afterPropertiesSet();
        return jobLauncher;
    }
}