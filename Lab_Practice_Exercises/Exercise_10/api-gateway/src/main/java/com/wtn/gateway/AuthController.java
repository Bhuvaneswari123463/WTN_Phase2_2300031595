package com.wtn.gateway;
import com.nimbusds.jose.*; import com.nimbusds.jose.crypto.MACSigner; import com.nimbusds.jwt.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import javax.crypto.spec.SecretKeySpec; import java.time.Instant; import java.util.*;
@RestController @RequestMapping("/auth") public class AuthController {
 private final SecretKeySpec key; private final Map<String,String> passwords;
 public AuthController(SecretKeySpec k,@Value("${app.admin.password}") String a,@Value("${app.faculty.password}") String f,@Value("${app.student.password}") String s){key=k;passwords=Map.of("admin",a,"faculty",f,"student",s);}
 record Login(String username,String password){}
 @PostMapping("/login") public ResponseEntity<Map<String,Object>> login(@RequestBody Login input)throws JOSEException{
  if(input.username()==null||input.password()==null||!Objects.equals(passwords.get(input.username()),input.password()))return ResponseEntity.status(401).body(Map.of("error","Invalid credentials"));
  Instant now=Instant.now();String role=input.username().toUpperCase(Locale.ROOT);
  JWTClaimsSet claims=new JWTClaimsSet.Builder().subject(input.username()).issuer("wtn-gateway").issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(900))).claim("roles",List.of(role)).build();
  SignedJWT jwt=new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),claims);jwt.sign(new MACSigner(key));return ResponseEntity.ok(Map.of("token",jwt.serialize(),"role",role,"expiresIn",900));
 }
}
