package com.amazon.sample.ui.web;

import com.amazon.sample.ui.config.EndpointProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.webflux.ProxyExchange;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import reactor.core.publisher.Mono;

@Controller
@RequestMapping("/proxy")
public class ProxyController {

  @Autowired
  private EndpointProperties endpoints;

  @GetMapping("/catalog/**")
  public Mono<ResponseEntity<byte[]>> catalogProxy(ProxyExchange<byte[]> proxy, ServerHttpRequest request)
    throws Exception {
    return doProxy(proxy, request, "catalog", this.endpoints.getCatalog());
  }

  @GetMapping("/carts/**")
  public Mono<ResponseEntity<byte[]>> cartsProxy(ProxyExchange<byte[]> proxy, ServerHttpRequest request)
    throws Exception {
    return doProxy(proxy, request, "carts", this.endpoints.getCarts());
  }

  @GetMapping("/checkout/**")
  public Mono<ResponseEntity<byte[]>> checkoutProxy(
    ProxyExchange<byte[]> proxy, ServerHttpRequest request
  ) throws Exception {
    return doProxy(proxy, request, "checkout", this.endpoints.getCheckout());
  }

  @GetMapping("/orders/**")
  public Mono<ResponseEntity<byte[]>> ordersProxy(ProxyExchange<byte[]> proxy, ServerHttpRequest request)
    throws Exception {
    return doProxy(proxy, request, "orders", this.endpoints.getOrders());
  }

  public Mono<ResponseEntity<byte[]>> doProxy(
    ProxyExchange<byte[]> proxy,
    ServerHttpRequest request,
    String service,
    String endpoint
  ) throws Exception {
    if (isEmpty(endpoint)) {
      return Mono.just(
        new ResponseEntity<>(
          ("Endpoint not provided for " + service).getBytes(),
          HttpStatus.NOT_FOUND
        )
      );
    }

    // Extract blue/green test header if present
    String blueGreenHeader = request.getHeaders().getFirst("x-amzn-ecs-blue-green-test");
    if (blueGreenHeader != null) {
      System.out.println("Forwarding blue/green header: " + blueGreenHeader);
    }

    String path = proxy.path("/proxy");
    ProxyExchange<byte[]> proxyWithHeaders = proxy
      .uri(endpoint + path)
      .header("Content-Type", "application/json");
    
    if (blueGreenHeader != null) {
      proxyWithHeaders = proxyWithHeaders.header("x-amzn-ecs-blue-green-test", blueGreenHeader);
    }
    
    return proxyWithHeaders.forward();
  }

  private boolean isEmpty(String check) {
    return check.equals("false");
  }
}
