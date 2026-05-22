package org.dxc.userservice.shared.adapter.out.persistence.jpa.transactions;

import org.aopalliance.intercept.MethodInterceptor;
import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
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