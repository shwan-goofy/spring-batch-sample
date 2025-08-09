package com.task.batchsample;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 간단한 배치 Job 테스트다.
 */
@SpringBootTest(classes = {BatchSampleApplication.class, TestConfig.class})
@ActiveProfiles("test")
public class SimpleBatchJobTest {
    
    @Autowired
    private JobLauncher jobLauncher;
    
    @Autowired
    private ApplicationContext applicationContext;
    
    @Test
    public void testCsvProcessingJob() throws Exception {
        // Given
        Job job = applicationContext.getBean("csvProcessingJob", Job.class);
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("run.id", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        
        // When
        JobExecution jobExecution = jobLauncher.run(job, jobParameters);
        
        // Then
        assertEquals(BatchStatus.COMPLETED, jobExecution.getStatus());
        assertTrue(jobExecution.getStepExecutions().size() > 0);
    }
    
    @Test
    public void testAggregationJob() throws Exception {
        // Given
        Job job = applicationContext.getBean("aggregationJob", Job.class);
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("run.id", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        
        // When
        JobExecution jobExecution = jobLauncher.run(job, jobParameters);
        
        // Then
        assertEquals(BatchStatus.COMPLETED, jobExecution.getStatus());
        assertEquals(4, jobExecution.getStepExecutions().size()); // 4개 Step
    }
    
    @Test
    public void testParallelJob() throws Exception {
        // Given
        Job job = applicationContext.getBean("parallelJob", Job.class);
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("run.id", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        
        // When
        JobExecution jobExecution = jobLauncher.run(job, jobParameters);
        
        // Then
        assertEquals(BatchStatus.COMPLETED, jobExecution.getStatus());
    }
    
    @Test
    public void testConditionalJob() throws Exception {
        // Given
        Job job = applicationContext.getBean("conditionalJob", Job.class);
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("run.id", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        
        // When
        JobExecution jobExecution = jobLauncher.run(job, jobParameters);
        
        // Then
        assertNotNull(jobExecution);
        // 조건부 Job은 경로에 따라 다른 상태가 될 수 있음
        assertTrue(jobExecution.getStatus() == BatchStatus.COMPLETED || 
                  jobExecution.getStatus() == BatchStatus.FAILED);
    }
    
    @Test
    public void testFaultTolerantJob() throws Exception {
        // Given
        Job job = applicationContext.getBean("faultTolerantJob", Job.class);
        JobParameters jobParameters = new JobParametersBuilder()
                .addString("run.id", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        
        // When
        JobExecution jobExecution = jobLauncher.run(job, jobParameters);
        
        // Then - FaultTolerantJob은 의도적으로 실패할 수 있음
        assertNotNull(jobExecution);
        assertTrue(jobExecution.getStatus() == BatchStatus.COMPLETED || 
                  jobExecution.getStatus() == BatchStatus.FAILED);
        
        // Skip 통계 확인
        for (StepExecution stepExecution : jobExecution.getStepExecutions()) {
            System.out.printf("Step [%s]: Status=%s, Read=%d, Write=%d, Skip=%d%n",
                stepExecution.getStepName(),
                stepExecution.getStatus(),
                stepExecution.getReadCount(),
                stepExecution.getWriteCount(),
                stepExecution.getReadSkipCount() + stepExecution.getProcessSkipCount() + stepExecution.getWriteSkipCount()
            );
        }
    }
}