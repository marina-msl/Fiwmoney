package com.mmsl.fiwmoney.adapters.in.security;

import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final String issuer;
    private final String audience;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.issuer:fiwmoney}") String issuer,
                   @Value("${jwt.audience:fiwmoney-api}") String audience) {
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        this.key = new SecretKeySpec(keyBytes, SignatureAlgorithm.HS256.getJcaName());
        this.issuer = issuer;
        this.audience = audience;
    }

    public String generateToken(String username) {
        return Jwts.builder()
                .setSubject(username)
                .setIssuer(issuer)
                .setAudience(audience)
                .claim("role", "USER")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 3600000)) // 1 hour    
                .signWith(key)
                .compact();
    }

    public Claims extractClaims(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(key)
                .requireIssuer(issuer)
                .requireAudience(audience)
                .build()
                .parseClaimsJws(token)
                .getBody();
        if ("stock_api".equals(claims.get("token_use"))) {
            throw new io.jsonwebtoken.JwtException("Stock API token cannot authenticate to Fiwmoney");
        }
        return claims;
    }

    public String generateStockApiToken() {
        Date now = new Date();
        return Jwts.builder()
                .setSubject("fiwmoney-stock-client")
                .setIssuer(issuer)
                .setAudience(audience)
                .claim("role", "INVESTOR_LEVEL_1")
                .claim("token_use", "stock_api")
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + 60_000))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
}
