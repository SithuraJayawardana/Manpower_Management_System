package com.labour.placement.config;
import com.labour.placement.repository.UserRepository;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.authentication.session.*;
import java.util.List;
import java.util.Locale;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean UserDetailsService userDetailsService(UserRepository users){
        return name -> users.findByUsername(name.toLowerCase(Locale.ROOT))
            .map(u -> org.springframework.security.core.userdetails.User.withUsername(u.getUsername()).password(u.getPasswordHash()).roles(u.getRole()).build())
            .orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));
    }
    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {return config.getAuthenticationManager();}
    @Bean SecurityContextRepository securityContextRepository(){return new HttpSessionSecurityContextRepository();}
    @Bean HttpSessionCsrfTokenRepository csrfTokenRepository(){return new HttpSessionCsrfTokenRepository();}
    @Bean SessionAuthenticationStrategy sessionAuthenticationStrategy(HttpSessionCsrfTokenRepository csrf){
        return new CompositeSessionAuthenticationStrategy(List.of(new ChangeSessionIdAuthenticationStrategy(),new org.springframework.security.web.csrf.CsrfAuthenticationStrategy(csrf)));
    }
    @Bean SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository contexts, HttpSessionCsrfTokenRepository csrf, UserRepository users) throws Exception {
        http.addFilterAfter(new AccountSessionFilter(users),org.springframework.security.web.context.SecurityContextHolderFilter.class)
            .securityContext(c->c.securityContextRepository(contexts))
            .csrf(c->c.csrfTokenRepository(csrf))
            .authorizeHttpRequests(a->a
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET,"/","/index.html","/register.html","/dashboard.html","/assets/app.css","/assets/api.js","/assets/auth.js","/assets/dashboard.js").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/auth/register/worker","/api/auth/register/company","/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/skills","/api/skills/**").hasAnyRole("WORKER","COMPANY","ADMIN")
                .requestMatchers("/api/skills","/api/skills/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/users/me").authenticated()
                .requestMatchers("/api/workers/me","/api/workers/me/**").hasRole("WORKER")
                .requestMatchers(HttpMethod.GET,"/api/workers","/api/workers/*").hasAnyRole("COMPANY","ADMIN")
                .requestMatchers("/api/companies/me").hasRole("COMPANY")
                .requestMatchers("/api/jobs/mine").hasRole("COMPANY")
                .requestMatchers(HttpMethod.GET,"/api/jobs","/api/jobs/*").hasAnyRole("WORKER","COMPANY","ADMIN")
                .requestMatchers(HttpMethod.POST,"/api/jobs").hasRole("COMPANY")
                .requestMatchers(HttpMethod.PUT,"/api/jobs/*").hasRole("COMPANY")
                .requestMatchers(HttpMethod.PATCH,"/api/jobs/*/cancel").hasRole("COMPANY")
                .requestMatchers(HttpMethod.DELETE,"/api/jobs/*").hasRole("COMPANY")
                .requestMatchers(HttpMethod.POST,"/api/jobs/*/applications").hasRole("WORKER")
                .requestMatchers(HttpMethod.GET,"/api/jobs/*/applications").hasRole("COMPANY")
                .requestMatchers(HttpMethod.GET,"/api/applications/mine").hasRole("WORKER")
                .requestMatchers(HttpMethod.PATCH,"/api/applications/*/withdraw").hasRole("WORKER")
                .requestMatchers(HttpMethod.PATCH,"/api/applications/*/accept","/api/applications/*/reject").hasRole("COMPANY")
                .requestMatchers(HttpMethod.GET,"/api/jobs/*/candidates").hasRole("COMPANY")
                .requestMatchers(HttpMethod.POST,"/api/jobs/*/invitations").hasRole("COMPANY")
                .requestMatchers(HttpMethod.PATCH,"/api/invitations/*/accept","/api/invitations/*/decline").hasRole("WORKER")
                .requestMatchers(HttpMethod.PATCH,"/api/invitations/*/cancel").hasRole("COMPANY")
                .requestMatchers(HttpMethod.GET,"/api/contracts/mine","/api/contracts/*").hasAnyRole("WORKER","COMPANY","ADMIN")
                .requestMatchers(HttpMethod.PATCH,"/api/contracts/*/complete","/api/contracts/*/terminate").hasRole("COMPANY")
                .requestMatchers(HttpMethod.GET,"/api/contracts/*/attendance","/api/contracts/*/attendance/summary").hasAnyRole("WORKER","COMPANY","ADMIN")
                .requestMatchers(HttpMethod.POST,"/api/contracts/*/attendance").hasRole("COMPANY")
                .requestMatchers(HttpMethod.PUT,"/api/contracts/*/attendance/*").hasRole("COMPANY")
                .anyRequest().denyAll())
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(401)))
            .logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,auth)->res.setStatus(204)).deleteCookies("JSESSIONID"));
        return http.build();
    }
}
