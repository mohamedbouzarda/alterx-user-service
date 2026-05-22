package org.dxc.userservice.shared.adapter.out.config;

import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Proxy;

/**
 * BeanPostProcessor that wraps every command handler in a transactional proxy.
 *
 * <p>This is the reason Handlers have NO {@code @Transactional} and NO {@code @Service}.
 * Instead of relying on annotation-based AOP proxies (which require Spring to scan
 * and instrument each class individually), this processor intercepts every bean
 * that implements {@link IVoidCommandHandler} or {@link IReturnCommandHandler}
 * and wraps it in a JDK dynamic proxy that opens a transaction before
 * {@code handle()} and commits/rolls back after.
 *
 * <h3>Why not just use @Transactional on handlers?</h3>
 * <ul>
 *   <li>Handlers are registered via {@link ApplicationLayerScannerConfig}, not
 *       component scan — Spring's AOP proxy for {@code @Transactional} only
 *       activates on beans created via component scan or {@code @Bean} methods.</li>
 *   <li>Keeping handlers framework-free makes them trivially testable without
 *       a Spring context — no transaction proxy, no AOP, just plain Java.</li>
 *   <li>The transaction boundary is explicit and centralized here, not scattered
 *       across handler implementations.</li>
 * </ul>
 *
 * <h3>Query handlers</h3>
 * <p>{@link org.dxc.userservice.shared.application.ports.in.IQueryHandler} is
 * intentionally excluded — read adapters manage their own
 * {@code @Transactional(readOnly = true)} transactions independently.
 */
@Component
public class TransactionalDecoratorProcessor implements BeanPostProcessor {

    private final TransactionTemplate transactionTemplate;

    public TransactionalDecoratorProcessor(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {

        // ── Wrap IVoidCommandHandler ──────────────────────────────────────────
        if (bean instanceof IVoidCommandHandler<?> handler) {
            return Proxy.newProxyInstance(
                    bean.getClass().getClassLoader(),
                    new Class[]{IVoidCommandHandler.class},
                    (proxy, method, args) -> {
                        if ("handle".equals(method.getName())) {
                            transactionTemplate.executeWithoutResult(
                                    status -> ((IVoidCommandHandler<Object>) handler)
                                            .handle(args[0]));
                            return null;
                        }
                        return method.invoke(handler, args);
                    }
            );
        }

        // ── Wrap IReturnCommandHandler ────────────────────────────────────────
        if (bean instanceof IReturnCommandHandler<?, ?> handler) {
            return Proxy.newProxyInstance(
                    bean.getClass().getClassLoader(),
                    new Class[]{IReturnCommandHandler.class},
                    (proxy, method, args) -> {
                        if ("handle".equals(method.getName())) {
                            return transactionTemplate.execute(
                                    status -> ((IReturnCommandHandler<Object, Object>) handler)
                                            .handle(args[0]));
                        }
                        return method.invoke(handler, args);
                    }
            );
        }

        return bean;
    }
}