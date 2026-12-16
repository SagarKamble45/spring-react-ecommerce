package com.sagark.ecommerce.project.security;

import com.sagark.ecommerce.project.model.AppRole;
import com.sagark.ecommerce.project.model.Role;
import com.sagark.ecommerce.project.model.User;
import com.sagark.ecommerce.project.repositories.RoleRepository;
import com.sagark.ecommerce.project.repositories.UserRepository;
import com.sagark.ecommerce.project.security.jwt.AuthEntryPointJwt;
import com.sagark.ecommerce.project.security.jwt.AuthTokenFilter;
import com.sagark.ecommerce.project.security.services.UserDetailsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
//@EnableMethodSecurity
public class WebSecurityConfig {

    @Value("${frontend.url}")
    private String frontendUrl;


    @Autowired
    UserDetailsServiceImpl userDetailsService;
    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

   @Bean
    public AuthTokenFilter authenticationJwtTokenFilter(){
        return new AuthTokenFilter();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authenticationProvider =
                new DaoAuthenticationProvider(userDetailsService);

        authenticationProvider.setPasswordEncoder(passwordEncoder());

        return authenticationProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig){
       return authConfig.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
       return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain (HttpSecurity http, AuthenticationEntryPoint authenticationEntryPoint) {

       http
               .cors(cors-> {})
               .csrf(csrf ->csrf.disable())
               .exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler))
               .sessionManagement(
                session-> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        )
               .authorizeHttpRequests(auth ->
                       auth.requestMatchers("/api/auth/**").permitAll()
                       .requestMatchers("/v3/api-docs/**").permitAll()
                       .requestMatchers("/h2-console/**").permitAll()
                               .requestMatchers("/swagger-ui/**").permitAll()
                               .requestMatchers("/api/public/**").permitAll()
                               .requestMatchers("/api/test/**").permitAll()
                               .requestMatchers("/images/**").permitAll()
                               .requestMatchers("/api/admin/**").hasRole("ADMIN") // only admin can access this endpoint
                               .requestMatchers("/api/seller/**").hasRole("SELLER") // only seller can access this endpoint
                               .anyRequest().authenticated());
       http.authenticationProvider(authenticationProvider());
       http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);
       http.headers(headers -> headers.frameOptions(
               frameOptions -> frameOptions.sameOrigin()));
       return http.build();
    }

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer(){
       return (web -> web.ignoring().requestMatchers("/v2/api-docs",
               "/configuration/ui",
               "/swagger-resources/**",
               "/configuration/security",
               "/swagger-ui.html",
               "/configuration/ui"));
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of(frontendUrl, "http://127.0.0.1:5500")
        );

        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
        );

        configuration.setAllowedHeaders(
                List.of("*")
        );

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }


    @Bean
    public CommandLineRunner initData (RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder){
       return args -> {

           // Retrive or create roles
           Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                   .orElseGet(()-> {
                               Role newUserRole = new Role(AppRole.ROLE_USER);
                               return roleRepository.save(newUserRole);
                           });
           Role sellerRole = roleRepository.findByRoleName(AppRole.ROLE_SELLER)
                   .orElseGet(()-> {
                       Role newSellerRole = new Role(AppRole.ROLE_SELLER);
                       return roleRepository.save(newSellerRole);
                   });
           Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                   .orElseGet(()-> {
                       Role newAdminRole = new Role(AppRole.ROLE_ADMIN);
                       return roleRepository.save(newAdminRole);
                   });

           Set<Role> userRoles = new HashSet<>(Set.of(userRole));
           Set<Role> sellerRoles = new HashSet<>(Set.of(sellerRole));
           Set<Role> adminRoles = new HashSet<>(Set.of(userRole, sellerRole, adminRole));

           //Create users if not already present
           if(!userRepository.existsByUserName("user1")){
               User user1 = new User("user1", "user1@gmail.com",passwordEncoder.encode("password1"));
               userRepository.save(user1);
           }
           if(!userRepository.existsByUserName("seller1")){
               User seller1 = new User("seller1", "seller1@gmail.com",passwordEncoder.encode("password2"));
               userRepository.save(seller1);
           }
           if(!userRepository.existsByUserName("admin1")){
               User admin = new User("admin1", "admin1@gmail.com",passwordEncoder.encode("password3"));
               userRepository.save(admin);
           }

           // Update roles for existing users
           userRepository.findByUserName("user1").ifPresent(user -> {
                   user.setRoles(userRoles);
               userRepository.save(user);

           });
           userRepository.findByUserName("seller1").ifPresent(seller -> {
               seller.setRoles(sellerRoles);
               userRepository.save(seller);

           });
           userRepository.findByUserName("admin1").ifPresent(admin -> {
               admin.setRoles(adminRoles);
               userRepository.save(admin);

           });

       };
    }
}
