package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.Role;
import br.edu.utfpr.pb.pw44s.server.model.User;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AdminUserResponseDTO {

    private Long id;
    private String username;
    private String displayName;
    private Role role;
    private boolean enabled;

    public static AdminUserResponseDTO from(User user) {
        return new AdminUserResponseDTO(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getRole(),
                user.isEnabled()
        );
    }
}
