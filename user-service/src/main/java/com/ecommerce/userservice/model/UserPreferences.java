package com.ecommerce.userservice.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Entity
@Table(name = "user_preferences")
public class UserPreferences {

    @Id
    @Column(name = "user_id")
    private String userId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    private String language = "en";

    private String currency = "USD";

    @Column(name = "notification_email")
    private boolean notificationEmail = true;

    @Column(name = "notification_sms")
    private boolean notificationSms = true;

    @Column(name = "notification_push")
    private boolean notificationPush = true;

    @Column(name = "marketing_emails")
    private boolean marketingEmails = false;

    private String theme = "LIGHT";

    @Column(name = "preferences_json", columnDefinition = "jsonb")
    private String preferencesJson;

    @Column(name = "updated_at", columnDefinition = "TIMESTAMP WITH TIME ZONE")
    private OffsetDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}
