package org.dxc.userservice.config;

import org.aopalliance.intercept.MethodInterceptor;
import org.dxc.userservice.seedwork.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.seedwork.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Wraps every command handler in a transactional AOP proxy.
 *
 * <p>Uses Spring's {@link ProxyFactory} which preserves ALL interfaces of the
 * original bean — allowing injection by specific sub-interfaces like
 * {@code ICreateUserHandler} in addition to the generic {@code IReturnCommandHandler}.
 *
 * <h3>Transaction strategy — three tiers, each with a distinct purpose</h3>
 * <ol>
 *   <li><strong>This processor (write commands)</strong> — wraps every
 *       {@link IVoidCommandHandler} and {@link IReturnCommandHandler} in a
 *       {@link org.springframework.transaction.support.TransactionTemplate} proxy.
 *       One transaction per command invocation. {@link IBulkCommandHandler} and
 *       {@code IEventDrivenHandler} are deliberately excluded — the former manages
 *       its own per-row isolation; the latter performs no DB writes and must not
 *       hold a connection open during blocking I/O.</li>
 *   <li><strong>{@link org.springframework.transaction.support.TransactionTemplate} in
 *       {@code ImportUsersHandler}</strong> — provides per-row transaction isolation
 *       for the import_users slice. Each row commits independently so a failure on
 *       row N does not roll back already-committed rows. {@code ImportUsersHandler}
 *       implements {@code IBulkCommandHandler} and is therefore skipped by tier 1;
 *       it manages its own boundary via an injected {@code TransactionTemplate}.</li>
 *   <li><strong>{@code @Transactional(readOnly = true)} on query adapters</strong> —
 *       applied directly to read-side JPA adapters (e.g. {@code GetUserByIdJpaAdapter}).
 *       Read-only transactions bypass the write lock overhead and allow Hibernate
 *       to skip dirty-checking. Query handlers carry no transaction because they
 *       never write.</li>
 * </ol>
 * <p>Do not add a fourth mechanism. Any new transactional requirement belongs
 * in one of these three tiers.
 */
@Component
public class TransactionalDecoratorProcessor implements BeanPostProcessor {

    private final TransactionTemplate transactionTemplate;

    public TransactionalDecoratorProcessor(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (!(bean instanceof IReturnCommandHandler<?, ?>) && !(bean instanceof IVoidCommandHandler<?>))
            return bean;

        ProxyFactory factory = new ProxyFactory(bean);
        factory.addAdvice((MethodInterceptor) invocation -> {
            if (!"handle".equals(invocation.getMethod().getName()))
                return invocation.proceed();

            return transactionTemplate.execute(status -> {
                try {
                    return invocation.proceed();
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable e) {
                    throw new RuntimeException("Unexpected error in transactional proxy", e);
                }
            });
        });

        return factory.getProxy();
    }
}
