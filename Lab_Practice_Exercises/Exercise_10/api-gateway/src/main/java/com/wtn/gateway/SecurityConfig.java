package com.wtn.gateway;
import org.springframework.beans.factory.annotation.Value; import org.springframework.context.annotation.*; import org.springframework.http.HttpMethod; import org.springframework.security.config.web.server.ServerHttpSecurity; import org.springframework.security.web.server.SecurityWebFilterChain; import org.springframework.security.oauth2.jwt.*; import org.springframework.security.oauth2.jose.jws.MacAlgorithm; import org.springframework.security.oauth2.server.resource.authentication.*; import org.springframework.security.core.authority.SimpleGrantedAuthority; import javax.crypto.spec.SecretKeySpec; import java.nio.charset.StandardCharsets; import java.util.*;
import org.springframework.web.cors.CorsConfiguration; import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
@Configuration public class SecurityConfig {
 @Bean SecretKeySpec signingKey(@Value("${app.jwt.secret}") String secret){byte[] bytes=secret.getBytes(StandardCharsets.UTF_8);if(bytes.length<32)throw new IllegalArgumentException("JWT secret must be at least 32 bytes");return new SecretKeySpec(bytes,"HmacSHA256");}
 @Bean ReactiveJwtDecoder jwtDecoder(SecretKeySpec key){NimbusReactiveJwtDecoder d=NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();d.setJwtValidator(JwtValidators.createDefaultWithIssuer("wtn-gateway"));return d;}
 @Bean SecurityWebFilterChain security(ServerHttpSecurity http){
  JwtAuthenticationConverter converter=new JwtAuthenticationConverter();
  converter.setJwtGrantedAuthoritiesConverter(jwt->{List<String> roles=jwt.getClaimAsStringList("roles");return roles==null?List.of():roles.stream().<org.springframework.security.core.GrantedAuthority>map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList();});
  return http.csrf(ServerHttpSecurity.CsrfSpec::disable).cors(c->c.configurationSource(corsSource())).authorizeExchange(x->x
   .pathMatchers(HttpMethod.OPTIONS,"/**").permitAll().pathMatchers("/auth/login","/actuator/health").permitAll()
   .pathMatchers(HttpMethod.GET,"/api/**").hasAnyRole("ADMIN","FACULTY","STUDENT")
   .pathMatchers("/api/marks/**").hasAnyRole("ADMIN","FACULTY")
   .pathMatchers("/api/**").hasRole("ADMIN").anyExchange().denyAll())
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(converter)))).build();}
 @Bean UrlBasedCorsConfigurationSource corsSource(){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(List.of("http://localhost:5173","http://localhost:4200"));c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type"));UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;}
}
