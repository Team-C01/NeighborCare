package it.unisa.neighborcare.config;

import java.io.IOException;
import java.util.function.Supplier;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.boot.web.server.servlet.CookieSameSiteSupplier;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.jspecify.annotations.NonNull;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.LoginService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RuoloUtente;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(LoginService loginService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(loginService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SessionAuthenticationStrategy sessionAuthenticationStrategy() {
        return new ChangeSessionIdAuthenticationStrategy();
    }

    @Bean
    CookieSameSiteSupplier sessionCookieSameSiteSupplier() {
        return CookieSameSiteSupplier.ofLax().whenHasName("JSESSIONID");
    }

    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        return new RequestAwareCookieCsrfTokenRepository();
    }

    @Bean
    ServletContextInitializer sessionCookieInitializer() {
        return servletContext -> servletContext.getSessionCookieConfig().setHttpOnly(true);
    }

    @Bean
    SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        SecurityContextRepository securityContextRepository,
        CsrfTokenRepository csrfTokenRepository,
        NeighborDAO neighborDAO
    ) {
        http
            .securityContext(context -> context.securityContextRepository(securityContextRepository))
            .sessionManagement(session -> session.sessionCreationPolicy(
                org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED
            ))
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfTokenRepository)
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
            )
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/registrazione").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/comunita/ricerca").permitAll()
                .anyRequest().authenticated()
            )
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((@SuppressWarnings("unused") HttpServletRequest request,
                    HttpServletResponse response,
                    @SuppressWarnings("unused") AuthenticationException exception) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
                )
                .accessDeniedHandler((@SuppressWarnings("unused") HttpServletRequest request,
                    HttpServletResponse response,
                    @SuppressWarnings("unused") AccessDeniedException exception) ->
                    response.sendError(HttpServletResponse.SC_FORBIDDEN)
                )
            )
            .addFilterAfter(new NeighborSessionFilter(neighborDAO), SecurityContextHolderFilter.class);

        return http.build();
    }

    private static final class RequestAwareCookieCsrfTokenRepository implements CsrfTokenRepository {
        private CookieCsrfTokenRepository repositoryFor(HttpServletRequest request) {
            CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
            repository.setCookiePath("/");
            repository.setCookieCustomizer(cookie -> cookie
                .secure(request.isSecure())
                .sameSite("Lax"));
            return repository;
        }

        @Override
        public @NonNull CsrfToken generateToken(@NonNull HttpServletRequest request) {
            return repositoryFor(request).generateToken(request);
        }

        @Override
        public void saveToken(
            CsrfToken token,
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response
        ) {
            repositoryFor(request).saveToken(token, request, response);
        }

        @Override
        public CsrfToken loadToken(@NonNull HttpServletRequest request) {
            return repositoryFor(request).loadToken(request);
        }
    }

    private static final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {
        private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
        private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Supplier<CsrfToken> csrfToken
        ) {
            xor.handle(request, response, csrfToken);
            csrfToken.get();
        }

        @Override
        public String resolveCsrfTokenValue(
            @NonNull HttpServletRequest request,
            @NonNull CsrfToken csrfToken
        ) {
            String headerValue = request.getHeader(csrfToken.getHeaderName());
            return StringUtils.hasText(headerValue)
                ? plain.resolveCsrfTokenValue(request, csrfToken)
                : xor.resolveCsrfTokenValue(request, csrfToken);
        }
    }

    private static final class NeighborSessionFilter extends OncePerRequestFilter {
        private final NeighborDAO neighborDAO;

        private NeighborSessionFilter(NeighborDAO neighborDAO) {
            this.neighborDAO = neighborDAO;
        }

        @Override
        protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
        ) throws ServletException, IOException {
            String path = request.getServletPath();
            if ("/api/auth/login".equals(path) || "/api/auth/logout".equals(path)) {
                filterChain.doFilter(request, response);
                return;
            }

            Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null
                && authentication.getPrincipal() instanceof UtenteAutenticato utente
                && RuoloUtente.NEIGHBOR.equals(utente.getRuolo())) {
                boolean neighborAttivo = neighborDAO.trovaPerIdUtente(utente.getIdUtente())
                    .map(neighbor -> neighbor.getStatoNeighbor()
                        == StatoNeighbor.VERIFICATO
                        && java.util.Objects.equals(neighbor.getIdComunita(), utente.getIdComunita()))
                    .orElse(false);
                if (!neighborAttivo) {
                    SecurityContextHolder.clearContext();
                    HttpSession session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            }
            filterChain.doFilter(request, response);
        }
    }
}
