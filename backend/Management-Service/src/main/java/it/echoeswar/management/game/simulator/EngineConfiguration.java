package it.echoeswar.management.game.simulator;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configures the local executor used for match simulations.
 *
 * <p>The engine invocation remains separate from the transaction that creates the match.</p>
 */
@Configuration
@EnableAsync
public class EngineConfiguration {

    /**
     * Creates the bounded worker pool used by asynchronous match execution.
     * Keeping simulation work off request and scheduler threads prevents a slow engine run from
     * holding the transaction that created the match.
     */
    @Bean(name = "matchExecutionExecutor")
    public Executor matchExecutionExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("match-execution-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.initialize();
        return executor;
    }
}
