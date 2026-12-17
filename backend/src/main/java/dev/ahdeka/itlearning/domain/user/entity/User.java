package dev.ahdeka.itlearning.domain.user.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

import static jakarta.persistence.GenerationType.IDENTITY;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String nickname;

    @Column(nullable = false, length = 50)
    private String avatarKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Column
    private Instant withdrawnAt;

    public User(String nickname, String avatarKey) {
        this.nickname = nickname;
        this.avatarKey = avatarKey;
        this.role = UserRole.USER;
        this.status = UserStatus.ACTIVE;
    }

    // ========== 비즈니스 메서드 ==========

    public void withdraw(Instant now) {
        this.status = UserStatus.WITHDRAWN;
        this.withdrawnAt = now;
        this.nickname = "withdrawn-" + id;
    }
}
