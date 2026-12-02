package apptive.attendence.entity;

import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.redis.core.RedisHash;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash
public class Code {
    @Id
    private Long id;

    private String code;

    private Integer duration;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
