package io.stagetrack.application;

import java.util.List;

public enum ApplicationStatus {
    DRAFT, APPLIED, IN_REVIEW, INTERVIEW, OFFER_RECEIVED, ACCEPTED, REJECTED, WITHDRAWN;

    public List<ApplicationStatus> next() {
        return switch (this) {
            case DRAFT -> List.of(APPLIED, WITHDRAWN);
            case APPLIED -> List.of(IN_REVIEW, INTERVIEW, OFFER_RECEIVED, REJECTED, WITHDRAWN);
            case IN_REVIEW -> List.of(INTERVIEW, OFFER_RECEIVED, REJECTED, WITHDRAWN);
            case INTERVIEW -> List.of(OFFER_RECEIVED, REJECTED, WITHDRAWN);
            case OFFER_RECEIVED -> List.of(ACCEPTED, REJECTED, WITHDRAWN);
            case ACCEPTED, REJECTED, WITHDRAWN -> List.of();
        };
    }
}
