package br.edu.utfpr.pb.pw44s.server.security;

public final class SecurityConstants {
    public static final String SECRET = resolveSecret();
    public static final long EXPIRATION_TIME = 86400000;
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String HEADER_STRING = "Authorization";

    private SecurityConstants() {
    }

    private static String resolveSecret() {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "A variável de ambiente JWT_SECRET deve ser configurada."
            );
        }
        if (secret.length() < 64) {
            throw new IllegalStateException(
                    "A variável de ambiente JWT_SECRET deve possuir no mínimo 64 caracteres."
            );
        }
        return secret;
    }
}