package com.task.batchsample.job.aggregation;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.FieldSetMapper;
import org.springframework.batch.item.file.transform.BeanWrapperFieldExtractor;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.batch.item.file.transform.FieldSet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.validation.BindException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 다단계 데이터 집계 배치 Job을 구성한다.
 * 판매 데이터를 검증, 집계, 리포트 생성의 단계로 처리한다.
 */
@Configuration
public class AggregationBatchJob {
    
    /**
     * 집계 Job을 정의한다.
     * 데이터 검증 → 일별 집계 → 월별 집계 → 리포트 생성의 순서로 실행한다.
     */
    @Bean
    public Job aggregationJob(JobRepository jobRepository,
                              Step validationStep,
                              Step dailyAggregationStep,
                              Step monthlyAggregationStep,
                              Step reportGenerationStep) {
        return new JobBuilder("aggregationJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(validationStep)
                .next(dailyAggregationStep)
                .next(monthlyAggregationStep)
                .next(reportGenerationStep)
                .build();
    }
    
    /**
     * Step 1: 데이터 검증 Step이다.
     * 입력 데이터의 유효성을 검증한다.
     */
    @Bean
    public Step validationStep(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager) {
        return new StepBuilder("validationStep", jobRepository)
                .tasklet(validationTasklet(), transactionManager)
                .build();
    }
    
    /**
     * 데이터 검증 Tasklet이다.
     * 파일 존재 여부와 형식을 검증한다.
     */
    @Bean
    public Tasklet validationTasklet() {
        return (contribution, chunkContext) -> {
            // 실제로는 파일 검증 로직을 구현한다
            System.out.println("데이터 검증을 수행한다.");
            System.out.println("- 파일 존재 여부 확인");
            System.out.println("- 데이터 형식 검증");
            System.out.println("- 중복 데이터 확인");
            
            // ExecutionContext에 검증 결과를 저장한다
            chunkContext.getStepContext().getStepExecution()
                .getExecutionContext().put("validationStatus", "SUCCESS");
            
            return RepeatStatus.FINISHED;
        };
    }
    
    /**
     * Step 2: 일별 집계 Step이다.
     * 판매 데이터를 일별로 집계한다.
     */
    @Bean
    public Step dailyAggregationStep(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager,
                                     FlatFileItemReader<SalesTransaction> salesReader,
                                     SalesAggregator salesAggregator,
                                     FlatFileItemWriter<SalesAggregation> aggregationWriter) {
        return new StepBuilder("dailyAggregationStep", jobRepository)
                .<SalesTransaction, SalesAggregation>chunk(100, transactionManager)
                .reader(salesReader)
                .processor(salesAggregator)
                .writer(aggregationWriter)
                .build();
    }
    
    /**
     * Step 3: 월별 집계 Step이다.
     * 일별 집계 결과를 월별로 다시 집계한다.
     */
    @Bean
    public Step monthlyAggregationStep(JobRepository jobRepository,
                                       PlatformTransactionManager transactionManager) {
        return new StepBuilder("monthlyAggregationStep", jobRepository)
                .tasklet(monthlyAggregationTasklet(), transactionManager)
                .build();
    }
    
    /**
     * 월별 집계 Tasklet이다.
     */
    @Bean
    public Tasklet monthlyAggregationTasklet() {
        return (contribution, chunkContext) -> {
            System.out.println("월별 집계를 수행한다.");
            System.out.println("- 일별 데이터를 월 단위로 그룹화");
            System.out.println("- 월별 총 매출, 평균 거래액 계산");
            System.out.println("- 전월 대비 성장률 계산");
            
            return RepeatStatus.FINISHED;
        };
    }
    
    /**
     * Step 4: 리포트 생성 Step이다.
     * 집계 결과를 바탕으로 최종 리포트를 생성한다.
     */
    @Bean
    public Step reportGenerationStep(JobRepository jobRepository,
                                     PlatformTransactionManager transactionManager) {
        return new StepBuilder("reportGenerationStep", jobRepository)
                .tasklet(reportGenerationTasklet(), transactionManager)
                .build();
    }
    
    /**
     * 리포트 생성 Tasklet이다.
     */
    @Bean
    public Tasklet reportGenerationTasklet() {
        return (contribution, chunkContext) -> {
            System.out.println("최종 리포트를 생성한다.");
            System.out.println("- 일별/월별 집계 결과 통합");
            System.out.println("- 카테고리별 판매 분석");
            System.out.println("- 리포트 파일 생성: output/sales_report.txt");
            
            // 실제로는 리포트 파일을 생성하는 로직
            return RepeatStatus.FINISHED;
        };
    }
    
    /**
     * 판매 거래 데이터를 읽는 ItemReader다.
     */
    @Bean
    public FlatFileItemReader<SalesTransaction> salesReader() {
        return new FlatFileItemReaderBuilder<SalesTransaction>()
                .name("salesReader")
                .resource(new ClassPathResource("data/sales.csv"))
                .linesToSkip(1)
                .delimited()
                .names("id", "productId", "customerId", "transactionDate", "quantity", "unitPrice", "category", "region")
                .fieldSetMapper(new SalesTransactionFieldSetMapper())
                .build();
    }
    
    /**
     * SalesAggregator 빈을 생성한다.
     */
    @Bean
    public SalesAggregator salesAggregator() {
        return new SalesAggregator();
    }
    
    /**
     * 집계 결과를 파일로 출력하는 ItemWriter다.
     */
    @Bean
    public FlatFileItemWriter<SalesAggregation> aggregationWriter() {
        DelimitedLineAggregator<SalesAggregation> lineAggregator = new DelimitedLineAggregator<>();
        lineAggregator.setDelimiter(",");
        
        BeanWrapperFieldExtractor<SalesAggregation> fieldExtractor = new BeanWrapperFieldExtractor<>();
        fieldExtractor.setNames(new String[]{"date", "aggregationType", "category", "transactionCount", "totalAmount", "averageAmount"});
        lineAggregator.setFieldExtractor(fieldExtractor);
        
        return new FlatFileItemWriterBuilder<SalesAggregation>()
                .name("aggregationWriter")
                .resource(new FileSystemResource("output/sales_aggregation.csv"))
                .lineAggregator(lineAggregator)
                .headerCallback(writer -> writer.write("date,aggregationType,category,transactionCount,totalAmount,averageAmount"))
                .build();
    }
    
    /**
     * SalesTransaction을 위한 커스텀 FieldSetMapper다.
     * 날짜 변환 등의 특별한 처리를 수행한다.
     */
    private static class SalesTransactionFieldSetMapper implements FieldSetMapper<SalesTransaction> {
        
        private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        
        @Override
        public SalesTransaction mapFieldSet(FieldSet fieldSet) throws BindException {
            SalesTransaction transaction = new SalesTransaction();
            transaction.setId(fieldSet.readLong("id"));
            transaction.setProductId(fieldSet.readString("productId"));
            transaction.setCustomerId(fieldSet.readString("customerId"));
            
            String dateStr = fieldSet.readString("transactionDate");
            if (dateStr != null && !dateStr.isEmpty()) {
                transaction.setTransactionDate(LocalDate.parse(dateStr, dateFormatter));
            }
            
            transaction.setQuantity(fieldSet.readInt("quantity"));
            transaction.setUnitPrice(fieldSet.readDouble("unitPrice"));
            transaction.setCategory(fieldSet.readString("category"));
            transaction.setRegion(fieldSet.readString("region"));
            
            return transaction;
        }
    }
}