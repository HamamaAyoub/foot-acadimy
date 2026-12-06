package club.pitch;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.*;

/** Read-only tools exposed to MCP clients. Booking changes remain available through authenticated app APIs. */
@Component
class McpTools {
    private final Pitches pitches;
    private final Periods periods;
    private final Reservations reservations;
    private final Rules rules;
    private final ZoneId zone;
    private final ObjectMapper objectMapper;

    McpTools(Pitches pitches, Periods periods, Reservations reservations, Rules rules,
             @org.springframework.beans.factory.annotation.Value("${app.timezone}") String timezone,
             ObjectMapper objectMapper) {
        this.pitches = pitches;
        this.periods = periods;
        this.reservations = reservations;
        this.rules = rules;
        this.zone = ZoneId.of(timezone);
        this.objectMapper = objectMapper;
    }

    @Tool(name = "list_pitches", description = "List active football pitches that can be booked.")
    String listPitches() {
        return json(pitches.findByActiveTrue().stream()
                .map(p -> Map.of("id", p.id, "name", p.name, "description", p.description == null ? "" : p.description))
                .toList());
    }

    @Tool(name = "get_pitch_availability", description = "Get opening periods, existing reservations, and booking duration rules for a pitch on a local club date.")
    String getPitchAvailability(
            @ToolParam(description = "The pitch ID returned by list_pitches", required = true) Long pitchId,
            @ToolParam(description = "Local club date in ISO format YYYY-MM-DD", required = true) String date) {
        LocalDate localDate = LocalDate.parse(date);
        Pitch pitch = pitches.findById(pitchId).filter(p -> p.active)
                .orElseThrow(() -> new NoSuchElementException("Pitch not found or inactive"));
        Instant dayStart = localDate.atStartOfDay(zone).toInstant();
        Instant dayEnd = localDate.plusDays(1).atStartOfDay(zone).toInstant();
        List<Map<String, Object>> booked = reservations
                .findByPitchIdAndStatusAndStartAtLessThanAndEndAtGreaterThan(pitchId, "CONFIRMED", dayEnd, dayStart)
                .stream().map(r -> Map.<String, Object>of("startAt", r.startAt, "endAt", r.endAt))
                .toList();
        BookingRules bookingRules = rules.findById(1L).orElseThrow();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pitch", Map.of("id", pitch.id, "name", pitch.name));
        result.put("date", localDate);
        result.put("timezone", zone.getId());
        result.put("openingPeriods", periods.findByPitchIdAndWeekday(pitchId, localDate.getDayOfWeek().getValue()));
        result.put("reservations", booked);
        result.put("bookingRules", Map.of("incrementMinutes", bookingRules.incrementMinutes,
                "minimumMinutes", bookingRules.minMinutes, "maximumMinutes", bookingRules.maxMinutes));
        return json(result);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize MCP tool result", e);
        }
    }

    @Bean
    ToolCallbackProvider pitchMcpToolProvider() {
        return MethodToolCallbackProvider.builder().toolObjects(this).build();
    }
}
