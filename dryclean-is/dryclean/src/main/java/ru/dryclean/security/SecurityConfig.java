package ru.dryclean.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Настройки безопасности: сессионная аутентификация, BCrypt, CSRF-токены в cookie,
 * правила доступа по ролям к API и страницам, заголовок Content-Security-Policy.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Политика CSP: скрипты и стили только с самого сайта, карта — с OpenStreetMap. */
    private static final String CSP = "default-src 'self'; "
            + "script-src 'self'; "
            + "style-src 'self'; "
            + "font-src 'self'; "
            + "img-src 'self' data:; "
            + "frame-src https://www.openstreetmap.org; "
            + "connect-src 'self'; "
            + "object-src 'none'; base-uri 'self'; form-action 'self'";

    /** Кодировщик паролей BCrypt. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Менеджер аутентификации на основе пользователей из БД. */
    @Bean
    public AuthenticationManager authenticationManager(AppUserDetailsService uds, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(uds);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    /** Хранилище контекста безопасности в HTTP-сессии. */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /** Цепочка фильтров безопасности с правилами доступа. */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository repo) throws Exception {
        RequestMatcher apiMatcher = req -> req.getRequestURI().startsWith("/api/");
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(csrfHandler))
            .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
            .securityContext(sc -> sc.securityContextRepository(repo))
            .headers(h -> h.contentSecurityPolicy(csp -> csp.policyDirectives(CSP)))
            .formLogin(f -> f.disable())
            .httpBasic(b -> b.disable())
            .logout(l -> l.disable())
            .authorizeHttpRequests(auth -> auth
                // Публичное API
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/services/**", "/api/categories/**", "/api/fabrics/**",
                        "/api/branches/**", "/api/faq/**", "/api/reviews", "/api/orders/track").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/callbacks").permitAll()
                // Кабинет клиента
                .requestMatchers("/api/my/**").hasRole("CLIENT")
                // Справочник тканей — мастер и админ
                .requestMatchers("/api/fabrics/**").hasAnyRole("TECHNICIAN", "ADMIN")
                // Работа с заказами
                .requestMatchers(HttpMethod.GET, "/api/orders/**").hasAnyRole("RECEPTIONIST", "TECHNICIAN", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/orders/*/status").hasAnyRole("RECEPTIONIST", "TECHNICIAN", "ADMIN")
                .requestMatchers("/api/orders/**", "/api/customers/**", "/api/callbacks/**").hasAnyRole("RECEPTIONIST", "ADMIN")
                // Администрирование
                .requestMatchers("/api/users/**", "/api/stats/**", "/api/reviews/**", "/api/services/**",
                        "/api/categories/**", "/api/branches/**", "/api/faq/**").hasRole("ADMIN")
                .requestMatchers("/api/**").authenticated()
                // Страницы разделов
                .requestMatchers("/account/**").hasRole("CLIENT")
                .requestMatchers("/staff/fabrics.html").hasAnyRole("TECHNICIAN", "ADMIN")
                .requestMatchers("/staff/order.html", "/staff/queue.html").hasAnyRole("RECEPTIONIST", "TECHNICIAN", "ADMIN")
                .requestMatchers("/staff/**").hasAnyRole("RECEPTIONIST", "ADMIN")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().permitAll())
            .exceptionHandling(ex -> ex
                // Для API — JSON 401/403, для страниц — переход на вход или страницу 403
                .defaultAuthenticationEntryPointFor((req, res, e) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Требуется вход в систему\"}");
                }, apiMatcher)
                .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login.html"),
                        req -> true)
                .accessDeniedHandler((req, res, e) -> {
                    if (req.getRequestURI().startsWith("/api/")) {
                        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        res.setContentType("application/json;charset=UTF-8");
                        res.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Недостаточно прав для выполнения операции\"}");
                    } else {
                        res.sendRedirect("/403.html");
                    }
                }));
        return http.build();
    }
}
