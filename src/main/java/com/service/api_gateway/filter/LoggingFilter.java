package com.service.api_gateway.filter;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;



@Component
public class LoggingFilter  implements GlobalFilter, Ordered{

	private static final Logger log=LoggerFactory.getLogger(LoggingFilter.class);
	
	public Mono<Void>filter(ServerWebExchange exchange, GatewayFilterChain chain){
		long start=System.currentTimeMillis();
		String method=exchange.getRequest().getMethod().name();
		String path=exchange.getRequest().getURI().getPath();
		
		return chain.filter(exchange).then(Mono.fromRunnable(()->{
			int status=exchange.getResponse().getStatusCode()!=null?exchange.getResponse().getStatusCode().value():0;
			log.info("{} {} -> ({} ms)", method, path, status,
					System.currentTimeMillis()-start);
		}));
	}
	public int getOrder() {
		return -1;
	}

}
