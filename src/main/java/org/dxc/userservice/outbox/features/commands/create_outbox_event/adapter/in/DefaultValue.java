package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Supplies a static scalar value for an automatically mapped record component.
 *
 * <p>Dynamic expressions and executable code are deliberately unsupported.</p>
 */
@Target(ElementType.RECORD_COMPONENT)
@Retention(RetentionPolicy.RUNTIME)
public @interface DefaultValue {

    /**
     * @return literal converted to the annotated scalar component type
     */
    String value();
}
