package br.edu.utfpr.pb.pw44s.server.controller;

import br.edu.utfpr.pb.pw44s.server.dto.AdminUserAccessDTO;
import br.edu.utfpr.pb.pw44s.server.dto.AdminUserResponseDTO;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<AdminUserResponseDTO> list() {
        return userService.findAll().stream()
                .map(AdminUserResponseDTO::from)
                .toList();
    }

    @PutMapping("/{id}/access")
    @ResponseStatus(HttpStatus.OK)
    public AdminUserResponseDTO updateAccess(
            @PathVariable Long id,
            @RequestBody @Valid AdminUserAccessDTO request
    ) {
        return AdminUserResponseDTO.from(
                userService.updateAccess(id, request.getEnabled(), request.getRole())
        );
    }
}
