package com.service.api_gateway.filter;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered{
	private final SecretKey key;

	public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
		this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
	}
	@Override
	public Mono<Void>filter(ServerWebExchange exchange, GatewayFilterChain chain){
		ServerHttpRequest original=exchange.getRequest();
		
		ServerHttpRequest clean=original.mutate().headers(h->{h.remove("X-User-Email");
		h.remove("X-User-Role");
		}).build();
		  
		String path=original.getURI().getPath();
		
		if(!isProtected(path, original.getMethod())) {
			return chain.filter(exchange.mutate().request(clean).build());
		}
		
		String header=original.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
		if(header==null || !header.startsWith("Bearer ")) {
			return unauthorized(exchange);
		}
		try {
			Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(header.substring(7)).getPayload();
			
			String role=String.valueOf(claims.get("role"));
			
			if(requiresAdmin(path) && !"ADMIN".equals(role)) {
				return forbidden(exchange);
			}
			ServerHttpRequest withUser=clean.mutate().header("X-User-Email", claims.getSubject()).header("X-User-Role", role).build();
			return chain.filter(exchange.mutate().request(withUser).build());
		}catch(JwtException | IllegalArgumentException e) {
			return unauthorized(exchange);
		}
	}
		private boolean isProtected(String path, HttpMethod method) {
			if(HttpMethod.OPTIONS.equals(method)) {
				return false;
			}
			if(path.startsWith("/api/orders")) {
				return true;
			}
			return path.startsWith("/api/products") && !HttpMethod.GET.equals(method);
		}
		private boolean requiresAdmin(String path) {
			return path.startsWith("/api/products");
		}
	private Mono<Void>unauthorized(ServerWebExchange exchange){
		exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
		return exchange.getResponse().setComplete();
	}
	private Mono<Void>forbidden(ServerWebExchange exchange){
		exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
		return exchange.getResponse().setComplete();
	}
	@Override
	public int getOrder() {
		return 0;
	}
}


