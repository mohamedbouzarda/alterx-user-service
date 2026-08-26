package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.outbox.features.commands.create_outbox_event.application.CreateOutboxEventCommand;
import org.dxc.userservice.outbox.features.commands.create_outbox_event.application.port.in.ICreateOutboxEventHandler;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.seedwork.domain.events.IDomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ResolvableType;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Persists selected integration-event contracts in the transactional outbox.
 *
 * <p>At startup this adapter discovers {@link PublishToOutbox} declarations and validates each
 * mapping before the application accepts traffic. Flat record contracts use strict automatic
 * property mapping. Contracts that need conversion or derived values declare a typed
 * {@link OutboxEventMapper} implementation instead.</p>
 */
@Primary
@Component
public class AnnotationDrivenOutboxEventPublisher implements IEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AnnotationDrivenOutboxEventPublisher.class);

    private final ICreateOutboxEventHandler createOutboxEventHandler;
    private final ObjectMapper objectMapper;
    private final Map<Class<? extends IDomainEvent>, OutboxMapping> mappings;

    public AnnotationDrivenOutboxEventPublisher(
            ICreateOutboxEventHandler createOutboxEventHandler,
            ObjectMapper objectMapper,
            List<OutboxEventMapper<?, ?>> explicitMappers,
            @Value("${user-service.outbox.integration-event-base-package:org.dxc.userservice.user.features}") String basePackage
    ) {
        this.createOutboxEventHandler = createOutboxEventHandler;
        this.objectMapper = objectMapper;
        this.mappings = scanMappings(basePackage, explicitMappers);
        log.info("Registered {} outbox integration event mapping(s)", mappings.size());
    }

    /**
     * Serializes and persists every mapped domain event in the current transaction's outbox.
     *
     * <p>Domain-only events without a {@link PublishToOutbox} mapping are deliberately ignored.</p>
     *
     * @param events domain events raised by the aggregate
     */
    @Override
    @Transactional
    public void publishAll(List<IDomainEvent> events) {
        for (IDomainEvent domainEvent : events) {
            Optional<OutboxMapping> mapping = findMapping(domainEvent);
            if (mapping.isEmpty()) {
                log.debug("Skipping domain-only event [{}]", domainEvent.getClass().getSimpleName());
                continue;
            }

            OutboxMapping outboxMapping = mapping.get();
            writeToOutbox(domainEvent, outboxMapping.toIntegrationEvent(domainEvent), outboxMapping);
        }
    }

    private void writeToOutbox(IDomainEvent domainEvent, Object integrationEvent, OutboxMapping mapping) {
        try {
            String payload = objectMapper.writeValueAsString(integrationEvent);
            createOutboxEventHandler.handle(new CreateOutboxEventCommand(
                    domainEvent.getEventId(),
                    mapping.eventType(),
                    domainEvent.getAggregateRootId(),
                    payload,
                    domainEvent.getOccurredOn()
            ));
            log.debug("Wrote integration event [{}] to outbox for aggregateId={}",
                    mapping.eventType(), domainEvent.getAggregateRootId());
        } catch (Exception exception) {
            throw new IllegalStateException("Outbox write failed; rolling back transaction", exception);
        }
    }

    private Optional<OutboxMapping> findMapping(IDomainEvent domainEvent) {
        OutboxMapping exactMapping = mappings.get(domainEvent.getClass());
        if (exactMapping != null) {
            return Optional.of(exactMapping);
        }
        return mappings.entrySet().stream()
                .filter(entry -> entry.getKey().isAssignableFrom(domainEvent.getClass()))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    private Map<Class<? extends IDomainEvent>, OutboxMapping> scanMappings(
            String basePackage,
            List<OutboxEventMapper<?, ?>> explicitMappers
    ) {
        Map<Class<?>, OutboxEventMapper<?, ?>> mappersByClass = explicitMappers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        mapper -> mapper.getClass(),
                        mapper -> mapper,
                        (first, second) -> {
                            throw new BeanCreationException("Duplicate outbox mapper bean "
                                    + first.getClass().getName());
                        }
                ));

        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(PublishToOutbox.class));

        Map<Class<? extends IDomainEvent>, OutboxMapping> discoveredMappings = new HashMap<>();
        for (var beanDefinition : scanner.findCandidateComponents(basePackage)) {
            String className = beanDefinition.getBeanClassName();
            if (className != null) {
                registerMapping(className, mappersByClass, discoveredMappings);
            }
        }
        return Map.copyOf(discoveredMappings);
    }

    private void registerMapping(
            String integrationEventClassName,
            Map<Class<?>, OutboxEventMapper<?, ?>> mappersByClass,
            Map<Class<? extends IDomainEvent>, OutboxMapping> discoveredMappings
    ) {
        try {
            Class<?> integrationEventClass = Class.forName(integrationEventClassName);
            PublishToOutbox annotation = integrationEventClass.getAnnotation(PublishToOutbox.class);
            Class<? extends IDomainEvent> domainEventClass = annotation.domainEvent();
            if (annotation.eventType().isBlank()) {
                throw new BeanCreationException(integrationEventClassName, "eventType must not be blank");
            }

            OutboxMapping mapping = annotation.mapper().equals(AutomaticOutboxEventMapper.class)
                    ? automaticMapping(domainEventClass, integrationEventClass, annotation.eventType())
                    : explicitMapping(domainEventClass, integrationEventClass, annotation, mappersByClass);

            OutboxMapping previous = discoveredMappings.put(domainEventClass, mapping);
            if (previous != null) {
                throw new BeanCreationException(integrationEventClassName,
                        "Duplicate @PublishToOutbox mapping for " + domainEventClass.getName());
            }
        } catch (ClassNotFoundException exception) {
            throw new BeanCreationException(integrationEventClassName,
                    "Could not load outbox integration event", exception);
        }
    }

    private OutboxMapping automaticMapping(
            Class<? extends IDomainEvent> domainEventClass,
            Class<?> integrationEventClass,
            String eventType
    ) {
        return new OutboxMapping(eventType,
                new AutomaticRecordMapping(domainEventClass, integrationEventClass)::map);
    }

    private OutboxMapping explicitMapping(
            Class<? extends IDomainEvent> domainEventClass,
            Class<?> integrationEventClass,
            PublishToOutbox annotation,
            Map<Class<?>, OutboxEventMapper<?, ?>> mappersByClass
    ) {
        OutboxEventMapper<?, ?> mapper = mappersByClass.get(annotation.mapper());
        if (mapper == null) {
            throw new BeanCreationException(integrationEventClass.getName(),
                    "No Spring bean found for declared outbox mapper " + annotation.mapper().getName());
        }
        validateExplicitMapper(annotation.mapper(), domainEventClass, integrationEventClass);
        return new OutboxMapping(annotation.eventType(), event -> mapExplicitly(mapper, event));
    }

    private void validateExplicitMapper(
            Class<? extends OutboxEventMapper<?, ?>> mapperClass,
            Class<? extends IDomainEvent> domainEventClass,
            Class<?> integrationEventClass
    ) {
        ResolvableType mapperType = ResolvableType.forClass(mapperClass).as(OutboxEventMapper.class);
        Class<?> mappedDomainEvent = mapperType.getGeneric(0).resolve();
        Class<?> mappedIntegrationEvent = mapperType.getGeneric(1).resolve();
        if (!domainEventClass.equals(mappedDomainEvent) || !integrationEventClass.equals(mappedIntegrationEvent)) {
            throw new BeanCreationException(mapperClass.getName(),
                    "Outbox mapper generic types must match @PublishToOutbox domainEvent and integration event");
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object mapExplicitly(OutboxEventMapper mapper, IDomainEvent event) {
        return mapper.map(event);
    }

    private record OutboxMapping(String eventType, Function<IDomainEvent, Object> mapper) {

        Object toIntegrationEvent(IDomainEvent domainEvent) {
            return mapper.apply(domainEvent);
        }
    }

    private static final class AutomaticRecordMapping {

        private final Class<? extends IDomainEvent> domainEventClass;
        private final Class<?> integrationEventClass;
        private final Constructor<?> canonicalConstructor;
        private final List<ComponentMapping> componentMappings;

        private AutomaticRecordMapping(
                Class<? extends IDomainEvent> domainEventClass,
                Class<?> integrationEventClass
        ) {
            this.domainEventClass = domainEventClass;
            this.integrationEventClass = integrationEventClass;
            if (!integrationEventClass.isRecord()) {
                throw new BeanCreationException(integrationEventClass.getName(),
                        "Automatic outbox mapping requires an integration-event record");
            }
            try {
                RecordComponent[] components = integrationEventClass.getRecordComponents();
                Class<?>[] parameterTypes = new Class<?>[components.length];
                for (int index = 0; index < components.length; index++) {
                    parameterTypes[index] = components[index].getType();
                }
                canonicalConstructor = integrationEventClass.getDeclaredConstructor(parameterTypes);
                componentMappings = createComponentMappings(components, sourceProperties(domainEventClass));
            } catch (NoSuchMethodException exception) {
                throw new BeanCreationException(integrationEventClass.getName(),
                        "Could not resolve integration-event record constructor", exception);
            }
        }

        private Object map(IDomainEvent domainEvent) {
            if (!domainEventClass.isInstance(domainEvent)) {
                throw new IllegalArgumentException("Expected " + domainEventClass.getName()
                        + " but received " + domainEvent.getClass().getName());
            }
            Object[] values = componentMappings.stream()
                    .map(component -> component.read(domainEvent))
                    .toArray();
            try {
                return canonicalConstructor.newInstance(values);
            } catch (InstantiationException | IllegalAccessException | InvocationTargetException exception) {
                throw new IllegalStateException("Could not construct integration event "
                        + integrationEventClass.getName(), exception);
            }
        }

        private static List<ComponentMapping> createComponentMappings(
                RecordComponent[] components,
                Map<String, Method> sourceProperties
        ) {
            List<ComponentMapping> mappings = new ArrayList<>(components.length);
            for (RecordComponent component : components) {
                From from = component.getAnnotation(From.class);
                DefaultValue defaultValue = component.getAnnotation(DefaultValue.class);
                if (from != null && defaultValue != null) {
                    throw invalid(component, "cannot declare both @From and @DefaultValue");
                }
                if (defaultValue != null) {
                    if (sourceProperties.containsKey(component.getName())) {
                        throw invalid(component, "@DefaultValue is ambiguous because a same-name source property exists");
                    }
                    mappings.add(ComponentMapping.constant(component, parseDefaultValue(component, defaultValue.value())));
                    continue;
                }

                String sourceName = from == null ? component.getName() : from.value();
                if (sourceName.isBlank()) {
                    throw invalid(component, "@From value must not be blank");
                }
                Method source = sourceProperties.get(sourceName);
                if (source == null) {
                    throw invalid(component, "has no source property '" + sourceName + "'");
                }
                if (!box(component.getType()).isAssignableFrom(box(source.getReturnType()))) {
                    throw invalid(component, "requires explicit mapper because source property '" + sourceName
                            + "' has type " + source.getReturnType().getTypeName() + " rather than "
                            + component.getType().getTypeName());
                }
                mappings.add(ComponentMapping.source(component, source));
            }
            return List.copyOf(mappings);
        }

        private static Map<String, Method> sourceProperties(Class<?> sourceClass) {
            Map<String, Method> properties = new HashMap<>();
            for (Method method : sourceClass.getMethods()) {
                if (method.getParameterCount() != 0 || method.getReturnType().equals(Void.TYPE)
                        || method.getName().equals("getClass")) {
                    continue;
                }
                String propertyName = javaBeanPropertyName(method);
                if (propertyName != null) {
                    properties.put(propertyName, method);
                }
            }
            if (sourceClass.isRecord()) {
                for (RecordComponent component : sourceClass.getRecordComponents()) {
                    properties.put(component.getName(), component.getAccessor());
                }
            }
            return Map.copyOf(properties);
        }

        private static String javaBeanPropertyName(Method method) {
            String name = method.getName();
            if (name.startsWith("get") && name.length() > 3) {
                return decapitalize(name.substring(3));
            }
            if (name.startsWith("is") && name.length() > 2
                    && (method.getReturnType().equals(boolean.class) || method.getReturnType().equals(Boolean.class))) {
                return decapitalize(name.substring(2));
            }
            return null;
        }

        private static String decapitalize(String value) {
            return value.substring(0, 1).toLowerCase(Locale.ROOT) + value.substring(1);
        }

        private static Object parseDefaultValue(RecordComponent component, String value) {
            Class<?> targetType = component.getType();
            try {
                if (targetType.equals(String.class)) return value;
                if (targetType.equals(boolean.class) || targetType.equals(Boolean.class)) return Boolean.parseBoolean(value);
                if (targetType.equals(byte.class) || targetType.equals(Byte.class)) return Byte.valueOf(value);
                if (targetType.equals(short.class) || targetType.equals(Short.class)) return Short.valueOf(value);
                if (targetType.equals(int.class) || targetType.equals(Integer.class)) return Integer.valueOf(value);
                if (targetType.equals(long.class) || targetType.equals(Long.class)) return Long.valueOf(value);
                if (targetType.equals(float.class) || targetType.equals(Float.class)) return Float.valueOf(value);
                if (targetType.equals(double.class) || targetType.equals(Double.class)) return Double.valueOf(value);
                if (targetType.equals(char.class) || targetType.equals(Character.class)) {
                    if (value.length() != 1) throw new IllegalArgumentException("expected one character");
                    return value.charAt(0);
                }
                if (targetType.isEnum()) {
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Object enumValue = Enum.valueOf((Class<? extends Enum>) targetType.asSubclass(Enum.class), value);
                    return enumValue;
                }
            } catch (IllegalArgumentException exception) {
                throw invalid(component, "has invalid @DefaultValue '" + value + "': " + exception.getMessage());
            }
            throw invalid(component, "@DefaultValue supports only String, primitive wrappers, and enums");
        }

        private static BeanCreationException invalid(RecordComponent component, String detail) {
            return new BeanCreationException(component.getDeclaringRecord().getName() + "." + component.getName(), detail);
        }

        private static Class<?> box(Class<?> type) {
            if (!type.isPrimitive()) return type;
            if (type.equals(boolean.class)) return Boolean.class;
            if (type.equals(byte.class)) return Byte.class;
            if (type.equals(short.class)) return Short.class;
            if (type.equals(int.class)) return Integer.class;
            if (type.equals(long.class)) return Long.class;
            if (type.equals(float.class)) return Float.class;
            if (type.equals(double.class)) return Double.class;
            if (type.equals(char.class)) return Character.class;
            return type;
        }
    }

    private record ComponentMapping(RecordComponent component, Method source, Object defaultValue) {

        static ComponentMapping source(RecordComponent component, Method source) {
            return new ComponentMapping(component, source, null);
        }

        static ComponentMapping constant(RecordComponent component, Object value) {
            return new ComponentMapping(component, null, value);
        }

        Object read(Object domainEvent) {
            if (source == null) {
                return defaultValue;
            }
            try {
                return source.invoke(domainEvent);
            } catch (IllegalAccessException | InvocationTargetException exception) {
                throw new IllegalStateException("Could not read source property for "
                        + component.getDeclaringRecord().getName() + "." + component.getName(), exception);
            }
        }
    }
}
