package com.bentalla.login_register.entity.token;

import com.bentalla.login_register.entity.UserEntity;
import com.bentalla.login_register.entity.audit.AuditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.NaturalId;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "REFRESH_TOKEN",
        indexes = {
                @Index(name = "idx_refresh_token", columnList = "token"),
                @Index(name = "idx_refresh_token_user", columnList = "user_id"),
                @Index(name = "idx_refresh_token_expiry", columnList = "expiry_dt")
        }
)
@ToString(exclude = "user") // Éviter les boucles infinies
public class RefreshTokenEntity extends AuditEntity {

    @Id
    @Column(name = "TOKEN_ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "TOKEN", nullable = false, unique = true, length = 500)
    @NaturalId(mutable = true)
    private String token;

    // ✅ RELATION AVEC USER - CRITIQUE !
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "REFRESH_COUNT", nullable = false)
    private Long refreshCount = 0L;

    @Column(name = "EXPIRY_DT", nullable = false)
    private Instant expiryDate;

    // Optionnel mais utile
    @Column(name = "DEVICE_INFO")
    private String deviceInfo;

    @Column(name = "IP_ADDRESS")
    private String ipAddress;

    @Column(name = "LAST_USED_DT")
    private Instant lastUsedDate;

    // Constructeurs
    public RefreshTokenEntity() {
        this.refreshCount = 0L;
    }

    public RefreshTokenEntity(UserEntity user, String token, Instant expiryDate) {
        this.user = user;
        this.token = token;
        this.expiryDate = expiryDate;
        this.refreshCount = 0L;
    }

    // Méthodes utilitaires
    public void incrementRefreshCount() {
        if (this.refreshCount == null) {
            this.refreshCount = 0L;
        }
        this.refreshCount = this.refreshCount + 1;
        this.lastUsedDate = Instant.now();
    }

    public boolean isExpired() {
        return Instant.now().isAfter(this.expiryDate);
    }

    public boolean belongsTo(UserEntity otherUser) {
        return this.user != null && this.user.getId().equals(otherUser.getId());
    }
}