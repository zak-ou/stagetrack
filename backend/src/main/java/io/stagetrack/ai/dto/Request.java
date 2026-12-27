package io.stagetrack.ai.dto;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record Request(UUID jobOfferId,UUID documentVersionId,UUID applicationId,boolean consent,
    Language language,Tone tone,Kind type,Difficulty difficulty,Category category,@Size(max=3000) String question) {
    public enum Language { FR,EN }
    public enum Tone { PROFESSIONAL,FRIENDLY,FORMAL,DIRECT }
    public enum Kind { FOLLOW_UP,APPLICATION_EMAIL,LINKEDIN_MESSAGE,THANK_YOU_MESSAGE,SPONTANEOUS,INQUIRY }
    public enum Difficulty { JUNIOR,INTERMEDIATE,SENIOR }
    public enum Category { TECHNICAL,HR,BEHAVIORAL,MIXED }
    public Request {
        if(language==null)language=Language.FR;
        if(tone==null)tone=Tone.PROFESSIONAL;
        if(difficulty==null)difficulty=Difficulty.INTERMEDIATE;
        if(category==null)category=Category.MIXED;
    }
}
