package com.learnsphere.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnsphere.gateway.dto.ApiErrorResponse;
import com.learnsphere.gateway.dto.FieldErrorDetail;
import com.learnsphere.gateway.filter.CorrelationIdWebFilter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewayErrorResponseWriter {

    private final ObjectMapper objectMapper;

    public GatewayErrorResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Mono<Void> write(
            ServerWebExchange exchange,
            HttpStatus status,
            String code,
            String message
    ) {
        return write(exchange, status, code, message, List.of());
    }

    public Mono<Void> write(
            ServerWebExchange exchange,
            HttpStatus status,
            String code,
            String message,
            List<FieldErrorDetail> fieldErrors
    ) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        String correlationId = exchange.getAttribute(CorrelationIdWebFilter.CORRELATION_ID_ATTR);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = response.getHeaders().getFirst(CorrelationIdWebFilter.CORRELATION_ID_HEADER);
        }
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = exchange.getRequest().getHeaders().getFirst(CorrelationIdWebFilter.CORRELATION_ID_HEADER);
        }
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                code,
                message,
                exchange.getRequest().getPath().value(),
                correlationId == null ? "" : correlationId,
                fieldErrors
        );

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        if (correlationId != null && !correlationId.isBlank()) {
            response.getHeaders().set(CorrelationIdWebFilter.CORRELATION_ID_HEADER, correlationId);
        }

        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException ex) {
            String fallback = "{\"status\":" + status.value() + ",\"code\":\"" + code + "\"}";
            payload = fallback.getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(payload);
        return response.writeWith(Mono.just(buffer));
    }
}
