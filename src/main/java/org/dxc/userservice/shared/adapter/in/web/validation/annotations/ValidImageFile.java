package org.dxc.userservice.shared.adapter.in.web.validation.annotations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.dxc.userservice.shared.adapter.in.web.validation.validators.ImageFileValidator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates an uploaded {@code MultipartFile} is a non-empty, named image file
 * with a permitted extension. Used for profile-picture uploads — a separate,
 * stricter annotation from a generic document upload validator since only
 * image types are acceptable here.
 */
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ImageFileValidator.class)
public @interface ValidImageFile {
    String message() default "Invalid image upload.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
