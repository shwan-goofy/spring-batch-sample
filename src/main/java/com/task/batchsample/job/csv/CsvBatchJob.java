package com.task.batchsample.job.csv;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.transform.BeanWrapperFieldExtractor;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * CSV 파일 처리 배치 Job을 구성한다.
 * 상품 데이터를 읽어 할인가를 계산하고 새로운 CSV 파일로 출력한다.
 */
@Configuration
public class CsvBatchJob {
    
    /**
     * CSV 처리 Job을 정의한다.
     * Reader → Processor → Writer 구조의 Step을 포함한다.
     */
    @Bean
    public Job csvProcessingJob(JobRepository jobRepository, Step csvProcessingStep) {
        return new JobBuilder("csvProcessingJob", jobRepository)
                .incrementer(new RunIdIncrementer()) // Job 실행마다 고유 ID 생성
                .start(csvProcessingStep)
                .build();
    }
    
    /**
     * CSV 처리 Step을 정의한다.
     * Chunk 기반으로 10개씩 데이터를 처리한다.
     */
    @Bean
    public Step csvProcessingStep(JobRepository jobRepository,
                                   PlatformTransactionManager transactionManager,
                                   FlatFileItemReader<Product> csvReader,
                                   ProductProcessor productProcessor,
                                   FlatFileItemWriter<Product> csvWriter) {
        return new StepBuilder("csvProcessingStep", jobRepository)
                .<Product, Product>chunk(10, transactionManager) // 10개 단위로 처리
                .reader(csvReader)
                .processor(productProcessor)
                .writer(csvWriter)
                .faultTolerant() // 오류 허용 설정
                .skipLimit(5) // 최대 5개까지 스킵 허용
                .skip(Exception.class) // 모든 예외 스킵
                .build();
    }
    
    /**
     * CSV 파일을 읽는 ItemReader를 구성한다.
     * products.csv 파일에서 상품 데이터를 읽는다.
     */
    @Bean
    public FlatFileItemReader<Product> csvReader() {
        return new FlatFileItemReaderBuilder<Product>()
                .name("csvReader")
                .resource(new ClassPathResource("data/products.csv"))
                .linesToSkip(1) // 헤더 라인 스킵
                .delimited()
                .names("id", "name", "category", "originalPrice")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<Product>() {{
                    setTargetType(Product.class);
                }})
                .build();
    }
    
    /**
     * ProductProcessor 빈을 생성한다.
     */
    @Bean
    public ProductProcessor productProcessor() {
        return new ProductProcessor();
    }
    
    /**
     * CSV 파일을 쓰는 ItemWriter를 구성한다.
     * 처리된 상품 데이터를 products_processed.csv로 출력한다.
     */
    @Bean
    public FlatFileItemWriter<Product> csvWriter() {
        // DelimitedLineAggregator를 사용하여 CSV 형식으로 출력한다
        DelimitedLineAggregator<Product> lineAggregator = new DelimitedLineAggregator<>();
        lineAggregator.setDelimiter(",");
        
        // BeanWrapperFieldExtractor를 사용하여 필드를 추출한다
        BeanWrapperFieldExtractor<Product> fieldExtractor = new BeanWrapperFieldExtractor<>();
        fieldExtractor.setNames(new String[]{"id", "name", "category", "originalPrice", "discountRate", "finalPrice", "status"});
        lineAggregator.setFieldExtractor(fieldExtractor);
        
        return new FlatFileItemWriterBuilder<Product>()
                .name("csvWriter")
                .resource(new FileSystemResource("output/products_processed.csv"))
                .lineAggregator(lineAggregator)
                .headerCallback(writer -> writer.write("id,name,category,originalPrice,discountRate,finalPrice,status"))
                .build();
    }
}