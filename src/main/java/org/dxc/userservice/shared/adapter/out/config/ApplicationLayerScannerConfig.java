package org.dxc.userservice.shared.adapter.out.config;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.beans.factory.support.RootBeanDefinition;
import org.springframework.core.type.filter.AssignableTypeFilter;

import java.util.Set;

/**
 * Registers all application-layer handlers as Spring beans without
 * requiring {@code @Service} or {@code @Component} on handler classes.
 *
 * <p>Handlers implement {@link IVoidCommandHandler}, {@link IReturnCommandHandler},
 * or {@link IQueryHandler} but carry no Spring annotations — this keeps the
 * application layer 100% framework-free and independently testable.
 *
 * <p>This {@link BeanDefinitionRegistryPostProcessor} scans the
 * {@code org.dxc.userservice} package for classes implementing any of the
 * three handler interfaces and registers each as a singleton bean before
 * the application context is fully started. The bean name is the simple
 * class name in camelCase (e.g. {@code createUserHandler}).
 *
 * <p>After registration, {@link TransactionalDecoratorProcessor} wraps
 * command handler beans in a transactional proxy automatically.
 */
@Configuration
public class ApplicationLayerScannerConfig implements BeanDefinitionRegistryPostProcessor {

    private static final String BASE_PACKAGE = "org.dxc.userservice";

    @Override
    public void postProcessBeanDefinitionRegistry(BeanDefinitionRegistry registry) {
        scanAndRegister(registry, IVoidCommandHandler.class);
        scanAndRegister(registry, IReturnCommandHandler.class);
        scanAndRegister(registry, IQueryHandler.class);
    }

    private void scanAndRegister(BeanDefinitionRegistry registry, Class<?> handlerInterface) {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(handlerInterface));

        Set<BeanDefinition> candidates = scanner.findCandidateComponents(BASE_PACKAGE);

        for (BeanDefinition candidate : candidates) {
            try {
                Class<?> handlerClass = Class.forName(candidate.getBeanClassName());

                // Skip interfaces and abstract classes — only register concrete implementations
                if (handlerClass.isInterface() || java.lang.reflect.Modifier.isAbstract(handlerClass.getModifiers())) {
                    continue;
                }

                String beanName = toBeanName(handlerClass.getSimpleName());

                if (!registry.containsBeanDefinition(beanName)) {
                    RootBeanDefinition beanDef = new RootBeanDefinition(handlerClass);
                    beanDef.setScope(BeanDefinition.SCOPE_SINGLETON);
                    registry.registerBeanDefinition(beanName, beanDef);
                }
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(
                        "Failed to load handler class: " + candidate.getBeanClassName(), e);
            }
        }
    }

    /**
     * Converts a PascalCase class name to a camelCase bean name.
     * e.g. "CreateUserHandler" → "createUserHandler"
     */
    private String toBeanName(String className) {
        if (className == null || className.isEmpty()) return className;
        return Character.toLowerCase(className.charAt(0)) + className.substring(1);
    }

    @Override
    public void postProcessBeanFactory(
            org.springframework.beans.factory.config.ConfigurableListableBeanFactory beanFactory) {
        // No additional processing needed
    }
}