package com.mini.library.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 异步线程池（供 ReaderService 的冻结检查使用）。
 * Bean 名称 "libraryExecutor" 与 @Async 注解保持一致。
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean("libraryExecutor")
    public Executor libraryExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("library-async-");
        executor.initialize();
        return executor;
    }
}
