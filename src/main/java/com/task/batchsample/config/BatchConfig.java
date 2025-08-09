package com.task.batchsample.config;

import com.task.batchsample.common.BatchListener;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.repository.support.JobRepositoryFactoryBean;
import org.springframework.batch.support.transaction.ResourcelessTransactionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * Spring Batch 인프라 설정을 담당한다.
 * JobRepository, TransactionManager, DataSource 등 핵심 컴포넌트를 구성한다.
 */
@Configuration
@EnableBatchProcessing
public class BatchConfig {

    /**
     * In-memory H2 데이터베이스를 구성한다.
     * 배치 메타데이터 테이블을 자동으로 생성한다.
     */
    @Bean
    public DataSource dataSource() {
        return new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.H2)
                .addScript("classpath:org/springframework/batch/core/schema-h2.sql")
                .build();
    }

    /**
     * 트랜잭션 관리자를 설정한다.
     * 데이터베이스 트랜잭션을 관리한다.
     */
    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new JdbcTransactionManager(dataSource);
    }

    /**
     * 병렬 처리를 위한 TaskExecutor를 구성한다.
     * 멀티스레드 기반으로 Step을 병렬 실행한다.
     */
    @Bean
    public TaskExecutor taskExecutor() {
        SimpleAsyncTaskExecutor taskExecutor = new SimpleAsyncTaskExecutor();
        taskExecutor.setConcurrencyLimit(4);
        return taskExecutor;
    }

    /**
     * 리소스 없는 트랜잭션 관리자를 생성한다.
     * 파일 기반 처리에서 사용한다.
     */
    @Bean
    public PlatformTransactionManager resourcelessTransactionManager() {
        return new ResourcelessTransactionManager();
    }
    
    /**
     * 배치 리스너를 생성한다.
     */
    @Bean
    public BatchListener batchListener() {
        return new BatchListener();
    }
}