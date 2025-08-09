package com.task.batchsample.job.parallel;

import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;

import java.util.HashMap;
import java.util.Map;

/**
 * 데이터 파티션 전략을 구현한다.
 * 범위 기반으로 데이터를 N개의 파티션으로 분할한다.
 */
public class PartitionStrategy implements Partitioner {
    
    private int minValue;
    private int maxValue;
    
    /**
     * 파티션 전략을 생성한다.
     * 
     * @param minValue 데이터 범위의 최소값
     * @param maxValue 데이터 범위의 최대값
     */
    public PartitionStrategy(int minValue, int maxValue) {
        this.minValue = minValue;
        this.maxValue = maxValue;
    }
    
    /**
     * 데이터를 gridSize만큼의 파티션으로 분할한다.
     * 각 파티션은 고유한 범위를 가진다.
     * 
     * @param gridSize 생성할 파티션 수
     * @return 파티션별 ExecutionContext 맵
     */
    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        Map<String, ExecutionContext> partitions = new HashMap<>();
        
        int totalRange = maxValue - minValue + 1;
        int targetSize = (totalRange + gridSize - 1) / gridSize; // 올림 처리
        
        int currentMin = minValue;
        int partitionNumber = 0;
        
        while (currentMin <= maxValue) {
            ExecutionContext context = new ExecutionContext();
            
            int currentMax = Math.min(currentMin + targetSize - 1, maxValue);
            
            // 각 파티션의 범위를 ExecutionContext에 저장한다
            context.putInt("minValue", currentMin);
            context.putInt("maxValue", currentMax);
            context.putInt("partitionNumber", partitionNumber);
            context.putString("partitionName", "partition-" + partitionNumber);
            
            // 파티션 정보를 로깅한다
            System.out.printf("파티션 %d 생성: 범위 [%d - %d]%n", 
                partitionNumber, currentMin, currentMax);
            
            partitions.put("partition" + partitionNumber, context);
            
            currentMin = currentMax + 1;
            partitionNumber++;
        }
        
        System.out.printf("총 %d개의 파티션이 생성되었다.%n", partitions.size());
        
        return partitions;
    }
    
    /**
     * 해시 기반 파티션 전략을 생성한다.
     * ID를 파티션 수로 나눈 나머지를 기준으로 분할한다.
     */
    public static Map<String, ExecutionContext> hashPartition(int gridSize, int totalRecords) {
        Map<String, ExecutionContext> partitions = new HashMap<>();
        
        for (int i = 0; i < gridSize; i++) {
            ExecutionContext context = new ExecutionContext();
            context.putInt("partitionNumber", i);
            context.putInt("gridSize", gridSize);
            context.putString("partitionType", "HASH");
            context.putString("partitionName", "hash-partition-" + i);
            
            partitions.put("hashPartition" + i, context);
        }
        
        return partitions;
    }
}