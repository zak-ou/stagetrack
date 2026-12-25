package io.stagetrack.dashboard;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class MetricsTest {
    @Test
    void zeroAndRounding() {
        assertThat(Summary.percent(0,0)).isZero();
        var s = Summary.calculate(Map.of("DRAFT",1L,"APPLIED",2L,"REJECTED",1L,"WITHDRAWN",2L));
        assertThat(s.total()).isEqualTo(6);
        assertThat(s.active()).isEqualTo(3);
        assertThat(s.responseRate()).isEqualTo(33.3);
        assertThat(s.acceptanceRate()).isZero();
    }

    @Test
    void calendarDaysIncludeToday() {
        LocalDate now = LocalDate.of(2024,3,1);
        for (int days : new int[]{7,30,90}) {
            var range = DateRange.parse(Map.of("period", ""+days), now);
            assertThat(range.start()).isEqualTo(now.minusDays(days-1));
            assertThat(range.end()).isEqualTo(now);
        }
        assertThatThrownBy(() -> DateRange.parse(Map.of("period","custom"),now))
            .hasMessageContaining("dates");
    }
}
