package com.demo.apigateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

@Component
public class JwtAuthenticationFilter implements GlobalFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private final SecretKey secretKey;

    public JwtAuthenticationFilter(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();

        // 로그인 / 회원가입 / 재발급 / API 문서는 통과
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        // ❌ 토큰 없음
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange, "AUTH_HEADER_MISSING", "Authorization 헤더가 없습니다.");
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // ✔ 필요하면 사용자 정보 추가
            ServerHttpRequest request = exchange.getRequest().mutate()
                    .header("X-User-Id", claims.getSubject())
                    .header("X-Login-Id", claims.get("loginId").toString())
                    .header("X-User-Role", claims.get("role").toString())
                    .build();
            log.info("X-User-Id:{}", claims.getSubject());
            log.info("X-User-Role:{}", claims.get("role").toString());
            return chain.filter(exchange.mutate().request(request).build());

        } catch (ExpiredJwtException e) {
            return unauthorized(exchange, "TOKEN_EXPIRED", "토큰이 만료되었습니다.");
        } catch (MalformedJwtException | SecurityException | SignatureException | IllegalArgumentException e) {
            return unauthorized(exchange, "INVALID_TOKEN", "유효하지 않은 토큰입니다.");
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String code, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String body = """
                {
                  "code": "%s",
                  "message": "%s",
                  "timestamp": "%s",
                  "errors": null
                }
                """.formatted(code, message, OffsetDateTime.now());

        DataBuffer buffer = exchange.getResponse()
                .bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));

        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/members/login")
                || path.startsWith("/members/signup")
                || path.startsWith("/members/refresh")
                || path.startsWith("/popups/active")
                || path.startsWith("/api/members/login")
                || path.startsWith("/api/members/signup")
                || path.startsWith("/api/members/refresh")
                || path.startsWith("/api/popups/active")
                || isOpenApiPath(path);
    }

    private boolean isOpenApiPath(String path) {
        return path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/swagger-ui.html")
                || path.contains("/v3/api-docs")
                || path.contains("/swagger-ui")
                || path.endsWith("/swagger-ui.html");
    }
}
