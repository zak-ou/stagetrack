package io.stagetrack;

import static io.stagetrack.application.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class StatusTest {
    @Test
    void normalPathAndFinalStates() {
        assertThat(DRAFT.next()).contains(APPLIED).doesNotContain(ACCEPTED);
        assertThat(APPLIED.next()).contains(IN_REVIEW, INTERVIEW, WITHDRAWN);
        assertThat(IN_REVIEW.next()).contains(INTERVIEW);
        assertThat(INTERVIEW.next()).contains(OFFER_RECEIVED, REJECTED);
        assertThat(OFFER_RECEIVED.next()).contains(ACCEPTED);
        assertThat(ACCEPTED.next()).isEmpty();
        assertThat(WITHDRAWN.next()).isEmpty();
        assertThat(REJECTED.next()).isEmpty();
    }
}
