package apptive.attendence.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash
public class Code {
    // 출석 코드는 항상 하나만 유효하므로 고정 id로 덮어쓴다
    public static final String CURRENT_ID = "current";

    @Id
    @Builder.Default
    private String id = CURRENT_ID;

    private String code;

    private Long scheduleId;

    @Builder.Default
    private Integer duration = 600;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
