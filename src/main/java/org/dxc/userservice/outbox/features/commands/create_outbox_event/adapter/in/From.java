package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Names the source domain-event property for an automatically mapped record component.
 */
@Target(ElementType.RECORD_COMPONENT)
@Retention(RetentionPolicy.RUNTIME)
public @interface From {

    /**
     * @return JavaBean or record-component property name on the source domain event
     */
    String value();
}
