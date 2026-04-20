package com.example.keti.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectAdminItem {
    private Long id;
    private Long systemId;
    private String systemCode;
    private String systemName;
    private String projectCode;
    private String projectName;
    private Long ownerUserId;
    private Integer status;
}
