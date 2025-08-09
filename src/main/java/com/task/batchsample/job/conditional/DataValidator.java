package com.task.batchsample.job.conditional;

import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.job.flow.JobExecutionDecider;
import org.springframework.batch.core.job.flow.FlowExecutionStatus;

/**
 * 데이터 검증 로직을 구현한다.
 * 검증 결과에 따라 Job 흐름을 결정한다.
 */
public class DataValidator implements JobExecutionDecider, StepExecutionListener {
    
    private ValidationLevel validationLevel = ValidationLevel.NORMAL;
    private int errorCount = 0;
    private int warningCount = 0;
    
    /**
     * 검증 수준을 정의한다.
     */
    public enum ValidationLevel {
        STRICT,  // 엄격한 검증
        NORMAL,  // 일반 검증
        LENIENT  // 관대한 검증
    }
    
    /**
     * 검증 결과를 정의한다.
     */
    public enum ValidationResult {
        SUCCESS,  // 검증 성공
        WARNING,  // 경고 발생
        FAILURE   // 검증 실패
    }
    
    /**
     * Job 실행 흐름을 결정한다.
     * 검증 결과에 따라 다음 Step을 선택한다.
     */
    @Override
    public FlowExecutionStatus decide(org.springframework.batch.core.JobExecution jobExecution,
                                      StepExecution stepExecution) {
        
        // ExecutionContext에서 검증 결과를 읽는다
        String validationResult = stepExecution.getExecutionContext()
                .getString("validationResult", "UNKNOWN");
        
        System.out.printf("검증 결과: %s (오류: %d, 경고: %d)%n", 
            validationResult, errorCount, warningCount);
        
        // 검증 결과에 따라 흐름을 결정한다
        switch (validationResult) {
            case "SUCCESS":
                return new FlowExecutionStatus("SUCCESS");
            case "WARNING":
                return new FlowExecutionStatus("WARNING");
            case "FAILURE":
                return new FlowExecutionStatus("FAILURE");
            default:
                return FlowExecutionStatus.FAILED;
        }
    }
    
    /**
     * 데이터를 검증한다.
     * 검증 수준에 따라 다른 기준을 적용한다.
     */
    public ValidationResult validateData(Object data) {
        if (data == null) {
            errorCount++;
            return ValidationResult.FAILURE;
        }
        
        // 검증 수준에 따른 처리
        switch (validationLevel) {
            case STRICT:
                return strictValidation(data);
            case NORMAL:
                return normalValidation(data);
            case LENIENT:
                return lenientValidation(data);
            default:
                return ValidationResult.WARNING;
        }
    }
    
    /**
     * 엄격한 검증을 수행한다.
     */
    private ValidationResult strictValidation(Object data) {
        // 모든 필드가 완벽해야 한다
        if (!isComplete(data)) {
            errorCount++;
            return ValidationResult.FAILURE;
        }
        if (!isAccurate(data)) {
            warningCount++;
            return ValidationResult.WARNING;
        }
        return ValidationResult.SUCCESS;
    }
    
    /**
     * 일반 검증을 수행한다.
     */
    private ValidationResult normalValidation(Object data) {
        // 핵심 필드만 검증한다
        if (!isValid(data)) {
            errorCount++;
            return ValidationResult.FAILURE;
        }
        if (!isComplete(data)) {
            warningCount++;
            return ValidationResult.WARNING;
        }
        return ValidationResult.SUCCESS;
    }
    
    /**
     * 관대한 검증을 수행한다.
     */
    private ValidationResult lenientValidation(Object data) {
        // 최소한의 검증만 수행한다
        if (!isMinimallyValid(data)) {
            warningCount++;
            return ValidationResult.WARNING;
        }
        return ValidationResult.SUCCESS;
    }
    
    /**
     * 데이터 완전성을 검사한다.
     */
    private boolean isComplete(Object data) {
        // 실제 구현에서는 데이터의 모든 필수 필드를 검사한다
        return data.toString().length() > 10;
    }
    
    /**
     * 데이터 정확성을 검사한다.
     */
    private boolean isAccurate(Object data) {
        // 실제 구현에서는 데이터의 형식과 범위를 검사한다
        return !data.toString().contains("ERROR");
    }
    
    /**
     * 데이터 유효성을 검사한다.
     */
    private boolean isValid(Object data) {
        // 실제 구현에서는 비즈니스 규칙을 검사한다
        return data.toString().length() > 5;
    }
    
    /**
     * 최소 유효성을 검사한다.
     */
    private boolean isMinimallyValid(Object data) {
        // 실제 구현에서는 최소한의 요구사항만 검사한다
        return data.toString().length() > 0;
    }
    
    @Override
    public void beforeStep(StepExecution stepExecution) {
        // Step 시작 전 초기화
        errorCount = 0;
        warningCount = 0;
        System.out.println("데이터 검증을 시작한다.");
    }
    
    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        // 검증 결과를 ExecutionContext에 저장한다
        String result;
        if (errorCount > 0) {
            result = "FAILURE";
        } else if (warningCount > 0) {
            result = "WARNING";
        } else {
            result = "SUCCESS";
        }
        
        stepExecution.getExecutionContext().putString("validationResult", result);
        stepExecution.getExecutionContext().putInt("errorCount", errorCount);
        stepExecution.getExecutionContext().putInt("warningCount", warningCount);
        
        System.out.printf("데이터 검증 완료: %s%n", result);
        
        return ExitStatus.COMPLETED;
    }
    
    // Getters and Setters
    public ValidationLevel getValidationLevel() {
        return validationLevel;
    }
    
    public void setValidationLevel(ValidationLevel validationLevel) {
        this.validationLevel = validationLevel;
    }
    
    public int getErrorCount() {
        return errorCount;
    }
    
    public int getWarningCount() {
        return warningCount;
    }
}