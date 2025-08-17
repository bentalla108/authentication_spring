package com.bentalla.login_register.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
        name = "Response",
        description = "Schema to hold successful response information"
)
public record ApiResponseDto(@Schema(
        description = "Data in the response"
) String data, @Schema(
        description = "Indicates whether the request was successful or not"
) Boolean success, @Schema(
        description = "Timestamp of the response"
) LocalDateTime timestamp, @Schema(
        description = "Cause of the failure, if any"
) @SuppressWarnings("unused") String cause, @Schema(
        description = "Path of the request that generated this response"
) String path) {
    public ApiResponseDto(Boolean success, String data, String cause, String path) {
        this(data, success, Instant.now().atZone(ZoneId.systemDefault()).toLocalDateTime(), cause, path);
    }

    public ApiResponseDto(Boolean success, String data) {
        this(data, success, Instant.now().atZone(ZoneId.systemDefault()).toLocalDateTime(), null, null);
    }
}


