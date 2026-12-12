package ai.businessintelligence.config;

import ai.businessintelligence.system.service.LicenseService;
import ai.businessintelligence.system.support.LicenseEnforcementFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtProvider jwtProvider;
    private final TokenDenylist tokenDenylist;
    private final LicenseService licenseService;
    private final boolean licenseEnforce;

    public SecurityConfig(JwtProvider jwtProvider,
                          TokenDenylist tokenDenylist,
                          LicenseService licenseService,
                          @Value("${sbai.license.enforce:false}") boolean licenseEnforce) {
        this.jwtProvider = jwtProvider;
        this.tokenDenylist = tokenDenylist;
        this.licenseService = licenseService;
        this.licenseEnforce = licenseEnforce;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/api/v1/monitor/health").permitAll()
                .requestMatchers("/error", "/favicon.ico", "/").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(eh -> eh.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .cors(cors -> {})
            .addFilterBefore(new JwtAuthFilter(jwtProvider, tokenDenylist), UsernamePasswordAuthenticationFilter.class)
            // License 强制拦截：默认关闭（sbai.license.enforce=false），开启后无效授权拒绝业务 API
            .addFilterAfter(new LicenseEnforcementFilter(licenseService, licenseEnforce), JwtAuthFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
