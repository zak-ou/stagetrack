package io.stagetrack.common.domain;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.Validator;
import java.net.URI;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class Inputs {
    private final ObjectMapper mapper;
    private final Validator validator;

    public Inputs(ObjectMapper mapper, Validator validator) {
        this.mapper = mapper.copy().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
            DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS);
        this.validator = validator;
    }

    // Merge only writable fields. An explicit null clears an optional value.
    public <T> T read(Class<T> type, Object existing, ObjectNode changes) {
        ObjectNode values = mapper.createObjectNode();
        if (existing != null) {
            ObjectNode current = mapper.valueToTree(existing);
            for (var field : type.getRecordComponents()) {
                values.set(field.getName(), current.get(field.getName()));
            }
        }
        changes.fields().forEachRemaining(entry -> {
            var value = entry.getValue();
            if (entry.getKey().equals("allDay") && value.isBoolean()) return;
            if (!value.isNull() && !value.isTextual()) throw bad("Valeur incorrecte.");
        });
        values.setAll(changes);
        T result;
        try {
            result = mapper.convertValue(values, type);
        } catch (IllegalArgumentException e) {
            throw bad("Champ, date ou valeur incorrecte.");
        }
        var errors = validator.validate(result);
        if (!errors.isEmpty()) throw bad("Champ invalide : " + errors.iterator().next().getPropertyPath());
        return result;
    }

    public static void url(String value) {
        if (value == null) return;
        try {
            URI uri = URI.create(value);
            if (uri.getHost() != null && uri.getUserInfo() == null && uri.getPort() <= 65535 &&
                ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) return;
        } catch (IllegalArgumentException ignored) {
            // Fall through to the same validation error for malformed URIs.
        }
        throw bad("Adresse web invalide. Utilisez http ou https.");
    }

    public static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ressource introuvable.");
    }
}
