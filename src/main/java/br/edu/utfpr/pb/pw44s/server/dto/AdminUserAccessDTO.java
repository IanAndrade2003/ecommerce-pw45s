package br.edu.utfpr.pb.pw44s.server.dto;

import br.edu.utfpr.pb.pw44s.server.model.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminUserAccessDTO {

    @NotNull
    private Boolean enabled;

    private Role role;
}
