package com.task.batchsample.job.fault;

import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.annotation.OnSkipInProcess;
import org.springframework.batch.core.annotation.OnSkipInRead;
import org.springframework.batch.core.annotation.OnSkipInWrite;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.RetryContext;
import org.springframework.retry.RetryListener;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 배치 처리 중 발생하는 오류를 처리한다.
 * Skip, Retry 이벤트를 기록하고 관리한다.
 */
public class ErrorHandler implements SkipListener<Object, Object>, RetryListener, StepExecutionListener {
    
    private final List<ErrorRecord> errorRecords = new ArrayList<>();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * 읽기 중 스킵된 아이템을 처리한다.
     */
    @OnSkipInRead
    public void onSkipInRead(Throwable t) {
        ErrorRecord record = new ErrorRecord(
            ErrorType.SKIP_IN_READ,
            null,
            t.getClass().getSimpleName(),
            t.getMessage()
        );
        errorRecords.add(record);
        logError(record);
    }
    
    /**
     * 처리 중 스킵된 아이템을 처리한다.
     */
    @OnSkipInProcess
    public void onSkipInProcess(Object item, Throwable t) {
        ErrorRecord record = new ErrorRecord(
            ErrorType.SKIP_IN_PROCESS,
            item,
            t.getClass().getSimpleName(),
            t.getMessage()
        );
        errorRecords.add(record);
        logError(record);
    }
    
    /**
     * 쓰기 중 스킵된 아이템을 처리한다.
     */
    @OnSkipInWrite
    public void onSkipInWrite(Object item, Throwable t) {
        ErrorRecord record = new ErrorRecord(
            ErrorType.SKIP_IN_WRITE,
            item,
            t.getClass().getSimpleName(),
            t.getMessage()
        );
        errorRecords.add(record);
        logError(record);
    }
    
    /**
     * 재시도 전에 호출된다.
     */
    @Override
    public <T, E extends Throwable> boolean open(RetryContext context, RetryCallback<T, E> callback) {
        System.out.printf("재시도 시작 (시도 횟수: %d)%n", context.getRetryCount());
        return true;
    }
    
    /**
     * 재시도 후에 호출된다.
     */
    @Override
    public <T, E extends Throwable> void close(RetryContext context, RetryCallback<T, E> callback, Throwable throwable) {
        if (throwable == null) {
            System.out.printf("재시도 성공 (총 시도: %d회)%n", context.getRetryCount());
        } else {
            System.out.printf("재시도 실패 (총 시도: %d회): %s%n", 
                context.getRetryCount(), throwable.getMessage());
        }
    }
    
    /**
     * 재시도 중 오류 발생 시 호출된다.
     */
    @Override
    public <T, E extends Throwable> void onError(RetryContext context, RetryCallback<T, E> callback, Throwable throwable) {
        ErrorRecord record = new ErrorRecord(
            ErrorType.RETRY_ATTEMPT,
            context.getAttribute("item"),
            throwable.getClass().getSimpleName(),
            String.format("재시도 %d회차 실패: %s", context.getRetryCount(), throwable.getMessage())
        );
        errorRecords.add(record);
        logError(record);
    }
    
    /**
     * 오류를 로그에 기록한다.
     */
    private void logError(ErrorRecord record) {
        System.err.printf("[%s] %s - %s: %s (아이템: %s)%n",
            record.getTimestamp().format(formatter),
            record.getType(),
            record.getExceptionType(),
            record.getMessage(),
            record.getItem()
        );
    }
    
    /**
     * 오류 리포트를 파일로 저장한다.
     */
    public void generateErrorReport(StepExecution stepExecution) {
        String fileName = String.format("output/error_report_%s.txt", 
            stepExecution.getJobExecutionId());
        
        try (FileWriter writer = new FileWriter(fileName)) {
            writer.write("========== 배치 오류 리포트 ==========\n");
            writer.write(String.format("Job ID: %d\n", stepExecution.getJobExecutionId()));
            writer.write(String.format("Step: %s\n", stepExecution.getStepName()));
            writer.write(String.format("생성 시각: %s\n", LocalDateTime.now().format(formatter)));
            writer.write("=====================================\n\n");
            
            // 오류 유형별 집계
            writer.write("오류 유형별 집계:\n");
            for (ErrorType type : ErrorType.values()) {
                long count = errorRecords.stream()
                    .filter(r -> r.getType() == type)
                    .count();
                writer.write(String.format("  - %s: %d건\n", type, count));
            }
            writer.write("\n");
            
            // 상세 오류 내역
            writer.write("상세 오류 내역:\n");
            for (ErrorRecord record : errorRecords) {
                writer.write(String.format("[%s] %s\n", 
                    record.getTimestamp().format(formatter),
                    record.getType()));
                writer.write(String.format("  예외: %s\n", record.getExceptionType()));
                writer.write(String.format("  메시지: %s\n", record.getMessage()));
                writer.write(String.format("  아이템: %s\n", record.getItem()));
                writer.write("\n");
            }
            
            System.out.printf("오류 리포트가 생성되었다: %s%n", fileName);
            
        } catch (IOException e) {
            System.err.println("오류 리포트 생성 실패: " + e.getMessage());
        }
    }
    
    /**
     * 오류 기록을 초기화한다.
     */
    public void reset() {
        errorRecords.clear();
    }
    
    /**
     * 오류 기록 수를 반환한다.
     */
    public int getErrorCount() {
        return errorRecords.size();
    }
    
    /**
     * Step 실행 전에 호출된다.
     */
    @Override
    public void beforeStep(StepExecution stepExecution) {
        System.out.println("ErrorHandler: Step 시작 - " + stepExecution.getStepName());
        reset();
    }
    
    /**
     * Step 실행 후에 호출된다.
     */
    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        System.out.println("ErrorHandler: Step 종료 - " + stepExecution.getStepName());
        if (getErrorCount() > 0) {
            generateErrorReport(stepExecution);
        }
        return stepExecution.getExitStatus();
    }
    
    /**
     * 오류 유형을 정의한다.
     */
    public enum ErrorType {
        SKIP_IN_READ("읽기 스킵"),
        SKIP_IN_PROCESS("처리 스킵"),
        SKIP_IN_WRITE("쓰기 스킵"),
        RETRY_ATTEMPT("재시도");
        
        private final String description;
        
        ErrorType(String description) {
            this.description = description;
        }
        
        @Override
        public String toString() {
            return description;
        }
    }
    
    /**
     * 오류 기록을 담는 클래스다.
     */
    private static class ErrorRecord {
        private final ErrorType type;
        private final Object item;
        private final String exceptionType;
        private final String message;
        private final LocalDateTime timestamp;
        
        public ErrorRecord(ErrorType type, Object item, String exceptionType, String message) {
            this.type = type;
            this.item = item;
            this.exceptionType = exceptionType;
            this.message = message;
            this.timestamp = LocalDateTime.now();
        }
        
        public ErrorType getType() {
            return type;
        }
        
        public Object getItem() {
            return item;
        }
        
        public String getExceptionType() {
            return exceptionType;
        }
        
        public String getMessage() {
            return message;
        }
        
        public LocalDateTime getTimestamp() {
            return timestamp;
        }
    }
}