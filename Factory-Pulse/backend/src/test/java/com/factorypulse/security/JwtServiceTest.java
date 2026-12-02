package com.factorypulse.security;

import com.factorypulse.common.config.AppProperties;
import com.factorypulse.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "FactoryPulseUnitTestSecretKey-0123456789-ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private AppProperties properties;
    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        properties.getSecurity().setJwtSecret(SECRET);
        properties.getSecurity().setAccessTokenMinutes(60);
        properties.getSecurity().setRefreshTokenDays(7);
        properties.getSecurity().setIssuer("factorypulse");
        jwtService = new JwtService(properties);
        userDetails = User.withUsername("alice")
                .password("irrelevant")
                .authorities(new SimpleGrantedAuthority("WORK_ORDER_READ"))
                .build();
    }

    @Test
    void generatesAccessTokenThatCanBeParsed() {
        String token = jwtService.generateAccessToken(userDetails);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void accessTokenIsNotValidForAnotherUser() {
        String token = jwtService.generateAccessToken(userDetails);
        UserDetails someoneElse = User.withUsername("bob").password("irrelevant")
                .authorities(new SimpleGrantedAuthority("WORK_ORDER_READ")).build();

        assertThat(jwtService.isTokenValid(token, someoneElse)).isFalse();
    }

    @Test
    void refreshTokenCannotBeUsedAsAccessToken() {
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        assertThat(jwtService.extractRefreshUsername(refreshToken)).isEqualTo("alice");
        assertThatThrownBy(() -> jwtService.extractUsername(refreshToken))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void accessTokenCannotBeUsedAsRefreshToken() {
        String accessToken = jwtService.generateAccessToken(userDetails);

        assertThatThrownBy(() -> jwtService.extractRefreshUsername(accessToken))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void malformedTokenIsRejected() {
        assertThatThrownBy(() -> jwtService.extractUsername("not-a-real-token"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsSecretShorterThan32Bytes() {
        AppProperties weak = new AppProperties();
        weak.getSecurity().setJwtSecret("too-short");

        assertThatThrownBy(() -> new JwtService(weak)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void exposesTokenDurationsInSeconds() {
        assertThat(jwtService.accessTokenSeconds()).isEqualTo(3600);
        assertThat(jwtService.refreshTokenSeconds()).isEqualTo(604800);
    }
}
