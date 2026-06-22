package com.bank.hr.controller.admin;

import com.bank.hr.dto.LoginDTO;
import com.bank.hr.dto.TokenVO;
import com.bank.hr.service.AuthService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin-api")
public class AdminAuthController {
    private final AuthService authService;

    public AdminAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<TokenVO> login(@RequestBody LoginDTO dto) {
        return Result.ok(authService.adminLogin(dto));
    }
}
