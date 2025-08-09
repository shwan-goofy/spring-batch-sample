package com.task.batchsample.job.parallel;

import com.task.batchsample.job.csv.Product;
import com.task.batchsample.job.csv.ProductProcessor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.transform.BeanWrapperFieldExtractor;
import org.springframework.batch.item.file.transform.DelimitedLineAggregator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * 병렬 처리 배치 Job을 구성한다.
 * 파티셔닝을 통해 대용량 데이터를 병렬로 처리한다.
 */
@Configuration
public class ParallelBatchJob {
    
    /**
     * 병렬 처리 Job을 정의한다.
     * 마스터 Step이 여러 워커 Step을 병렬로 실행한다.
     */
    @Bean
    public Job parallelJob(JobRepository jobRepository, Step partitionStep) {
        return new JobBuilder("parallelJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(partitionStep)
                .build();
    }
    
    /**
     * 파티션 마스터 Step이다.
     * 데이터를 분할하고 워커 Step들을 관리한다.
     */
    @Bean
    public Step partitionStep(JobRepository jobRepository,
                              Step workerStep,
                              TaskExecutor taskExecutor) {
        
        // 파티션 핸들러를 구성한다
        TaskExecutorPartitionHandler partitionHandler = new TaskExecutorPartitionHandler();
        partitionHandler.setStep(workerStep);
        partitionHandler.setTaskExecutor(taskExecutor);
        partitionHandler.setGridSize(4); // 4개 파티션으로 분할
        
        return new StepBuilder("partitionStep", jobRepository)
                .partitioner("workerStep", new PartitionStrategy(1, 1000))
                .partitionHandler(partitionHandler)
                .build();
    }
    
    /**
     * 워커 Step이다.
     * 각 파티션을 독립적으로 처리한다.
     */
    @Bean
    public Step workerStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager,
                           FlatFileItemReader<Product> partitionReader,
                           ProductProcessor productProcessor,
                           FlatFileItemWriter<Product> partitionWriter) {
        return new StepBuilder("workerStep", jobRepository)
                .<Product, Product>chunk(50, transactionManager)
                .reader(partitionReader)
                .processor(productProcessor)
                .writer(partitionWriter)
                .build();
    }
    
    /**
     * 파티션별 ItemReader다.
     * ExecutionContext에서 범위를 읽어 해당 데이터만 처리한다.
     */
    @Bean
    @StepScope
    public FlatFileItemReader<Product> partitionReader(
            @Value("#{stepExecutionContext['minValue']}") Integer minValue,
            @Value("#{stepExecutionContext['maxValue']}") Integer maxValue,
            @Value("#{stepExecutionContext['partitionNumber']}") Integer partitionNumber) {
        
        System.out.printf("파티션 %d Reader 생성: 범위 [%d - %d]%n", 
            partitionNumber, minValue, maxValue);
        
        return new FlatFileItemReaderBuilder<Product>()
                .name("partitionReader" + partitionNumber)
                .resource(new ClassPathResource("data/products.csv"))
                .linesToSkip(1)
                .delimited()
                .names("id", "name", "category", "originalPrice")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<Product>() {{
                    setTargetType(Product.class);
                }})
                .build();
    }
    
    /**
     * 파티션별 ItemWriter다.
     * 각 파티션의 결과를 별도 파일로 출력한다.
     */
    @Bean
    @StepScope
    public FlatFileItemWriter<Product> partitionWriter(
            @Value("#{stepExecutionContext['partitionNumber']}") Integer partitionNumber) {
        
        DelimitedLineAggregator<Product> lineAggregator = new DelimitedLineAggregator<>();
        lineAggregator.setDelimiter(",");
        
        BeanWrapperFieldExtractor<Product> fieldExtractor = new BeanWrapperFieldExtractor<>();
        fieldExtractor.setNames(new String[]{"id", "name", "category", "originalPrice", "discountRate", "finalPrice", "status"});
        lineAggregator.setFieldExtractor(fieldExtractor);
        
        return new FlatFileItemWriterBuilder<Product>()
                .name("partitionWriter" + partitionNumber)
                .resource(new FileSystemResource("output/products_partition_" + partitionNumber + ".csv"))
                .lineAggregator(lineAggregator)
                .headerCallback(writer -> writer.write("id,name,category,originalPrice,discountRate,finalPrice,status"))
                .build();
    }
}