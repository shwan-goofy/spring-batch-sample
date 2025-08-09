package com.task.batchsample.job.fault;

import com.task.batchsample.job.csv.Product;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.backoff.FixedBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 실패 처리 및 재시작 배치 Job을 구성한다.
 * Skip, Retry, Restart 메커니즘을 구현한다.
 */
@Configuration
public class FaultTolerantBatchJob {
    
    /**
     * 실패 처리 Job을 정의한다.
     * Skip과 Retry 정책을 적용한다.
     */
    @Bean
    public Job faultTolerantJob(JobRepository jobRepository,
                                Step faultTolerantStep,
                                Step recoveryStep) {
        return new JobBuilder("faultTolerantJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(faultTolerantStep)
                .next(recoveryStep)
                .build();
    }
    
    /**
     * 실패 처리 Step이다.
     * Skip, Retry 정책을 구성한다.
     */
    @Bean
    public Step faultTolerantStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  ItemReader<Product> unstableReader,
                                  ItemProcessor<Product, Product> unstableProcessor,
                                  ItemWriter<Product> unstableWriter,
                                  ErrorHandler errorHandler) {
        
        return new StepBuilder("faultTolerantStep", jobRepository)
                .<Product, Product>chunk(5, transactionManager)
                .reader(unstableReader)
                .processor(unstableProcessor)
                .writer(unstableWriter)
                .faultTolerant() // 실패 허용 모드 활성화
                
                // Skip 정책 설정
                .skip(DataValidationException.class)
                .skip(ProcessingException.class)
                .skipLimit(10) // 최대 10개까지 스킵 허용
                
                // Retry 정책 설정
                .retry(NetworkException.class)
                .retryLimit(3) // 최대 3회 재시도
                
                // 리스너 등록
                .listener((StepExecutionListener) errorHandler)
                
                .build();
    }
    
    /**
     * 복구 Step이다.
     * 오류 리포트를 생성하고 복구 작업을 수행한다.
     */
    @Bean
    public Step recoveryStep(JobRepository jobRepository,
                            PlatformTransactionManager transactionManager,
                            ErrorHandler errorHandler) {
        return new StepBuilder("recoveryStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("========== 복구 작업 시작 ==========");
                    
                    // 오류 리포트 생성
                    errorHandler.generateErrorReport(chunkContext.getStepContext().getStepExecution());
                    
                    // 복구 작업 수행
                    System.out.println("복구 작업을 수행한다:");
                    System.out.println("  - 실패한 레코드 재처리 시도");
                    System.out.println("  - 대체 값 적용");
                    System.out.println("  - 복구 완료 알림 발송");
                    
                    int errorCount = errorHandler.getErrorCount();
                    if (errorCount > 0) {
                        System.out.printf("총 %d건의 오류가 처리되었다.%n", errorCount);
                    } else {
                        System.out.println("오류 없이 모든 처리가 완료되었다.");
                    }
                    
                    System.out.println("========== 복구 작업 완료 ==========");
                    
                    return org.springframework.batch.repeat.RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
    
    /**
     * 불안정한 ItemReader를 구현한다.
     * 임의로 예외를 발생시킨다.
     */
    @Bean
    public ItemReader<Product> unstableReader() {
        List<Product> products = new ArrayList<>();
        
        // 테스트 데이터 생성
        for (int i = 1; i <= 50; i++) {
            products.add(Product.builder()
                    .id(Long.valueOf(i))
                    .name("Product-" + i)
                    .category(i % 3 == 0 ? "ELECTRONICS" : "BOOKS")
                    .originalPrice(100.0 * i)
                    .build());
        }
        
        return new ListItemReader<Product>(products) {
            private final Random random = new Random();
            private int readCount = 0;
            
            @Override
            public Product read() {
                readCount++;
                
                // 10% 확률로 네트워크 오류 발생
                if (readCount % 10 == 5 && random.nextDouble() < 0.3) {
                    throw new NetworkException("네트워크 연결 오류 (읽기)");
                }
                
                return super.read();
            }
        };
    }
    
    /**
     * 불안정한 ItemProcessor를 구현한다.
     * 특정 조건에서 예외를 발생시킨다.
     */
    @Bean
    public ItemProcessor<Product, Product> unstableProcessor() {
        return new ItemProcessor<Product, Product>() {
            private final Random random = new Random();
            
            @Override
            public Product process(Product product) throws Exception {
                // ID가 13의 배수인 경우 검증 오류 발생
                if (product.getId() % 13 == 0) {
                    throw new DataValidationException("데이터 검증 실패: " + product.getId());
                }
                
                // 20% 확률로 처리 오류 발생
                if (random.nextDouble() < 0.2) {
                    throw new ProcessingException("처리 중 오류: " + product.getName());
                }
                
                // 정상 처리
                product.setDiscountRate(10.0);
                product.calculateFinalPrice();
                product.setStatus("PROCESSED");
                
                return product;
            }
        };
    }
    
    /**
     * 불안정한 ItemWriter를 구현한다.
     */
    @Bean
    public ItemWriter<Product> unstableWriter() {
        return new ItemWriter<Product>() {
            private final Random random = new Random();
            private int writeCount = 0;
            
            @Override
            public void write(org.springframework.batch.item.Chunk<? extends Product> items) throws Exception {
                writeCount++;
                
                // 15% 확률로 네트워크 오류 발생 (재시도 가능)
                if (writeCount % 5 == 3 && random.nextDouble() < 0.3) {
                    throw new NetworkException("네트워크 연결 오류 (쓰기)");
                }
                
                // 정상 처리
                System.out.printf("처리 완료: %d개 아이템%n", items.size());
                for (Product product : items) {
                    System.out.printf("  - %s: %.2f → %.2f%n", 
                        product.getName(), 
                        product.getOriginalPrice(), 
                        product.getFinalPrice());
                }
            }
        };
    }
    
    /**
     * ErrorHandler 빈을 생성한다.
     */
    @Bean
    public ErrorHandler errorHandler() {
        return new ErrorHandler();
    }
    
    /**
     * RetryTemplate을 구성한다.
     */
    @Bean
    public RetryTemplate retryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();
        
        // 재시도 정책: 최대 3회
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(3);
        retryTemplate.setRetryPolicy(retryPolicy);
        
        // 백오프 정책: 1초 대기
        FixedBackOffPolicy backOffPolicy = new FixedBackOffPolicy();
        backOffPolicy.setBackOffPeriod(1000);
        retryTemplate.setBackOffPolicy(backOffPolicy);
        
        return retryTemplate;
    }
    
    /**
     * 데이터 검증 예외다.
     */
    public static class DataValidationException extends RuntimeException {
        public DataValidationException(String message) {
            super(message);
        }
    }
    
    /**
     * 처리 중 예외다.
     */
    public static class ProcessingException extends RuntimeException {
        public ProcessingException(String message) {
            super(message);
        }
    }
    
    /**
     * 네트워크 예외다 (재시도 가능).
     */
    public static class NetworkException extends RuntimeException {
        public NetworkException(String message) {
            super(message);
        }
    }
}