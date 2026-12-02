package com.labour.placement.config;
import com.labour.placement.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
public class AccountSessionFilter extends OncePerRequestFilter {
    public static final String ACCOUNT_ID="authenticatedAccountId";
    private final UserRepository users;
    public AccountSessionFilter(UserRepository users){this.users=users;}
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        var a=SecurityContextHolder.getContext().getAuthentication();
        if(a!=null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken)) {
            var session=req.getSession(false);
            Object id=session==null?null:session.getAttribute(ACCOUNT_ID);
            boolean valid=users.findByUsername(a.getName()).map(u->u.getId().equals(id)).orElse(false);
            if(!valid){SecurityContextHolder.clearContext();if(session!=null)session.invalidate();res.sendError(401);return;}
        }
        chain.doFilter(req,res);
    }
}
