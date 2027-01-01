package com.juny.mall.product.application.support;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 事务后置执行器：有事务注册 afterCommit，无事务立即执行。
 * <p>
 * Created by jun.Y on 2026/12/31
 */
@Component
public class AfterCommitExecutor {

    public void execute(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            task.run();
                        }
                    }
            );
        } else {
            task.run();
        }
    }
}
