package dev.ahdeka.itlearning.domain.post.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode
public class PostLikeId implements Serializable {

    @Column(nullable = false)
    private Long postId;

    @Column(nullable = false)
    private Long userId;

    public PostLikeId(Long postId, Long userId) {
        this.postId = postId;
        this.userId = userId;
    }
}
