package com.task.batchsample.common;

import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.item.ExecutionContext;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 배치 처리에 필요한 유틸리티 메서드를 제공한다.
 */
public class BatchUtils {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /**
     * 고유한 Job 파라미터를 생성한다.
     * 동일 Job의 중복 실행을 방지한다.
     */
    public static JobParameters createUniqueJobParameters() {
        return new JobParametersBuilder()
                .addString("runId", UUID.randomUUID().toString())
                .addString("timestamp", LocalDateTime.now().format(DATETIME_FORMATTER))
                .toJobParameters();
    }
    
    /**
     * 날짜 기반 Job 파라미터를 생성한다.
     */
    public static JobParameters createDateJobParameters(LocalDate date) {
        return new JobParametersBuilder()
                .addString("date", date.format(DATE_FORMATTER))
                .addString("runId", UUID.randomUUID().toString())
                .toJobParameters();
    }
    
    /**
     * 출력 디렉토리를 생성한다.
     * 디렉토리가 없으면 생성하고, 있으면 그대로 사용한다.
     */
    public static void createOutputDirectory(String directoryPath) {
        try {
            Path path = Paths.get(directoryPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                System.out.printf("출력 디렉토리 생성: %s%n", directoryPath);
            }
        } catch (IOException e) {
            System.err.printf("디렉토리 생성 실패: %s - %s%n", directoryPath, e.getMessage());
        }
    }
    
    /**
     * 파일의 체크섬을 계산한다.
     * 데이터 무결성 검증에 사용한다.
     */
    public static String calculateChecksum(String filePath) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] fileBytes = Files.readAllBytes(Paths.get(filePath));
            byte[] digest = md.digest(fileBytes);
            
            StringBuilder checksum = new StringBuilder();
            for (byte b : digest) {
                checksum.append(String.format("%02x", b));
            }
            
            return checksum.toString();
        } catch (IOException | NoSuchAlgorithmException e) {
            System.err.printf("체크섬 계산 실패: %s%n", e.getMessage());
            return "ERROR";
        }
    }
    
    /**
     * ExecutionContext에서 안전하게 값을 읽는다.
     */
    public static String getStringFromContext(ExecutionContext context, String key, String defaultValue) {
        if (context == null || key == null) {
            return defaultValue;
        }
        
        Object value = context.get(key);
        return value != null ? value.toString() : defaultValue;
    }
    
    /**
     * ExecutionContext에서 안전하게 정수를 읽는다.
     */
    public static int getIntFromContext(ExecutionContext context, String key, int defaultValue) {
        if (context == null || key == null) {
            return defaultValue;
        }
        
        Object value = context.get(key);
        if (value instanceof Integer) {
            return (Integer) value;
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        
        return defaultValue;
    }
    
    /**
     * 파일 크기를 읽기 쉬운 형식으로 변환한다.
     */
    public static String formatFileSize(long sizeInBytes) {
        if (sizeInBytes < 1024) {
            return sizeInBytes + " B";
        } else if (sizeInBytes < 1024 * 1024) {
            return String.format("%.2f KB", sizeInBytes / 1024.0);
        } else if (sizeInBytes < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", sizeInBytes / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", sizeInBytes / (1024.0 * 1024 * 1024));
        }
    }
    
    /**
     * 파일 정보를 출력한다.
     */
    public static void printFileInfo(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            System.out.printf("파일: %s%n", file.getName());
            System.out.printf("  - 경로: %s%n", file.getAbsolutePath());
            System.out.printf("  - 크기: %s%n", formatFileSize(file.length()));
            System.out.printf("  - 수정일: %s%n", 
                LocalDateTime.ofEpochSecond(file.lastModified() / 1000, 0, 
                    java.time.ZoneOffset.UTC).format(DATETIME_FORMATTER));
        } else {
            System.out.printf("파일이 존재하지 않는다: %s%n", filePath);
        }
    }
    
    /**
     * 처리 속도를 계산한다.
     */
    public static double calculateThroughput(int itemCount, long durationInMillis) {
        if (durationInMillis == 0) {
            return 0;
        }
        
        double durationInSeconds = durationInMillis / 1000.0;
        return itemCount / durationInSeconds;
    }
    
    /**
     * 진행률을 표시한다.
     */
    public static void printProgress(int current, int total) {
        if (total <= 0) {
            return;
        }
        
        int percentage = (current * 100) / total;
        int progressBarLength = 50;
        int filled = (progressBarLength * current) / total;
        
        StringBuilder progressBar = new StringBuilder("[");
        for (int i = 0; i < progressBarLength; i++) {
            if (i < filled) {
                progressBar.append("=");
            } else if (i == filled) {
                progressBar.append(">");
            } else {
                progressBar.append(" ");
            }
        }
        progressBar.append("]");
        
        System.out.printf("\r진행률: %s %d%% (%d/%d)", 
            progressBar.toString(), percentage, current, total);
        
        if (current == total) {
            System.out.println(" 완료!");
        }
    }
    
    /**
     * 재시작 가능 여부를 확인한다.
     */
    public static boolean isRestartable(String jobName, ExecutionContext context) {
        // ExecutionContext에 저장된 상태 정보로 재시작 가능 여부를 판단한다
        String status = getStringFromContext(context, "status", "UNKNOWN");
        return !"COMPLETED".equals(status) && !"ABANDONED".equals(status);
    }
}