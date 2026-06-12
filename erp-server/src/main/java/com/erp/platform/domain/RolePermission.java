package com.erp.platform.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "role_permission", schema = "platform")
@Getter
@Setter
public class RolePermission {

    @EmbeddedId
    private RolePermissionId id;
}
