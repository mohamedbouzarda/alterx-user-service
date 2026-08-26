package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import org.dxc.userservice.seedwork.domain.events.IDomainEvent;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
/**
 * Declares an integration-event contract that must be written to the transactional outbox.
 *
 * <p>When {@link #mapper()} is left as the default, the outbox adapter maps matching source
 * properties to the annotated record. Use an explicit mapper for conversions, derived values,
 * nested values, collections, or any other non-trivial transformation.</p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface PublishToOutbox {
    Class<? extends IDomainEvent> domainEvent();

    String eventType();

    Class<? extends OutboxEventMapper<?, ?>> mapper() default AutomaticOutboxEventMapper.class;
}
