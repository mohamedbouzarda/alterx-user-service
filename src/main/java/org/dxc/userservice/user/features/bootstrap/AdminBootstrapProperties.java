package org.dxc.userservice.user.features.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.LocalDate;

/**
 * Configuration for the one-time first-ADMIN bootstrap.
 *
 * <p>Bound from {@code app.bootstrap.admin.*} — see {@code application.yml}
 * and {@code .env.example}. {@code enabled} defaults to {@code false} so this
 * feature is inert unless explicitly turned on for a given deployment.
 */
@ConfigurationProperties(prefix = "app.bootstrap.admin")
public class AdminBootstrapProperties {

    private boolean enabled;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private LocalDate birthday;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getBirthday() {
        return birthday;
    }

    public void setBirthday(LocalDate birthday) {
        this.birthday = birthday;
    }
}
