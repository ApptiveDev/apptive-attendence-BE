package apptive.attendence.entity;

import apptive.attendence.dto.request.UpdateAttendenceDTO;
import apptive.attendence.dto.service.UpdateAttendDTO;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.context.annotation.Primary;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(
        indexes = {
            @Index(name = "attendence_id_index", columnList = "id", unique = true)
        }
)
public class Attendence {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "users_id")
    private Users users;

    @ManyToOne
    @JoinColumn(name = "schedule_id")
    private Schedule schedule;

    @NotNull
    @Builder.Default
    @Enumerated(EnumType.STRING)
    private AttendStatus attendence = AttendStatus.NON_PERMITTED_ABSENT;

    private String absentReason;

    private String evidenceKey;

    private LocalDateTime deleteAt;

    public void setEvidenceKey(String evidenceKey) {
        this.evidenceKey = evidenceKey;
    }

    public void updateAttendence(UpdateAttendDTO attendenceDTO) {
        this.attendence = attendenceDTO.status();
        this.absentReason = attendenceDTO.reason();
        this.evidenceKey = attendenceDTO.evidenceKey();
    }
}
